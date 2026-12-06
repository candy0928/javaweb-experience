package com.bjfu.senzhi.service;

import com.bjfu.senzhi.dto.ExpertQuestionPrefill;
import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.exception.BizException;
import org.junit.*;
import org.springframework.context.support.ClassPathXmlApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.context.request.*;
import javax.servlet.http.HttpServletRequest;
import javax.sql.DataSource;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.util.Properties;
import java.util.UUID;
import static org.junit.Assert.*;

/**
 * IDENTIFY 来源的真实 Spring/MySQL 验证：本人结果的JOIN过滤、物种/文件真实关联、
 * from_chat_msg_id 不被结果ID污染，以及 CHAT_MESSAGE 原链路回归。
 * 显式开关 + 独立库；不连接正式库，不修改 sql/ 或成员2的代码。
 * 运行：M5_IDENTIFY_QUESTION_IT=YES M5_IDENTIFY_QUESTION_DB=senzhi_m5_identify_question_xxx
 *       mvn -Dtest=ExpertQuestionIdentifyDatabaseIT test
 */
public class ExpertQuestionIdentifyDatabaseIT {
    private static final String SHA256=repeat('a',64);
    private static ClassPathXmlApplicationContext context;
    private static ExpertQuestionService questions;
    private static ChatSessionService sessions;
    private static ChatConversationService conversation;
    private static JdbcTemplate jdbc;
    private static long seq=910000;

