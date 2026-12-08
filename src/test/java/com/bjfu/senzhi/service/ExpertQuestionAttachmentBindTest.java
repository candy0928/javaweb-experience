package com.bjfu.senzhi.service;

import com.bjfu.senzhi.dto.qa.IdentifySourceView;
import com.bjfu.senzhi.entity.ExpertQuestion;
import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.ChatMessageMapper;
import com.bjfu.senzhi.mapper.ExpertQuestionMapper;
import com.bjfu.senzhi.mapper.RoleMapper;
import com.bjfu.senzhi.mapper.qa.ExpertQuestionSourceMapper;
import com.bjfu.senzhi.service.identify.IdentifyFileService;
import com.bjfu.senzhi.service.impl.ExpertQuestionServiceImpl;
import com.bjfu.senzhi.service.qa.StaticSpeciesCards;
import org.junit.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import javax.servlet.http.HttpServletRequest;
import java.lang.reflect.*;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.Assert.*;

/**
 * QUESTION 附件绑定：唯一入口、升序去重、失败透传、上限、版本优先。
 * 只做服务层契约验证，不连数据库；真实事务/回滚由 gated DB IT 覆盖。
 */
public class ExpertQuestionAttachmentBindTest {
    private static final Long ACTOR=3L, RESULT_ID=7L, SPECIES_ID=1L, SOURCE_FILE=9L, QUESTION_ID=22L;
    private ExpertQuestionServiceImpl service;
    private final List<Long> bound=new ArrayList<Long>();
    private final List<String> boundTypes=new ArrayList<String>();
    private final List<Long> boundBizIds=new ArrayList<Long>();
    private final List<Long> boundActors=new ArrayList<Long>();
    private final List<String> events=new ArrayList<String>();
    private boolean bindFails;
    private int metadataChecks,writes,historyRecords;
    private ExpertQuestion question;

