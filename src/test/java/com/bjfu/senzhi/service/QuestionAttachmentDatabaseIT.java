package com.bjfu.senzhi.service;

import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.exception.BizException;
import org.junit.*;
import org.springframework.context.support.ClassPathXmlApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import javax.servlet.http.HttpServletRequest;
import javax.sql.DataSource;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.Assert.*;

/**
 * QUESTION 附件的真实 Spring/MySQL 事务验证：问题与关系同提交、同回滚，补充材料绑定。
 * 显式开关 + 独立库；不连接正式库，不修改 sql/ 或成员2代码。
 * 运行示例：
 *   M5_ATTACHMENT_IT=YES M5_ATTACHMENT_DB=senzhi_m5_attach_20261206
 *   mvn -Dtest=QuestionAttachmentDatabaseIT test
 * 需要 target/test-classes/jdbc.properties.local 指向 127.0.0.1:3306/<该库>。
 */
public class QuestionAttachmentDatabaseIT {
    private static final String SHA256=repeat('b',64);
    private static ClassPathXmlApplicationContext context;
    private static ExpertQuestionService questions;
    private static JdbcTemplate jdbc;
    private static TransactionTemplate tx;
    private static long seq=920000;

    private static String repeat(char c,int n){StringBuilder b=new StringBuilder();for(int i=0;i<n;i++)b.append(c);return b.toString();}
    private static void login(long id){
        SysUser user=new SysUser();user.setId(id);user.setStatus("ENABLED");
        HttpServletRequest request=(HttpServletRequest)Proxy.newProxyInstance(QuestionAttachmentDatabaseIT.class.getClassLoader(),
                new Class[]{HttpServletRequest.class},(p,m,a)->m.getName().equals("getAttribute")?user:null);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }
    private static long file(long owner){
        long id=++seq;
        jdbc.update("INSERT INTO file_info(id,original_name,server_name,server_path,file_type,file_size,media_type,uploader_id,sha256) VALUES(?,?,?,?,?,?,?,?,?)",
                id,"p.png","n-"+id+".png","attach-it/"+id+".png","image/png",10L,"IMAGE",owner,SHA256);
        return id;
    }
    private static long task(long owner,long fileId){
        long id=++seq;
        jdbc.update("INSERT INTO identify_task(id,task_no,submitter_id,task_type,media_type,file_id,call_mode,status) VALUES(?,?,?,?,?,?,?,?)",
                id,"ID-"+UUID.randomUUID(),owner,"PLANT_ID","IMAGE",fileId,"SIMULATED","SUCCESS");
        return id;
    }
    private static long result(long taskId,long speciesId){
        long id=++seq;
        jdbc.update("INSERT INTO identify_result(id,task_id,rank_no,species_id,score,result_source,description) VALUES(?,?,?,?,?,?,?)",
                id,taskId,1,speciesId,new BigDecimal("0.9"),"SIMULATED","IT 夹具");
        return id;
    }
    private static int questions(){return jdbc.queryForObject("SELECT COUNT(*) FROM expert_question",Integer.class);}
    private static int relationsAny(long fileId){
        return jdbc.queryForObject("SELECT COUNT(*) FROM file_relation WHERE file_id=? AND biz_type='QUESTION' AND deleted=0",Integer.class,fileId);
    }
    private static int relations(long questionId,long fileId){
        return jdbc.queryForObject("SELECT COUNT(*) FROM file_relation WHERE biz_id=? AND file_id=? AND biz_type='QUESTION' AND deleted=0",Integer.class,questionId,fileId);
    }
    private static int supplements(long questionId){
        return jdbc.queryForObject("SELECT COUNT(*) FROM expert_question_supplement WHERE question_id=?",Integer.class,questionId);
    }
    private static String status(long questionId){
        return jdbc.queryForObject("SELECT status FROM expert_question WHERE id=?",String.class,questionId);
    }
    private static Long newQuestion(){
        login(3L);
        long fileId=file(3L);
        long taskId=task(3L,fileId);
        long resultId=result(taskId,1L);
        Long id=questions.createFromSource("IT 问题","","IT 背景","IDENTIFY",resultId,1L,fileId);
        assertNotNull(id);
        return id;
    }
    private static Long newQuestionWith(int totalFiles){
        login(3L);
        long source=file(3L);
        List<Long> extras=new ArrayList<Long>();
        for(int i=1;i<totalFiles;i++)extras.add(file(3L));
        long taskId=task(3L,source);
        long resultId=result(taskId,1L);
        return questions.createFromSource("满额问题","","背景","IDENTIFY",resultId,1L,source,extras);
    }
    private static int relationCountFor(long questionId){
        return jdbc.queryForObject("SELECT COUNT(*) FROM file_relation WHERE biz_id=? AND biz_type='QUESTION' AND deleted=0",Integer.class,questionId);
    }
    private static void needSupplement(long questionId){
        jdbc.update("UPDATE expert_question SET status='NEED_SUPPLEMENT', expert_id=4 WHERE id=?",questionId);
    }

