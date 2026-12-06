package com.bjfu.senzhi.service;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.exception.BizException;
import org.junit.*;
import org.junit.runners.MethodSorters;
import org.springframework.aop.framework.Advised;
import org.springframework.context.support.ClassPathXmlApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.request.*;
import javax.servlet.http.HttpServletRequest;
import javax.sql.DataSource;
import java.lang.reflect.*;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.Assert.*;

/** 显式环境开关；仅本机独立新库，写公共表始终通过owner服务。 */
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
public class ExpertQuestionDatabaseIT {
    private static ClassPathXmlApplicationContext context;
    private static ExpertQuestionService service;
    private static JdbcTemplate jdbc;
    private static Object target;
    private static BizHistoryService history;
    private static NotifyService notifications;
    @BeforeClass public static void open()throws Exception{
        Assume.assumeTrue("YES".equals(System.getenv("M5_QUESTION_IT")));
        String db=System.getenv("M5_QUESTION_DB");assertNotNull(db);assertTrue(db.matches("senzhi_m5_question_[a-z0-9_]+"));
        Properties local=new Properties();try(java.io.InputStream in=ExpertQuestionDatabaseIT.class.getResourceAsStream("/jdbc.properties.local")){assertNotNull(in);local.load(in);}
        assertTrue(local.getProperty("jdbc.url").startsWith("jdbc:mysql://127.0.0.1:13365/"+db+"?"));
        context=new ClassPathXmlApplicationContext("spring/spring-context.xml");jdbc=new JdbcTemplate(context.getBean(DataSource.class));
        com.bjfu.senzhi.support.TestDatabaseGuard.requireIsolated(context.getBean(DataSource.class));
        assertEquals(Integer.valueOf(13365),jdbc.queryForObject("SELECT @@port",Integer.class));assertEquals(db,jdbc.queryForObject("SELECT DATABASE()",String.class));assertTrue(jdbc.queryForObject("SELECT @@datadir",String.class).contains("Codex"));
        assertEquals(Integer.valueOf(0),jdbc.queryForObject("SELECT COUNT(*) FROM expert_question",Integer.class));
        service=context.getBean(ExpertQuestionService.class);assertTrue(service instanceof Advised);target=((Advised)service).getTargetSource().getTarget();history=context.getBean(BizHistoryService.class);notifications=context.getBean(NotifyService.class);
        ExpertCertificationService cert=context.getBean(ExpertCertificationService.class);login(1);Long profile=cert.apply("测试专家","独立验收");login(2);cert.audit(profile,"APPROVED","资格准备");
    }
    private static void login(long id){SysUser u=new SysUser();u.setId(id);u.setStatus("ENABLED");HttpServletRequest r=(HttpServletRequest)Proxy.newProxyInstance(ExpertQuestionDatabaseIT.class.getClassLoader(),new Class[]{HttpServletRequest.class},(p,m,a)->m.getName().equals("getAttribute")?u:null);RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(r));}
    private static long create(){login(3);return service.create("数据库测试问题","植物","背景");}
    private static String state(long id){return jdbc.queryForObject("SELECT status FROM expert_question WHERE id=?",String.class,id);}
    private static int count(String table,long id){assert Arrays.asList("notification","biz_history").contains(table);return jdbc.queryForObject("notification".equals(table)?"SELECT COUNT(*) FROM notification WHERE biz_id=? AND biz_type='EXPERT_ASSIGN'":"SELECT COUNT(*) FROM biz_history WHERE obj_type='EXPERT_QUESTION' AND obj_id=? AND old_status='UNASSIGNED' AND new_status='ASSIGNED'",Integer.class,id);}
    private static void field(String name,Object value)throws Exception{Field f=target.getClass().getDeclaredField(name);f.setAccessible(true);f.set(target,value);}
    @Test public void aRejectReassignAcceptAndPrivacy(){long q=create();login(2);service.assign(q,1L);login(1);service.reject(q,"方向不符");assertNull(jdbc.queryForObject("SELECT expert_id FROM expert_question WHERE id=?",Long.class,q));login(2);service.assign(q,1L);login(1);service.accept(q);assertEquals("IN_PROGRESS",state(q));assertEquals(2,count("notification",q));assertEquals(2,count("biz_history",q));login(3);assertNotNull(service.detail(q));login(2);assertTrue(service.page("manage",null,new PageQuery()).getTotal()>0);}
    @Test public void bHistoryFailureRollsBackQuestionAndNotification()throws Exception{
        long q=create();login(2);int before=jdbc.queryForObject("SELECT COUNT(*) FROM biz_history",Integer.class);
        field("history",Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{BizHistoryService.class},(p,m,a)->{try{m.invoke(history,a);}catch(InvocationTargetException e){throw e.getCause();}throw new IllegalStateException("history failure after real write");}));
        try{service.assign(q,1L);fail();}catch(IllegalStateException expected){assertTrue(expected.getMessage().contains("history failure"));}finally{field("history",history);}
        assertEquals("UNASSIGNED",state(q));assertEquals(0,count("notification",q));assertEquals(Integer.valueOf(before),jdbc.queryForObject("SELECT COUNT(*) FROM biz_history",Integer.class));
    }
    @Test public void cNotificationFalseAndExceptionDoNotUndoAssignment()throws Exception{
        for(boolean fail:new boolean[]{false,true}){long q=create();login(2);field("notifications",Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{NotifyService.class},(p,m,a)->{assertEquals("ASSIGNED",state(q));if(fail)throw new IllegalStateException("notification boundary failure");return false;}));try{service.assign(q,1L);}finally{field("notifications",notifications);}assertEquals("ASSIGNED",state(q));assertEquals(1,count("biz_history",q));}
    }
    @Test public void dConcurrentAssignmentOnlyCommitsOnce()throws Exception{
        long q=create();ExecutorService pool=Executors.newFixedThreadPool(2);CountDownLatch start=new CountDownLatch(1);
        try{List<Future<Integer>> futures=new ArrayList<>();for(int i=0;i<2;i++)futures.add(pool.submit(()->{login(2);try{start.await();service.assign(q,1L);return 200;}catch(BizException e){return e.getCode();}finally{RequestContextHolder.resetRequestAttributes();}}));start.countDown();List<Integer> results=Arrays.asList(futures.get(0).get(15,TimeUnit.SECONDS),futures.get(1).get(15,TimeUnit.SECONDS));Collections.sort(results);assertEquals(Arrays.asList(200,409),results);}finally{pool.shutdownNow();}
        assertEquals(1,count("notification",q));assertEquals(1,count("biz_history",q));
    }
    @Test public void eOuterRollbackDoesNotConsumeAssignmentRound(){
        long q=create();login(2);TransactionTemplate tx=new TransactionTemplate(context.getBean(PlatformTransactionManager.class));
        try{tx.execute(s->{service.assign(q,1L);throw new IllegalStateException("outer rollback");});fail();}catch(IllegalStateException expected){assertEquals("outer rollback",expected.getMessage());}
        assertEquals("UNASSIGNED",state(q));assertEquals(0,count("notification",q));assertEquals(0,count("biz_history",q));service.assign(q,1L);assertEquals("EXPERT_ASSIGN#"+q+"#A1",jdbc.queryForObject("SELECT dedupe_key FROM notification WHERE biz_type='EXPERT_ASSIGN' AND biz_id=?",String.class,q));
    }
    private static long processing(){long q=create();login(2);service.assign(q,1L);login(1);service.accept(q);return q;}
    private static int rows(String table,long q){assert Arrays.asList("expert_reply","expert_question_supplement").contains(table);return jdbc.queryForObject("SELECT COUNT(*) FROM "+table+" WHERE question_id=?",Integer.class,q);}
    private static void denied(int code,Runnable action){try{action.run();fail();}catch(BizException e){assertEquals(code,e.getCode());}}
    @Test public void fTwoSupplementRoundsAnswerAndManagerClose(){
        long q=processing();login(2);denied(409,()->service.close(q,"提前代关"));
        for(int n=1;n<=2;n++){
            login(1);service.requestSupplement(q,"补充第"+n+"轮");assertEquals("NEED_SUPPLEMENT",state(q));
            login(2);denied(403,()->service.supplement(q,"管理员不可代补"));
            login(3);service.supplement(q,"本人文字补充");denied(409,()->service.supplement(q,"重复提交"));assertEquals("IN_PROGRESS",state(q));
            assertFalse(notifications.push(3L,NotifyService.BIZ_SUPPLEMENT,q,"SUPPLEMENT#"+q+"#S"+n,"重复同轮","不应新增"));
        }
        login(1);service.answer(q,"真实正式答复");denied(409,()->service.answer(q,"重复答复"));assertEquals(3,rows("expert_reply",q));assertEquals(2,rows("expert_question_supplement",q));
        login(2);denied(422,()->service.close(q," "));service.close(q,"管理员确认完成");assertEquals("CLOSED",state(q));
        assertEquals(Integer.valueOf(7),jdbc.queryForObject("SELECT COUNT(*) FROM notification WHERE biz_id=? AND biz_type IN ('EXPERT_ASSIGN','SUPPLEMENT','SUPPLEMENT_DONE','REPLY','EXPERT_CLOSE')",Integer.class,q));
    }
    private static void failingHistory(Runnable action)throws Exception{
        field("history",Proxy.newProxyInstance(ExpertQuestionDatabaseIT.class.getClassLoader(),new Class[]{BizHistoryService.class},(p,m,a)->{try{m.invoke(history,a);}catch(InvocationTargetException e){throw e.getCause();}throw new IllegalStateException("content history rollback");}));
        try{action.run();fail();}catch(IllegalStateException expected){assertTrue(expected.getMessage().contains("content history"));}finally{field("history",history);}
    }
    @Test public void gReplyAndSupplementRollBackWithHistory()throws Exception{
        long q=processing();login(1);failingHistory(()->service.requestSupplement(q,"不应保留的要求"));assertEquals("IN_PROGRESS",state(q));assertEquals(0,rows("expert_reply",q));
        service.requestSupplement(q,"有效要求");login(3);failingHistory(()->service.supplement(q,"不应保留的补充"));assertEquals("NEED_SUPPLEMENT",state(q));assertEquals(0,rows("expert_question_supplement",q));
        service.supplement(q,"有效补充");login(1);failingHistory(()->service.answer(q,"不应保留的正式答复"));assertEquals("IN_PROGRESS",state(q));assertEquals(1,rows("expert_reply",q));
    }
    @Test public void hConcurrentFormalReplyOnlyWritesOnce()throws Exception{
        long q=processing();ExecutorService pool=Executors.newFixedThreadPool(2);CountDownLatch start=new CountDownLatch(1);
        try{List<Future<Integer>> futures=new ArrayList<>();for(int i=0;i<2;i++)futures.add(pool.submit(()->{login(1);try{start.await();service.answer(q,"并发答复");return 200;}catch(BizException e){return e.getCode();}finally{RequestContextHolder.resetRequestAttributes();}}));start.countDown();List<Integer> results=Arrays.asList(futures.get(0).get(15,TimeUnit.SECONDS),futures.get(1).get(15,TimeUnit.SECONDS));Collections.sort(results);assertEquals(Arrays.asList(200,409),results);}finally{pool.shutdownNow();}
        assertEquals(1,rows("expert_reply",q));assertEquals("ANSWERED",state(q));assertEquals(Integer.valueOf(1),jdbc.queryForObject("SELECT COUNT(*) FROM notification WHERE biz_type='REPLY' AND biz_id=?",Integer.class,q));
    }
    @Test public void iNotificationFailureDoesNotUndoSupplementAnswerOrAdminClose()throws Exception{
        for(final boolean fail:new boolean[]{false,true}){
            final long q=create();login(2);service.assign(q,1L);login(1);service.accept(q);
            final List<String> calls=new ArrayList<>();
            field("notifications",Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{NotifyService.class},(p,m,a)->{
                String type=(String)a[1];calls.add(type);
                String expected=NotifyService.BIZ_SUPPLEMENT.equals(type)?"NEED_SUPPLEMENT":NotifyService.BIZ_SUPPLEMENT_DONE.equals(type)?"IN_PROGRESS":NotifyService.BIZ_REPLY.equals(type)?"ANSWERED":"CLOSED";
                assertEquals(expected,state(q)); // afterCommit can observe the committed transition
                if(fail)throw new IllegalStateException("notification boundary failure after content commit");
                return false;
            }));
            try{
                login(1);service.requestSupplement(q,"请补充叶片特征");assertEquals("NEED_SUPPLEMENT",state(q));
                login(3);service.supplement(q,"叶缘有细锯齿");assertEquals("IN_PROGRESS",state(q));
                login(1);service.answer(q,"正式答复已保存");assertEquals("ANSWERED",state(q));
                login(2);service.close(q,"管理员代关回归");assertEquals("CLOSED",state(q));
            }finally{field("notifications",notifications);}
            assertEquals(Arrays.asList(NotifyService.BIZ_SUPPLEMENT,NotifyService.BIZ_SUPPLEMENT_DONE,NotifyService.BIZ_REPLY,NotifyService.BIZ_EXPERT_CLOSE),calls);
            assertEquals(Integer.valueOf(2),jdbc.queryForObject("SELECT COUNT(*) FROM expert_reply WHERE question_id=?",Integer.class,q));
            assertEquals(Integer.valueOf(1),jdbc.queryForObject("SELECT COUNT(*) FROM expert_question_supplement WHERE question_id=?",Integer.class,q));
            assertEquals(Integer.valueOf(7),jdbc.queryForObject("SELECT COUNT(*) FROM biz_history WHERE obj_type='EXPERT_QUESTION' AND obj_id=?",Integer.class,q));
            assertEquals(Integer.valueOf(0),jdbc.queryForObject("SELECT COUNT(*) FROM notification WHERE biz_id=? AND biz_type IN ('SUPPLEMENT','SUPPLEMENT_DONE','REPLY','EXPERT_CLOSE')",Integer.class,q));
        }
    }
    @AfterClass public static void close(){RequestContextHolder.resetRequestAttributes();if(context!=null)context.close();}
}
