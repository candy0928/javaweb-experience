package com.bjfu.senzhi.identify;
import com.bjfu.senzhi.service.RoleService;
import com.bjfu.senzhi.service.identify.VerificationService;
import com.bjfu.senzhi.service.impl.identify.VerificationServiceImpl;
import com.bjfu.senzhi.mapper.identify.VerificationMapper;
import com.bjfu.senzhi.entity.identify.*;
import com.bjfu.senzhi.dto.*;
import com.bjfu.senzhi.dto.identify.PendingVerification;
import com.bjfu.senzhi.exception.*;
import org.junit.*;
import org.springframework.web.context.request.*;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.transaction.*;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import org.springframework.transaction.support.*;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;
import static org.junit.Assert.*;

/** Mapper为替身，Spring事务拦截器真实运行；不代表MySQL并发或持久化验收。 */
public class VerificationServiceTest {
    FakeMapper db;VerificationServiceImpl service;boolean permission=true;
    @Before public void setup(){
        db=new FakeMapper();RoleService roles=(RoleService)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{RoleService.class},(o,m,a)->"hasFunc".equals(m.getName())&&"VERIFY".equals(a[1])&&permission);
        service=new VerificationServiceImpl(db,roles);login(7L);
        IdentifyResult r=new IdentifyResult();r.id=101L;r.taskId=11L;r.speciesId=33L;r.score=new BigDecimal("0.9000");r.resultSource="SIMULATED";r.deleted=0;
        db.results.put(r.id,r);db.states.put(11L,"SUCCESS");
    }
    @After public void cleanup(){RequestContextHolder.resetRequestAttributes();}
    void login(Long id){RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(new IdentifyFileControllerTest().request(id,new byte[0],true)));}
    void reject(int code,Runnable c){try{c.run();fail("Expected rejection");}catch(BizException e){assertEquals(code,e.getCode());}}
    @Test public void verifyPermissionCanSeeAllSuccessfulUnreviewedResults(){assertEquals(1,service.listPending(null).getTotal());assertEquals(Long.valueOf(101),service.listPending(null).getList().get(0).resultId);}
    @Test public void deniedListMapsToReal403()throws Exception{
        permission=false;
        try{service.listPending(null);fail();}
        catch(BizException e){
            assertEquals(403,e.getCode());
            Object handled=new GlobalExceptionHandler().handleBiz(e,new IdentifyFileControllerTest().request(7L,new byte[0],true));
            assertTrue(handled instanceof org.springframework.http.ResponseEntity);
            org.springframework.http.ResponseEntity<?> response=(org.springframework.http.ResponseEntity<?>)handled;
            assertEquals(403,response.getStatusCodeValue());
            com.fasterxml.jackson.databind.JsonNode body=new com.fasterxml.jackson.databind.ObjectMapper().readTree((String)response.getBody());
            assertEquals(403,body.path("code").asInt());
            assertEquals(e.getMessage(),body.path("message").asText());
        }
        assertEquals(0,db.reads);
    }
    @Test public void loginRequiredForBothOperations(){RequestContextHolder.resetRequestAttributes();reject(401,()->service.listPending(null));reject(401,()->service.submit(101L,"CONFIRMED",null,null));}
    @Test public void activeReviewIsExcludedAndDeletedReviewIsNot(){service.submit(101L,"CONFIRMED",null,null);assertEquals(0,service.listPending(null).getTotal());db.records.get(1L).deleted=1;assertEquals(1,service.listPending(null).getTotal());}
    @Test public void nonSuccessTasksExcludedAndCannotSubmit(){for(String s:Arrays.asList("PENDING","PROCESSING","FAILED")){db.states.put(11L,s);assertEquals(0,service.listPending(null).getTotal());reject(404,()->service.submit(101L,"CONFIRMED",null,null));}}
    @Test public void deletedResultOrTaskExcluded(){db.results.get(101L).deleted=1;assertEquals(0,service.listPending(null).getTotal());reject(404,()->service.submit(101L,"CONFIRMED",null,null));db.results.get(101L).deleted=0;db.deletedTasks.add(11L);assertEquals(0,service.listPending(null).getTotal());reject(404,()->service.submit(101L,"CONFIRMED",null,null));}
    @Test public void submitsResultLevelConclusionAndSnapshotWithoutChangingResult(){Long id=service.submit(101L,"CONFIRMED","  已确认  ",7L);Verification v=db.records.get(id);assertEquals("IDENTIFY_RESULT",v.objectType);assertEquals(Long.valueOf(101),v.objectId);assertEquals(Long.valueOf(7),v.expertId);assertEquals(Long.valueOf(7),v.createBy);assertEquals(Long.valueOf(33),v.speciesId);assertEquals("已确认",v.opinion);assertTrue(v.beforeSnapshot.contains("101"));assertEquals("SIMULATED",db.results.get(101L).resultSource);assertEquals(1,db.locks);}
    @Test public void nonexistentResultRejected(){reject(404,()->service.submit(999L,"CONFIRMED",null,null));assertTrue(db.records.isEmpty());}
    @Test public void duplicateSubmitRejected(){service.submit(101L,"CONFIRMED",null,null);reject(409,()->service.submit(101L,"UNCERTAIN",null,null));assertEquals(1,db.records.size());}
    @Test public void deniedSubmitNeverWrites(){permission=false;reject(403,()->service.submit(101L,"CONFIRMED",null,7L));assertTrue(db.records.isEmpty());assertEquals(0,db.locks);}
    @Test public void forgedExpertCannotOverrideLoginIdentity(){reject(403,()->service.submit(101L,"CONFIRMED",null,8L));assertTrue(db.records.isEmpty());assertEquals(0,db.locks);Long id=service.submit(101L,"CONFIRMED",null,null);assertEquals(Long.valueOf(7),db.records.get(id).expertId);}
    @Test public void validatesDecisionAndSupplementOpinion(){reject(422,()->service.submit(101L,"FAKE",null,null));reject(422,()->service.submit(101L,"NEED_SUPPLEMENT","  ",null));Long id=service.submit(101L,"NEED_SUPPLEMENT","请补充图片",null);assertNull(db.records.get(id).speciesId);}
    @Test public void validatesIdsAndRemarkLength(){reject(422,()->service.submit(null,"CONFIRMED",null,null));reject(422,()->service.submit(0L,"CONFIRMED",null,null));reject(422,()->service.submit(101L,"CONFIRMED",String.join("",Collections.nCopies(1001,"字")),null));}
    @Test public void paginationUsesSharedPageSemantics(){for(long i=102;i<114;i++){IdentifyResult r=new IdentifyResult();r.id=i;r.taskId=11L;r.deleted=0;db.results.put(i,r);}PageResult<PendingVerification> p=service.listPending(new PageQuery(Integer.MAX_VALUE,10));assertEquals(13,p.getTotal());assertEquals(2,p.getPageNum());assertEquals(3,p.getList().size());}
    @Test public void failedPersistenceRollsBackThroughSpringProxy(){
        final boolean[] rolled={false};db.failAfterWrite=true;
        AbstractPlatformTransactionManager tx=new AbstractPlatformTransactionManager(){
            Map<Long,Verification> saved;
            protected Object doGetTransaction(){return new Object();}
            protected void doBegin(Object o,TransactionDefinition d){saved=new LinkedHashMap<>(db.records);}
            protected void doCommit(DefaultTransactionStatus s){}
            protected void doRollback(DefaultTransactionStatus s){rolled[0]=true;db.records.clear();db.records.putAll(saved);}
        };
        ProxyFactory factory=new ProxyFactory(service);factory.addAdvice(new TransactionInterceptor(tx,new AnnotationTransactionAttributeSource()));VerificationService proxied=(VerificationService)factory.getProxy();
        try{proxied.submit(101L,"CONFIRMED",null,null);fail();}catch(IllegalStateException expected){}
        assertTrue(rolled[0]);assertTrue(db.records.isEmpty());assertEquals(1,service.listPending(null).getTotal());
    }
    @Test public void zeroAffectedRowIsFailure(){db.zeroInsert=true;reject(500,()->service.submit(101L,"CONFIRMED",null,null));}
    static class FakeMapper implements VerificationMapper {
        Map<Long,IdentifyResult> results=new LinkedHashMap<>();Map<Long,String> states=new HashMap<>();Set<Long> deletedTasks=new HashSet<>();Map<Long,Verification> records=new LinkedHashMap<>();int locks,reads;boolean failAfterWrite,zeroInsert;
        boolean successful(IdentifyResult r){return r!=null&&Integer.valueOf(0).equals(r.deleted)&&"SUCCESS".equals(states.get(r.taskId))&&!deletedTasks.contains(r.taskId);}
        Long active(Long id){return records.values().stream().filter(v->"IDENTIFY_RESULT".equals(v.objectType)&&id.equals(v.objectId)&&Integer.valueOf(0).equals(v.deleted)).map(v->v.id).findFirst().orElse(null);}
        List<IdentifyResult> pending(){return results.values().stream().filter(r->successful(r)&&active(r.id)==null).collect(Collectors.toList());}
        public long countPending(){reads++;return pending().size();}
        public List<PendingVerification> pagePending(int offset,int limit){return pending().stream().skip(offset).limit(limit).map(r->{PendingVerification p=new PendingVerification();p.resultId=r.id;p.taskId=r.taskId;return p;}).collect(Collectors.toList());}
        public IdentifyResult lockSuccessfulResult(Long id){locks++;IdentifyResult r=results.get(id);return successful(r)?r:null;}
        public Long lockActiveVerification(Long id){return active(id);}
        public int insert(Verification v){if(zeroInsert)return 0;v.id=(long)records.size()+1;v.deleted=0;records.put(v.id,v);if(failAfterWrite)throw new IllegalStateException("mock persistence failure");return 1;}
    }
}
