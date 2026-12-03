package com.bjfu.senzhi.service;

import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.exception.BizException;
import org.junit.*;
import org.springframework.aop.framework.Advised;
import org.springframework.context.support.ClassPathXmlApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.request.*;
import javax.servlet.http.HttpServletRequest;
import javax.sql.DataSource;
import java.lang.reflect.*;
import static org.junit.Assert.*;

/** Explicit opt-in, isolated clone only; no reset or shared database fixtures. */
public class ExpertQuestionTransferDatabaseIT {
    private static ClassPathXmlApplicationContext context;
    private static JdbcTemplate jdbc;
    private static ExpertQuestionService questions;
    private static ChatSessionService sessions;
    private static ChatConversationService conversation;
    private Long session,bot;
    private static void login(long id){
        SysUser u=new SysUser();u.setId(id);u.setStatus("ENABLED");
        HttpServletRequest r=(HttpServletRequest)Proxy.newProxyInstance(ExpertQuestionTransferDatabaseIT.class.getClassLoader(),new Class[]{HttpServletRequest.class},(p,m,a)->m.getName().equals("getAttribute")?u:null);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(r));
    }
    @BeforeClass public static void open() throws java.io.IOException {
        Assume.assumeTrue("YES".equals(System.getenv("M5_TRANSFER_IT")));
        context=TransferDatabaseTestBootstrap.open();jdbc=new JdbcTemplate(context.getBean(DataSource.class));
        assertEquals(context.getEnvironment().getProperty(TransferDatabaseTestBootstrap.UUID_KEY),
                jdbc.queryForObject("SELECT @@server_uuid",String.class));
        assertEquals(Integer.valueOf(13366),jdbc.queryForObject("SELECT @@port",Integer.class));
        assertEquals("senzhi_m5_transfer_prefill_20261203",jdbc.queryForObject("SELECT DATABASE()",String.class));
        assertTrue(jdbc.queryForObject("SELECT @@datadir",String.class).contains("m5-cert-permission-final-20261203-01"));
        questions=context.getBean(ExpertQuestionService.class);sessions=context.getBean(ChatSessionService.class);conversation=context.getBean(ChatConversationService.class);
    }
    @Before public void fixture(){login(3);session=sessions.create(3L,"M5TRANSFER-DBIT-"+java.util.UUID.randomUUID());conversation.send(3L,session,"如何创建问答会话？");bot=jdbc.queryForObject("SELECT id FROM chat_message WHERE session_id=? AND msg_type='BOT'",Long.class,session);}
    private int count(){return jdbc.queryForObject("SELECT COUNT(*) FROM expert_question",Integer.class);}
    private void rejected(int status,Runnable r){try{r.run();fail();}catch(BizException e){assertEquals(status,e.getCode());}}
    @Test public void persistsActualBotAndEditableText(){
        int refs=jdbc.queryForObject("SELECT COUNT(*) FROM answer_reference",Integer.class);
        assertTrue(questions.prefill("CHAT_MESSAGE",bot,1L,null,null).getBackground().contains("如何创建问答会话"));
        Long id=questions.createFromSource("修改后的标题","植物","本人修改后的背景","CHAT_MESSAGE",bot,1L,null);
        assertEquals(bot,jdbc.queryForObject("SELECT from_chat_msg_id FROM expert_question WHERE id=?",Long.class,id));
        assertEquals("本人修改后的背景",jdbc.queryForObject("SELECT background FROM expert_question WHERE id=?",String.class,id));
        assertEquals(Integer.valueOf(refs),jdbc.queryForObject("SELECT COUNT(*) FROM answer_reference",Integer.class));
    }
    @Test public void otherUserAndNonBotCannotCreate(){
        login(8);int before=count();rejected(404,()->questions.prefill("CHAT_MESSAGE",bot,null,null,null));rejected(404,()->questions.createFromSource("标题","","","CHAT_MESSAGE",bot,null,null));assertEquals(before,count());
        login(3);Long userMessage=jdbc.queryForObject("SELECT id FROM chat_message WHERE session_id=? AND msg_type='USER'",Long.class,session);rejected(404,()->questions.prefill("CHAT_MESSAGE",userMessage,null,null,null));
    }
    @Test public void parentDeletedBetweenGetAndPostIsRechecked(){
        questions.prefill("CHAT_MESSAGE",bot,null,null,null);int before=count();
        jdbc.update("UPDATE chat_session SET deleted=1 WHERE id=?",session);
        try{rejected(404,()->questions.createFromSource("标题","","","CHAT_MESSAGE",bot,null,null));assertEquals(before,count());}
        finally{jdbc.update("UPDATE chat_session SET deleted=0 WHERE id=?",session);}
    }
    @Test public void historyFailureRollsBackQuestionAndSource()throws Exception{
        Object target=((Advised)questions).getTargetSource().getTarget();Field field=target.getClass().getDeclaredField("history");field.setAccessible(true);Object real=field.get(target);
        int before=count();int histories=jdbc.queryForObject("SELECT COUNT(*) FROM biz_history WHERE obj_type='EXPERT_QUESTION'",Integer.class);
        field.set(target,Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{BizHistoryService.class},(p,m,a)->{try{m.invoke(real,a);}catch(InvocationTargetException e){throw e.getCause();}throw new IllegalStateException("M5 transfer history rollback test");}));
        try{questions.createFromSource("回滚测试","","","CHAT_MESSAGE",bot,null,null);fail();}
        catch(IllegalStateException expected){assertTrue(expected.getMessage().contains("rollback test"));}
        finally{field.set(target,real);}
        assertEquals(before,count());assertEquals(Integer.valueOf(histories),jdbc.queryForObject("SELECT COUNT(*) FROM biz_history WHERE obj_type='EXPERT_QUESTION'",Integer.class));
    }
    @Test public void legacyCreateAndOuterRollbackPreserveBehavior(){
        Long id=questions.create("无来源原入口","","背景");assertNull(jdbc.queryForObject("SELECT from_chat_msg_id FROM expert_question WHERE id=?",Long.class,id));int before=count();
        TransactionTemplate tx=new TransactionTemplate(context.getBean(PlatformTransactionManager.class));
        try{tx.execute(s->{questions.createFromSource("外层回滚","","","CHAT_MESSAGE",bot,null,null);throw new IllegalStateException("outer rollback");});fail();}catch(IllegalStateException expected){assertEquals("outer rollback",expected.getMessage());}
        assertEquals(before,count());
    }
    @AfterClass public static void close(){RequestContextHolder.resetRequestAttributes();if(context!=null)context.close();}
}
