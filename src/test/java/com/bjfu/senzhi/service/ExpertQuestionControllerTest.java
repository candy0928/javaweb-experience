package com.bjfu.senzhi.service;

import com.bjfu.senzhi.controller.qa.ExpertQuestionController;
import com.bjfu.senzhi.dto.ExpertQuestionPrefill;
import com.bjfu.senzhi.dto.identify.RelatedFileView;
import com.bjfu.senzhi.entity.ExpertQuestion;
import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.service.identify.FileAccessService;
import org.junit.*;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.ui.ExtendedModelMap;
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
    private final List<Object[]> sourceCalls=new ArrayList<Object[]>();
    private String key="uk_eq_no";
    @Before public void setup()throws Exception{
        Map<String,Long> forms=new LinkedHashMap<>();forms.put("3:form",null);attributes.put("m5QuestionForms",forms);attributes.put("m5QuestionCsrf","csrf");
        HttpSession session=(HttpSession)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{HttpSession.class},(p,m,a)->{if(m.getName().equals("getAttribute"))return attributes.get(a[0]);if(m.getName().equals("setAttribute")){attributes.put((String)a[0],a[1]);return null;}return null;});
        SysUser user=new SysUser();user.setId(3L);user.setStatus("ENABLED");request=(HttpServletRequest)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{HttpServletRequest.class},(p,m,a)->m.getName().equals("getSession")?session:m.getName().equals("getAttribute")?user:null);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));controller=new ExpertQuestionController();
        ExpertQuestionService service=(ExpertQuestionService)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{ExpertQuestionService.class},(p,m,a)->{attempts++;if(attempts<=failures)throw new DuplicateKeyException("duplicate "+key);if("createFromSource".equals(m.getName()))sourceCalls.add(a);return 9L;});
        Field f=controller.getClass().getDeclaredField("service");f.setAccessible(true);f.set(controller,service);
    }
    @After public void close(){RequestContextHolder.resetRequestAttributes();}
    private String create(){return controller.create("问题","植物","背景","csrf","form",request);}
    @Test public void retriesOnlyQuestionNumberCollisionAndCachesSuccessfulForm(){failures=2;assertEquals("redirect:/expert/question/9",create());assertEquals(3,attempts);assertEquals("redirect:/expert/question/9",create());assertEquals(3,attempts);}
    @Test public void doesNotRetryOtherUniqueConstraint(){failures=3;key="uk_other";try{create();fail();}catch(DuplicateKeyException expected){assertEquals(1,attempts);}}
    @Test public void stopsAfterThreeCollisionsWithoutConsumingForm(){failures=4;try{create();fail();}catch(BizException expected){assertEquals(503,expected.getCode());assertEquals(3,attempts);}failures=3;assertEquals("redirect:/expert/question/9",create());}
    /** 来源表单同样是“同一令牌只创建一次”：重复提交返回同一问题，不新增第二次写。 */
    @Test public void createFromSourceReusesTokenForIdentify(){
        String first=controller.createFromSource("标题","","","IDENTIFY",7L,1L,9L,null,"csrf","form",request);
        String second=controller.createFromSource("标题","","","IDENTIFY",7L,1L,9L,null,"csrf","form",request);
        assertEquals("redirect:/expert/question/9",first);
        assertEquals("redirect:/expert/question/9",second);
        assertEquals(1,attempts);
    }
    @Test public void createFromSourceRejectsUnknownToken(){
        try{controller.createFromSource("标题","","","IDENTIFY",7L,1L,9L,null,"csrf","missing",request);fail();}
        catch(BizException expected){assertEquals(409,expected.getCode());}
        assertEquals(0,attempts);
    }
    private void inject(Object target,String name,Object value)throws Exception{Field f=target.getClass().getDeclaredField(name);f.setAccessible(true);f.set(target,value);}
    private ExpertQuestionController controllerWith(ExpertQuestion question,FileAccessService access)throws Exception{
        ExpertQuestionController c=new ExpertQuestionController();
        ExpertQuestionService service=(ExpertQuestionService)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{ExpertQuestionService.class},(p,m,a)->{
            if("detail".equals(m.getName()))return question;
            if("replies".equals(m.getName())||"supplements".equals(m.getName()))return Collections.emptyList();
            if(m.getReturnType()==boolean.class)return false;
            return null;
        });
        inject(c,"service",service);inject(c,"fileAccess",access);return c;
    }
    @Test public void createFromSourcePassesParsedAttachmentIds(){
        controller.createFromSource("标题","","","IDENTIFY",7L,1L,9L,"5,3, 5","csrf","form",request);
        assertEquals(1,sourceCalls.size());
        assertEquals(Arrays.asList(5L,3L,5L),sourceCalls.get(0)[7]);
    }
    @Test public void createFromSourceRejectsMalformedAttachmentIds(){
        try{controller.createFromSource("标题","","","IDENTIFY",7L,1L,9L,"1,abc","csrf","form",request);fail();}
        catch(BizException expected){assertEquals(422,expected.getCode());}
        assertEquals(0,sourceCalls.size());
    }
    @Test public void detailLoadsQuestionAttachments()throws Exception{
        ExpertQuestion q=new ExpertQuestion();q.setId(9L);q.setAskerId(3L);q.setStatus("UNASSIGNED");
        final Object[] captured=new Object[3];
        FileAccessService access=(FileAccessService)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{FileAccessService.class},(p,m,a)->{
            if("listRelated".equals(m.getName())){
                captured[0]=a[0];captured[1]=a[1];captured[2]=a[2];
                RelatedFileView view=new RelatedFileView();view.setFileId(2L);view.setMediaType("IMAGE");
                List<RelatedFileView> list=new ArrayList<RelatedFileView>();list.add(view);return list;
            }
            return null;
        });
        ExtendedModelMap model=new ExtendedModelMap();
        assertEquals("qa/question_detail",controllerWith(q,access).detail(9L,request,model));
        assertEquals(Long.valueOf(3),captured[0]);
        assertEquals("QUESTION",captured[1]);
        assertEquals(Long.valueOf(9),captured[2]);
        assertEquals(1,((List<?>)model.get("attachments")).size());
    }
    @Test public void detailPropagatesAttachmentPolicyDenial()throws Exception{
        ExpertQuestion q=new ExpertQuestion();q.setId(9L);q.setAskerId(3L);q.setStatus("UNASSIGNED");
        FileAccessService access=(FileAccessService)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{FileAccessService.class},(p,m,a)->{
            if("listRelated".equals(m.getName()))throw new BizException(404,"附件不存在或不可访问");
            return null;
        });
        try{controllerWith(q,access).detail(9L,request,new ExtendedModelMap());fail();}
        catch(BizException expected){assertEquals(404,expected.getCode());}
    }
    private ExpertQuestionController controllerWithPrefill()throws Exception{
        ExpertQuestionController c=new ExpertQuestionController();
        ExpertQuestionService service=(ExpertQuestionService)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{ExpertQuestionService.class},(p,m,a)->{
            if("prefill".equals(m.getName()))return new ExpertQuestionPrefill(null,null,null,null,null,null,null);
            if(m.getReturnType()==boolean.class)return false;
            return null;
        });
        inject(c,"service",service);return c;
    }
    @Test public void newQuestionReusesM2UploadCsrf()throws Exception{
        attributes.put("m2FileUploadCsrf","fixed-token");
        ExtendedModelMap model=new ExtendedModelMap();
        controllerWithPrefill().newQuestion(null,null,null,null,null,request,model);
        assertEquals("fixed-token",model.get("uploadCsrf"));
        assertEquals("fixed-token",attributes.get("m2FileUploadCsrf"));
    }
}