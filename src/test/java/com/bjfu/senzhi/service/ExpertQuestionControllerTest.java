package com.bjfu.senzhi.service;

import com.bjfu.senzhi.controller.qa.ExpertQuestionController;
import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.exception.BizException;
import org.junit.*;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.web.context.request.*;
import javax.servlet.http.*;
import java.lang.reflect.*;
import java.util.*;
import static org.junit.Assert.*;

/** 编号碰撞必须在Service事务之外重试，不能吞其他唯一键异常。 */
public class ExpertQuestionControllerTest {
    private final Map<String,Object> attributes=new HashMap<>();
    private ExpertQuestionController controller;
    private HttpServletRequest request;
    private int attempts,failures;
    private String key="uk_eq_no";
    @Before public void setup()throws Exception{
        Map<String,Long> forms=new LinkedHashMap<>();forms.put("3:form",null);attributes.put("m5QuestionForms",forms);attributes.put("m5QuestionCsrf","csrf");
        HttpSession session=(HttpSession)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{HttpSession.class},(p,m,a)->{if(m.getName().equals("getAttribute"))return attributes.get(a[0]);if(m.getName().equals("setAttribute")){attributes.put((String)a[0],a[1]);return null;}return null;});
        SysUser user=new SysUser();user.setId(3L);user.setStatus("ENABLED");request=(HttpServletRequest)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{HttpServletRequest.class},(p,m,a)->m.getName().equals("getSession")?session:m.getName().equals("getAttribute")?user:null);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));controller=new ExpertQuestionController();
        ExpertQuestionService service=(ExpertQuestionService)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{ExpertQuestionService.class},(p,m,a)->{attempts++;if(attempts<=failures)throw new DuplicateKeyException("duplicate "+key);return 9L;});
        Field f=controller.getClass().getDeclaredField("service");f.setAccessible(true);f.set(controller,service);
    }
    @After public void close(){RequestContextHolder.resetRequestAttributes();}
    private String create(){return controller.create("问题","植物","背景","csrf","form",request);}
    @Test public void retriesOnlyQuestionNumberCollisionAndCachesSuccessfulForm(){failures=2;assertEquals("redirect:/expert/question/9",create());assertEquals(3,attempts);assertEquals("redirect:/expert/question/9",create());assertEquals(3,attempts);}
    @Test public void doesNotRetryOtherUniqueConstraint(){failures=3;key="uk_other";try{create();fail();}catch(DuplicateKeyException expected){assertEquals(1,attempts);}}
    @Test public void stopsAfterThreeCollisionsWithoutConsumingForm(){failures=4;try{create();fail();}catch(BizException expected){assertEquals(503,expected.getCode());assertEquals(3,attempts);}failures=3;assertEquals("redirect:/expert/question/9",create());}
    /** 来源表单同样是“同一令牌只创建一次”：重复提交返回同一问题，不新增第二次写。 */
    @Test public void createFromSourceReusesTokenForIdentify(){
        String first=controller.createFromSource("标题","","","IDENTIFY",7L,1L,9L,"csrf","form",request);
        String second=controller.createFromSource("标题","","","IDENTIFY",7L,1L,9L,"csrf","form",request);
        assertEquals("redirect:/expert/question/9",first);
        assertEquals("redirect:/expert/question/9",second);
        assertEquals(1,attempts);
    }
    @Test public void createFromSourceRejectsUnknownToken(){
        try{controller.createFromSource("标题","","","IDENTIFY",7L,1L,9L,"csrf","missing",request);fail();}
        catch(BizException expected){assertEquals(409,expected.getCode());}
        assertEquals(0,attempts);
    }
}