    @BeforeClass public static void open()throws Exception{
        Assume.assumeTrue("YES".equals(System.getenv("M5_ATTACHMENT_IT")));
        String db=System.getenv("M5_ATTACHMENT_DB");
        assertNotNull(db);assertTrue(db.matches("senzhi_m5_attach_[a-z0-9_]+"));
        Properties local=new Properties();
        try(InputStream in=QuestionAttachmentDatabaseIT.class.getResourceAsStream("/jdbc.properties.local")){
            assertNotNull("缺少本机隔离库配置 jdbc.properties.local",in);
            local.load(new InputStreamReader(in,"UTF-8"));
        }
        assertTrue(local.getProperty("jdbc.url").startsWith("jdbc:mysql://127.0.0.1:3306/"+db+"?"));
        context=new ClassPathXmlApplicationContext("spring/spring-context.xml");
        jdbc=new JdbcTemplate(context.getBean(DataSource.class));
        assertEquals(Integer.valueOf(3306),jdbc.queryForObject("SELECT @@port",Integer.class));
        assertEquals(db,jdbc.queryForObject("SELECT DATABASE()",String.class));
        for(String table:Arrays.asList("file_relation","expert_question_supplement","expert_reply","biz_history","expert_question","identify_result","identify_task","file_info","notification")){
            jdbc.update("DELETE FROM "+table);
        }
        questions=context.getBean(ExpertQuestionService.class);
        tx=new TransactionTemplate(context.getBean(PlatformTransactionManager.class));
    }
    @AfterClass public static void close(){RequestContextHolder.resetRequestAttributes();if(context!=null)context.close();}

    @Test public void createBindsSourceFileInSameTransaction(){
        int before=questions();
        Long id=newQuestion();
        assertEquals((long)(before+1),(long)questions());
        assertEquals("UNASSIGNED",status(id));
        assertEquals(Integer.valueOf(1),jdbc.queryForObject("SELECT COUNT(*) FROM file_relation WHERE biz_id=? AND biz_type='QUESTION' AND deleted=0",Integer.class,id));
    }

    @Test public void createFailureAfterOneSuccessfulBindRollsBackQuestionAndRelation(){
        login(3L);
        long good=file(3L);
        int before=questions();
        try{questions.createFromSource("失败","","背景",null,null,null,null,Arrays.asList(good,999999L));fail();}
        catch(BizException expected){assertEquals(404,expected.getCode());}
        assertEquals((long)before,(long)questions());
        assertEquals(0,relationsAny(good));
    }

    @Test public void outerTransactionFailureRollsBackQuestionAndRelation(){
        login(3L);
        long f=file(3L);
        int before=questions();
        try{
            tx.execute(status->{
                questions.createFromSource("外层回滚","","背景",null,null,null,null,Arrays.asList(f));
                throw new IllegalStateException("outer rollback");
            });
            fail();
        }catch(IllegalStateException expected){}
        assertEquals((long)before,(long)questions());
        assertEquals(0,relationsAny(f));
    }

    @Test public void supplementBindsInSameTransaction(){
        Long id=newQuestion();
        needSupplement(id);
        long f=file(3L);
        login(3L);
        questions.supplement(id,"补充正文",Arrays.asList(f));
        assertEquals(1,supplements(id));
        assertEquals(1,relations(id,f));
        assertEquals("IN_PROGRESS",status(id));
    }

    @Test public void supplementFailureAfterOneSuccessfulBindRollsBackSupplementAndRelation(){
        Long id=newQuestion();
        needSupplement(id);
        long good=file(3L);
        login(3L);
        try{questions.supplement(id,"不应保留",Arrays.asList(good,999999L));fail();}
        catch(BizException expected){assertEquals(404,expected.getCode());}
        assertEquals(0,supplements(id));
        assertEquals(0,relations(id,good));
        assertEquals("NEED_SUPPLEMENT",status(id));
    }

    @Test public void executeVersionMismatchWritesNothing(){
        Long id=newQuestion();
        needSupplement(id);
        long f=file(3L);
        login(3L);
        try{questions.execute(id,"SUPPLEMENT",null,"正文",999L,Arrays.asList(f));fail();}
        catch(BizException expected){assertEquals(409,expected.getCode());}
        assertEquals(0,supplements(id));
        assertEquals(0,relations(id,f));
        assertEquals("NEED_SUPPLEMENT",status(id));
    }
    @Test public void supplementCannotExceedTenAcrossRounds(){
        Long id=newQuestionWith(10);
        needSupplement(id);
        long extra=file(3L);
        login(3L);
        try{questions.supplement(id,"超限补充",Arrays.asList(extra));fail();}
        catch(BizException expected){assertEquals(422,expected.getCode());}
        assertEquals(0,supplements(id));
        assertEquals(10L,(long)relationCountFor(id));
        assertEquals("NEED_SUPPLEMENT",status(id));
    }
}