    private static String repeat(char c,int n){StringBuilder b=new StringBuilder();for(int i=0;i<n;i++)b.append(c);return b.toString();}
    private static void login(long id){
        SysUser u=new SysUser();u.setId(id);u.setStatus("ENABLED");
        HttpServletRequest r=(HttpServletRequest)Proxy.newProxyInstance(ExpertQuestionIdentifyDatabaseIT.class.getClassLoader(),
                new Class[]{HttpServletRequest.class},(p,m,a)->m.getName().equals("getAttribute")?u:null);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(r));
    }
    @BeforeClass public static void open()throws Exception{
        Assume.assumeTrue("YES".equals(System.getenv("M5_IDENTIFY_QUESTION_IT")));
        String db=System.getenv("M5_IDENTIFY_QUESTION_DB");
        assertNotNull(db);assertTrue(db.matches("senzhi_m5_identify_question_[a-z0-9_]+"));
        Properties local=new Properties();
        try(InputStream in=ExpertQuestionIdentifyDatabaseIT.class.getResourceAsStream("/jdbc.properties.local")){
            assertNotNull("缺少本机隔离库配置 jdbc.properties.local",in);
            local.load(new InputStreamReader(in,"UTF-8"));
        }
        assertTrue(local.getProperty("jdbc.url").startsWith("jdbc:mysql://127.0.0.1:13367/"+db+"?"));
        context=new ClassPathXmlApplicationContext("spring/spring-context.xml");
        jdbc=new JdbcTemplate(context.getBean(DataSource.class));
        com.bjfu.senzhi.support.TestDatabaseGuard.requireIsolated(context.getBean(DataSource.class));
        assertEquals(Integer.valueOf(13367),jdbc.queryForObject("SELECT @@port",Integer.class));
        assertEquals(db,jdbc.queryForObject("SELECT DATABASE()",String.class));
        assertEquals(Integer.valueOf(0),jdbc.queryForObject("SELECT COUNT(*) FROM expert_question",Integer.class));
        questions=context.getBean(ExpertQuestionService.class);
        sessions=context.getBean(ChatSessionService.class);
        conversation=context.getBean(ChatConversationService.class);
    }
    private static long file(long owner){
        long id=++seq;
        jdbc.update("INSERT INTO file_info(id,original_name,server_name,server_path,file_type,file_size,media_type,uploader_id,sha256) VALUES(?,?,?,?,?,?,?,?,?)",
                id,"p.png","n-"+id+".png","uploads/"+id+".png","image/png",10L,"IMAGE",owner,SHA256);
        return id;
    }
    private static long task(long owner,long fileId,String status){
        long id=++seq;
        jdbc.update("INSERT INTO identify_task(id,task_no,submitter_id,task_type,media_type,file_id,call_mode,status) VALUES(?,?,?,?,?,?,?,?)",
                id,"ID-"+UUID.randomUUID(),owner,"PLANT_ID","IMAGE",fileId,"SIMULATED",status);
        return id;
    }
    private static long result(long taskId,Long speciesId){
        long id=++seq;
        jdbc.update("INSERT INTO identify_result(id,task_id,rank_no,species_id,score,result_source,description) VALUES(?,?,?,?,?,?,?)",
                id,taskId,1,speciesId,new BigDecimal("0.9231"),"SIMULATED","叶片与银杏一致");
        return id;
    }
    private static int rows(){return jdbc.queryForObject("SELECT COUNT(*) FROM expert_question",Integer.class);}
    private static void denied(int code,Runnable action){try{action.run();fail();}catch(BizException e){assertEquals(code,e.getCode());}}

    @AfterClass public static void close(){RequestContextHolder.resetRequestAttributes();if(context!=null)context.close();}

    /** 正常链路：真实结果与任务字段进入背景，结果ID不写入 from_chat_msg_id。 */
    @Test public void identifyPrefillsAndCreatesFromRealRecord(){
        login(3);long fileId=file(3);long taskId=task(3,fileId,"SUCCESS");long resultId=result(taskId,1L);
        String taskNo=jdbc.queryForObject("SELECT task_no FROM identify_task WHERE id=?",String.class,taskId);
        ExpertQuestionPrefill p=questions.prefill("IDENTIFY",resultId,1L,fileId,null);
        assertEquals(Long.valueOf(1),p.getSpeciesId());assertEquals(Long.valueOf(fileId),p.getFileId());
        assertEquals("银杏",p.getSpeciesName());
        assertTrue(p.getBackground().contains(taskNo));
        assertTrue(p.getBackground().contains("0.9231"));
        assertTrue(p.getBackground().contains("叶片与银杏一致"));
        Long id=questions.createFromSource("请确认银杏","植物","本人补充说明","IDENTIFY",resultId,1L,fileId);
        assertNull(jdbc.queryForObject("SELECT from_chat_msg_id FROM expert_question WHERE id=?",Long.class,id));
        assertEquals("本人补充说明",jdbc.queryForObject("SELECT background FROM expert_question WHERE id=?",String.class,id));
        String reason=jdbc.queryForObject("SELECT reason FROM biz_history WHERE obj_type='EXPERT_QUESTION' AND obj_id=?",String.class,id);
        assertTrue(reason.contains("本人识别结果转专家"));
        assertTrue(reason.contains("结果ID="+resultId));
        assertTrue(reason.contains("文件ID="+fileId));
    }

    /** 他人的结果、已删除结果、已删除任务、未成功任务都会被SQL过滤为404，且不落库。 */
    @Test public void foreignDeletedOrUnsuccessfulResultIs404(){
        long fileId=file(3);long taskId=task(3,fileId,"SUCCESS");long resultId=result(taskId,1L);
        int before=rows();
        login(8);denied(404,()->questions.createFromSource("他人结果","","","IDENTIFY",resultId,1L,fileId));
        login(3);
        jdbc.update("UPDATE identify_result SET deleted=1 WHERE id=?",resultId);
        denied(404,()->questions.createFromSource("已删结果","","","IDENTIFY",resultId,1L,fileId));
        jdbc.update("UPDATE identify_result SET deleted=0 WHERE id=?",resultId);
        jdbc.update("UPDATE identify_task SET deleted=1 WHERE id=?",taskId);
        denied(404,()->questions.createFromSource("已删任务","","","IDENTIFY",resultId,1L,fileId));
        jdbc.update("UPDATE identify_task SET deleted=0,status='PROCESSING' WHERE id=?",taskId);
        denied(404,()->questions.createFromSource("未成功任务","","","IDENTIFY",resultId,1L,fileId));
        assertEquals(before,rows());
    }

    /** 物种与文件必须与结果/任务一致；他人文件不能被当作本任务文件。 */
    @Test public void mismatchedSpeciesOrFileIs422(){
        long fileId=file(3);long taskId=task(3,fileId,"SUCCESS");long resultId=result(taskId,1L);
        long foreignFile=file(8);int before=rows();
        denied(422,()->questions.createFromSource("错物种","","","IDENTIFY",resultId,2L,fileId));
        denied(422,()->questions.createFromSource("错文件","","","IDENTIFY",resultId,1L,foreignFile));
        assertEquals(before,rows());
    }

    /** 重复提交沿用既有契约：Service不新增来源唯一键，同一结果可再次转题。 */
    @Test public void duplicateIdentifyKeepsExistingIdempotencyContract(){
        long fileId=file(3);long taskId=task(3,fileId,"SUCCESS");long resultId=result(taskId,1L);
        int before=rows();
        questions.createFromSource("第一次","","","IDENTIFY",resultId,1L,fileId);
        questions.createFromSource("第二次","","","IDENTIFY",resultId,1L,fileId);
        assertEquals(before+2,rows());
    }

    /** CHAT_MESSAGE 原链路回归：仍写 from_chat_msg_id，背景保留原问题与模拟回答。 */
    @Test public void chatMessageTransferStillWorks(){
        login(3);Long session=sessions.create(3L,"M5IDENTIFY-DBIT-"+UUID.randomUUID());
        conversation.send(3L,session,"如何辨认银杏？");
        Long bot=jdbc.queryForObject("SELECT id FROM chat_message WHERE session_id=? AND msg_type='BOT'",Long.class,session);
        ExpertQuestionPrefill p=questions.prefill("CHAT_MESSAGE",bot,null,null,null);
        assertTrue(p.getBackground().contains("如何辨认银杏"));
        assertTrue(p.getBackground().contains("模拟回答"));
        Long id=questions.createFromSource("修改标题","植物","本人修改背景","CHAT_MESSAGE",bot,null,null);
        assertEquals(bot,jdbc.queryForObject("SELECT from_chat_msg_id FROM expert_question WHERE id=?",Long.class,id));
        assertTrue(jdbc.queryForObject("SELECT reason FROM biz_history WHERE obj_type='EXPERT_QUESTION' AND obj_id=?",String.class,id).contains("BOT消息转专家"));
    }
}