    private Object proxy(Class<?> type,InvocationHandler h){return Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{type},h);}
    private void field(String name,Object value)throws Exception{Field f=service.getClass().getDeclaredField(name);f.setAccessible(true);f.set(service,value);}
    private void login(long id){
        SysUser user=new SysUser();user.setId(id);user.setStatus("ENABLED");
        HttpServletRequest request=(HttpServletRequest)proxy(HttpServletRequest.class,(p,m,a)->m.getName().equals("getAttribute")?user:null);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }
    private IdentifySourceView source(){
        IdentifySourceView v=new IdentifySourceView();v.setResultId(RESULT_ID);v.setTaskId(5L);
        v.setSpeciesId(SPECIES_ID);v.setFileId(SOURCE_FILE);v.setTaskNo("ID-task-1");v.setTaskStatus("SUCCESS");
        v.setResultSource("SIMULATED");v.setConfidence(new BigDecimal("0.9"));v.setDescription("说明");
        return v;
    }
    @Before public void setup()throws Exception{
        service=new ExpertQuestionServiceImpl();login(ACTOR);
        question=new ExpertQuestion();question.setId(21L);question.setAskerId(ACTOR);question.setExpertId(4L);question.setStatus("NEED_SUPPLEMENT");
        field("roles",proxy(RoleService.class,(p,m,a)->"hasFunc".equals(m.getName())&&"ASK".equals(a[1])));
        field("actorLocks",proxy(RoleMapper.class,(p,m,a)->null));
        field("notifications",proxy(NotifyService.class,(p,m,a)->true));
        field("sourceMessages",proxy(ChatMessageMapper.class,(p,m,a)->null));
        field("identifySources",proxy(ExpertQuestionSourceMapper.class,(p,m,a)->source()));
        field("speciesCards",new StaticSpeciesCards());
        field("files",proxy(IdentifyFileService.class,(p,m,a)->{
            if("metadataMine".equals(m.getName())){metadataChecks++;return null;}
            if("bind".equals(m.getName())){
                if(bindFails)throw new BizException(404,"文件不存在或无权访问");
                events.add("bind");bound.add((Long)a[0]);boundTypes.add((String)a[1]);boundBizIds.add((Long)a[2]);boundActors.add((Long)a[3]);
                return 1L;
            }
            throw new AssertionError(m.getName());
        }));
        field("mapper",proxy(ExpertQuestionMapper.class,(p,m,a)->{
            switch(m.getName()){
                case "lockUser":return ACTOR;
                case "insert":writes++;ExpertQuestion q=(ExpertQuestion)a[0];q.setId(QUESTION_ID);return 1;
                case "lock":return question;
                case "historyVersion":return 2L;
                case "insertSupplement":events.add("insertSupplement");return 1;
                case "transition":events.add("transition");return 1;
                case "rounds":return 1;
                default:throw new AssertionError(m.getName());
            }
        }));
        field("history",proxy(BizHistoryService.class,(p,m,a)->{
            if("record".equals(m.getName())){events.add("history");historyRecords++;}
            return null;
        }));
    }
    @After public void close(){RequestContextHolder.resetRequestAttributes();}

    private Long create(List<Long> extras){
        return service.createFromSource("标题","","背景","IDENTIFY",RESULT_ID,SPECIES_ID,SOURCE_FILE,extras);
    }
    private void denied(int code,Runnable action){try{action.run();fail();}catch(BizException e){assertEquals(code,e.getCode());}}

    @Test public void sourceFileIsBoundWithQuestionTypeAndServerTruth(){
        assertEquals(QUESTION_ID.longValue(),create(null).longValue());
        assertEquals(Arrays.asList(SOURCE_FILE),bound);
        assertEquals(Arrays.asList("QUESTION"),boundTypes);
        assertEquals(Arrays.asList(QUESTION_ID),boundBizIds);
        assertEquals(Arrays.asList(ACTOR),boundActors);
        assertEquals(1,historyRecords);
    }

    @Test public void sourceAndExtrasAreMergedAscendingAndDeduplicated(){
        create(Arrays.asList(5L,3L,5L,SOURCE_FILE));
        assertEquals(Arrays.asList(3L,5L,SOURCE_FILE),bound);
    }

    @Test public void invalidExtraIsRejectedBeforeAnyBinding(){
        denied(422,()->create(Arrays.asList(0L)));
        assertEquals(0,bound.size());
        assertEquals(0,historyRecords);
    }

    @Test public void moreThanTenDistinctFilesIsRejectedBeforeBinding(){
        List<Long> extras=new ArrayList<Long>();
        for(long i=1;i<=11;i++)extras.add(i);
        denied(422,()->create(extras));
        assertEquals(0,bound.size());
        assertEquals(0,historyRecords);
    }

    @Test public void bindFailurePropagatesAndHistoryIsNotWritten(){
        bindFails=true;
        denied(404,()->create(null));
        assertEquals(0,historyRecords);
    }

    @Test public void plainTextCreationBindsNothing(){
        assertEquals(QUESTION_ID.longValue(),service.create("标题","","背景").longValue());
        assertEquals(0,bound.size());
        assertEquals(1,historyRecords);
    }

    @Test public void supplementChecksVersionBeforeBinding(){
        denied(409,()->service.execute(21L,"SUPPLEMENT",null,"补充正文",1L,Arrays.asList(SOURCE_FILE)));
        assertEquals(0,bound.size());
    }

    @Test public void threeOverloadsCarryTransactional()throws Exception{
        assertTransactional("createFromSource",8);
        assertTransactional("supplement",3);
        assertTransactional("execute",6);
    }
    private void assertTransactional(String name,int parameterCount)throws Exception{
        for(Method method:ExpertQuestionServiceImpl.class.getDeclaredMethods()){
            if(method.getName().equals(name) && method.getParameterTypes().length==parameterCount){
                assertNotNull(name+" 缺少 @Transactional",method.getAnnotation(Transactional.class));
                return;
            }
        }
        fail("未找到重载 "+name+"/"+parameterCount);
    }
    @Test public void exactlyTenDistinctFilesAreBound(){
        List<Long> extras=new ArrayList<Long>();
        for(long id=1;id<=10;id++)extras.add(id);
        create(extras);
        assertEquals(10,bound.size());
    }

    @Test public void duplicatesCountAfterDeduplication(){
        create(Arrays.asList(1L,1L,2L,3L,4L,5L,6L,7L,8L,9L,10L,9L));
        assertEquals(10,bound.size());
        assertEquals(Arrays.asList(1L,2L,3L,4L,5L,6L,7L,8L,9L,10L),bound);
    }

    @Test public void supplementInsertsThenBindsThenTransitions(){
        TransactionSynchronizationManager.initSynchronization();
        try{
            service.supplement(21L,"补充正文",Arrays.asList(SOURCE_FILE));
        }finally{
            TransactionSynchronizationManager.clearSynchronization();
        }
        assertEquals(Arrays.asList("insertSupplement","bind","transition","history"),events);
        assertEquals(Arrays.asList(SOURCE_FILE),bound);
        assertEquals(Arrays.asList("QUESTION"),boundTypes);
        assertEquals(Arrays.asList(21L),boundBizIds);
        assertEquals(Arrays.asList(ACTOR),boundActors);
    }

    @Test public void supplementBindFailureStopsBeforeTransition(){
        bindFails=true;
        TransactionSynchronizationManager.initSynchronization();
        try{
            denied(404,()->service.supplement(21L,"补充正文",Arrays.asList(SOURCE_FILE)));
        }finally{
            TransactionSynchronizationManager.clearSynchronization();
        }
        assertEquals(Arrays.asList("insertSupplement"),events);
        assertEquals(0,historyRecords);
    }
}