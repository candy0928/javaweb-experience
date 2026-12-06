package com.bjfu.senzhi.service;
import com.bjfu.senzhi.dto.*;
import com.bjfu.senzhi.entity.SysUser;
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
import static org.junit.Assert.*;

/** 显式-Dtest=ExpertCertificationDatabaseIT，且M5_CERT_IT=YES才执行。
 * 只允许本机独立P1-3空档案测试库。公共表只读核验，写操作均通过真实公共Service。
 */
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
public class ExpertCertificationDatabaseIT {
    private static ClassPathXmlApplicationContext context;
    private static ExpertCertificationService service;
    private static Object target;
    private static JdbcTemplate jdbc;
    private static BizHistoryService history;
    private static NotifyService notify;
    private static RoleService roles;
    private static final Map<Long,Long> profiles=new HashMap<>();
    private static SysUser actor;
    @BeforeClass public static void open() throws Exception {
        Assume.assumeTrue("YES".equals(System.getenv("M5_CERT_IT")));
        String database=System.getenv("M5_CERT_IT_DB");
        if(database==null)database="senzhi_m5_p13_20261201";
        assertTrue(database.matches("senzhi_m5_p13_[a-z0-9_]+"));
        Properties local=new Properties();
        try(java.io.InputStream in=ExpertCertificationDatabaseIT.class.getResourceAsStream("/jdbc.properties.local")){assertNotNull(in);local.load(in);}
        assertTrue(local.getProperty("jdbc.url").startsWith("jdbc:mysql://127.0.0.1:13365/"+database+"?"));
        context=new ClassPathXmlApplicationContext("spring/spring-context.xml");
        jdbc=new JdbcTemplate(context.getBean(DataSource.class));
        com.bjfu.senzhi.support.TestDatabaseGuard.requireIsolated(context.getBean(DataSource.class));
        assertEquals(Integer.valueOf(13365),jdbc.queryForObject("SELECT @@port",Integer.class));
        assertEquals(database,jdbc.queryForObject("SELECT DATABASE()",String.class));
        assertTrue(jdbc.queryForObject("SELECT @@datadir",String.class).contains("Codex"));
        assertEquals(Integer.valueOf(0),jdbc.queryForObject("SELECT COUNT(*) FROM expert_profile",Integer.class));
        service=context.getBean(ExpertCertificationService.class);
        assertTrue("必须使用真实Spring事务代理",service instanceof Advised);
        target=((Advised)service).getTargetSource().getTarget();
        history=context.getBean(BizHistoryService.class);notify=context.getBean(NotifyService.class);roles=context.getBean(RoleService.class);
        HttpServletRequest request=(HttpServletRequest)Proxy.newProxyInstance(ExpertCertificationDatabaseIT.class.getClassLoader(),new Class[]{HttpServletRequest.class},(proxy,method,args)->"getAttribute".equals(method.getName()) ? actor : null);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        for(long id:new long[]{3,2,1}){login(id);profiles.put(id,service.apply("P13测试方向","独立测试档案"));}
        assertEquals(Long.valueOf(3),jdbc.queryForObject("SELECT operator_id FROM biz_history WHERE obj_type='EXPERT_PROFILE' AND obj_id=?",Long.class,profiles.get(3L)));
    }
    private static void login(long id){actor=new SysUser();actor.setId(id);actor.setStatus("ENABLED");}
    private static void field(String name,Object value)throws Exception{Field f=target.getClass().getDeclaredField(name);f.setAccessible(true);f.set(target,value);}
    private static String status(long user){return jdbc.queryForObject("SELECT cert_status FROM expert_profile WHERE user_id=?",String.class,user);}
    @Test public void aHistoryFailureRollsBackProfileRoleAndAllHistory() throws Exception {
        login(1);long profile=profiles.get(2L);
        int before=jdbc.queryForObject("SELECT COUNT(*) FROM biz_history",Integer.class);
        BizHistoryService failing=(BizHistoryService)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{BizHistoryService.class},(proxy,method,args)->{
            try{method.invoke(history,args);}catch(InvocationTargetException e){throw e.getCause();}
            if("EXPERT_PROFILE".equals(args[0]))throw new IllegalStateException("M5 history fault after real write");
            return null;
        });
        field("historyService",failing);
        try{service.audit(profile,"APPROVED","回滚测试");fail();}catch(IllegalStateException expected){assertTrue(expected.getMessage().contains("M5 history fault"));}
        finally{field("historyService",history);}
        assertEquals("PENDING",status(2));assertFalse(roles.hasRole(2L,"EXPERT"));
        assertEquals(Integer.valueOf(before),jdbc.queryForObject("SELECT COUNT(*) FROM biz_history",Integer.class));
        assertEquals(Integer.valueOf(0),jdbc.queryForObject("SELECT COUNT(*) FROM notification WHERE biz_type='EXPERT_AUDIT' AND biz_id=?",Integer.class,profile));
        assertEquals(Integer.valueOf(0),jdbc.queryForObject("SELECT COUNT(*) FROM sys_user_role ur JOIN sys_role r ON r.id=ur.role_id WHERE ur.user_id=2 AND r.role_code='EXPERT'",Integer.class));
    }
    @Test public void bNotificationFalseDoesNotUndoCommittedApproval() throws Exception {
        login(2);long profile=profiles.get(1L);final int[] calls={0};
        field("notifyService",Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{NotifyService.class},(proxy,method,args)->{calls[0]++;assertEquals("APPROVED",status(1));return false;}));
        try{service.audit(profile,"APPROVED","通知false测试");}finally{field("notifyService",notify);}
        assertEquals(1,calls[0]);assertEquals("APPROVED",status(1));assertTrue(roles.hasRole(1L,"EXPERT"));
        assertEquals(Long.valueOf(2),jdbc.queryForObject("SELECT operator_id FROM biz_history WHERE obj_type='EXPERT_PROFILE' AND obj_id=? AND new_status='APPROVED'",Long.class,profile));
    }
    @Test public void cNotificationProxyExceptionDoesNotUndoCommittedApproval() throws Exception {
        login(1);long profile=profiles.get(2L);
        field("notifyService",Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{NotifyService.class},(proxy,method,args)->{assertEquals("APPROVED",status(2));throw new IllegalStateException("M5 notification boundary failure");}));
        try{service.audit(profile,"APPROVED","通知异常测试");}finally{field("notifyService",notify);}
        assertEquals("APPROVED",status(2));assertTrue(roles.hasRole(2L,"EXPERT"));
    }
    @Test public void dRollbackAfterNotificationRegistrationDoesNotConsumeRound() {
        login(2);long profile=profiles.get(3L);
        TransactionTemplate transaction=new TransactionTemplate(context.getBean(PlatformTransactionManager.class));
        try {
            transaction.execute(status->{
                service.audit(profile,"REJECTED","外层回滚测试");
                assertEquals(Integer.valueOf(1),jdbc.queryForObject("SELECT COUNT(*) FROM biz_history WHERE obj_type='EXPERT_PROFILE' AND obj_id=? AND old_status='PENDING'",Integer.class,profile));
                throw new IllegalStateException("rollback after notification registration");
            });
            fail();
        } catch(IllegalStateException expected) { assertEquals("rollback after notification registration",expected.getMessage()); }
        assertEquals("PENDING",status(3));
        assertEquals(Integer.valueOf(0),jdbc.queryForObject("SELECT COUNT(*) FROM biz_history WHERE obj_type='EXPERT_PROFILE' AND obj_id=? AND old_status='PENDING'",Integer.class,profile));
        assertEquals(Integer.valueOf(0),jdbc.queryForObject("SELECT COUNT(*) FROM notification WHERE receiver_id=3 AND biz_id=?",Integer.class,profile));
    }
    @Test public void ePublicNotificationContractDeduplicatesEachRoundAndKeepsLegacyDefault() {
        long profile=profiles.get(1L);String prefix="EXPERT_AUDIT#"+profile+"#R";
        assertTrue(notify.push(1L,NotifyService.BIZ_EXPERT_AUDIT,profile,prefix+1,"首次审核","驳回"));
        assertFalse(notify.push(1L,NotifyService.BIZ_EXPERT_AUDIT,profile,prefix+1,"重复首次审核","重复"));
        assertTrue(notify.push(1L,NotifyService.BIZ_EXPERT_AUDIT,profile,prefix+2,"重审","驳回"));
        assertTrue(notify.push(1L,NotifyService.BIZ_EXPERT_AUDIT,profile,prefix+3,"重审","审核通过"));
        assertFalse(notify.push(1L,NotifyService.BIZ_EXPERT_AUDIT,profile,prefix+3,"重复重审","重复"));
        assertEquals(Integer.valueOf(3),jdbc.queryForObject("SELECT COUNT(*) FROM notification WHERE receiver_id=1 AND biz_type='EXPERT_AUDIT' AND biz_id=?",Integer.class,profile));
        assertEquals("审核通过",jdbc.queryForObject("SELECT content FROM notification WHERE receiver_id=1 AND dedupe_key=?",String.class,prefix+3));
        assertTrue(notify.push(2L,NotifyService.BIZ_TASK_ASSIGN,900001L,"兼容旧调用","测试"));
        assertFalse(notify.push(2L,NotifyService.BIZ_TASK_ASSIGN,900001L,"TASK_ASSIGN#900001","同一默认键","测试"));
    }
    @AfterClass public static void close(){RequestContextHolder.resetRequestAttributes();if(context!=null)context.close();}
}
