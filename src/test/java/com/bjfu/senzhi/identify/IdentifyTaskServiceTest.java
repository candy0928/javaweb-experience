package com.bjfu.senzhi.identify;

import com.bjfu.senzhi.service.*;
import com.bjfu.senzhi.service.impl.identify.IdentifyTaskServiceImpl;
import com.bjfu.senzhi.mapper.identify.IdentifyTaskMapper;
import com.bjfu.senzhi.entity.identify.*;
import com.bjfu.senzhi.dto.*;
import com.bjfu.senzhi.exception.BizException;
import org.junit.*;
import org.springframework.web.context.request.*;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.transaction.*;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import org.springframework.transaction.support.*;
import java.util.*;
import java.math.BigDecimal;
import java.lang.reflect.Proxy;
import java.util.stream.Collectors;
import static org.junit.Assert.*;

/** Mapper替身与Spring真实事务拦截器测试；不作为MySQL锁/回滚验收证据。 */
public class IdentifyTaskServiceTest {
    FakeTasks db;IdentifyFileServiceTest.FakeMapper files;IdentifyTaskServiceImpl service;
    boolean permission=true,expert=false,verify=false;
    @Before public void setup() {
        db=new FakeTasks();files=new IdentifyFileServiceTest.FakeMapper();
        RoleService roles=(RoleService)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{RoleService.class},(o,m,a)->{
            if("hasFunc".equals(m.getName()))return "IDENTIFY".equals(a[1])?permission:verify;
            if("hasRole".equals(m.getName()))return expert;return null;
        });
        service=new IdentifyTaskServiceImpl(db,files,roles);
        login(7L);FileInfo file=new FileInfo();file.setId(1L);file.setUploaderId(7L);file.setDeleted(0);file.setMediaType("IMAGE");file.setFileType("image/png");files.rows.put(1L,file);
    }
    @After public void clean(){RequestContextHolder.resetRequestAttributes();}
    void login(Long id){RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(new IdentifyFileControllerTest().request(id,new byte[0],true)));}
    Long task(){return service.createTask("ANIMAL_ID","IMAGE",1L);}
    void reject(int code, Runnable c){try{c.run();fail("Expected rejection");}catch(BizException e){assertEquals(code,e.getCode());}}
    @Test public void createsOwnedPendingImageWithServerTaskNumber(){Long id=task();IdentifyTask t=db.rows.get(id);assertEquals(Long.valueOf(7),t.submitterId);assertEquals("PENDING",t.status);assertEquals("SIMULATED",t.callMode);assertEquals(Long.valueOf(1),t.fileId);assertTrue(t.taskNo.length()<=40);assertNotEquals(t.taskNo,db.rows.get(task()).taskNo);}
    @Test public void createsSoundTaskUsingAlreadyUploadedAudio(){files.rows.get(1L).setMediaType("AUDIO");files.rows.get(1L).setFileType("audio/mpeg");assertEquals("SOUND_ID",db.rows.get(service.createTask("SOUND_ID","AUDIO",1L)).taskType);}
    @Test public void loginRequired(){RequestContextHolder.resetRequestAttributes();reject(401,()->task());assertTrue(db.rows.isEmpty());}
    @Test public void identifyPermissionRequired(){permission=false;reject(403,()->task());}
    @Test public void taskTypeAndMediaMustMatch(){reject(422,()->service.createTask("SOUND_ID","IMAGE",1L));reject(422,()->service.createTask("FAKE","IMAGE",1L));}
    @Test public void fileMediaMustMatch(){reject(422,()->service.createTask("SOUND_ID","AUDIO",1L));}
    @Test public void cannotUseOtherOwnersOrDeletedFiles(){files.rows.get(1L).setUploaderId(8L);reject(404,()->task());files.rows.get(1L).setUploaderId(7L);files.rows.get(1L).setDeleted(1);reject(404,()->task());}
    @Test public void fileMimeMustBeSupported(){files.rows.get(1L).setFileType("text/html");reject(415,()->task());}
    @Test public void savesLogicalSpeciesAndConfidenceAndCompletesTask(){Long task=task();Long id=service.saveResult(task,99999L,new BigDecimal("0.87654"),"SIMULATED");IdentifyResult r=db.results.get(id);assertEquals(Long.valueOf(99999),r.speciesId);assertEquals(new BigDecimal("0.8765"),r.score);assertEquals("SUCCESS",db.rows.get(task).status);assertEquals(1,db.locks);}
    // 正式真值ID只出现在测试中；Mapper为替身，不代表物种表或MySQL写入已经验收。
    private void assertAgreedSpeciesRoundTrip(Long speciesId,String type) {
        Long taskId=service.createTask(type,"IMAGE",1L);
        Long resultId=service.saveResult(taskId,speciesId,new BigDecimal("0.9200"),"SIMULATED");
        IdentifyResult saved=db.results.get(resultId);
        assertEquals(speciesId,saved.speciesId);assertEquals(taskId,saved.taskId);
        assertEquals("SIMULATED",saved.resultSource);assertEquals(new BigDecimal("0.9200"),saved.score);
        assertEquals("SUCCESS",db.rows.get(taskId).status);
        assertEquals(speciesId,service.detailMine(taskId).results.stream().filter(r->resultId.equals(r.id)).findFirst().get().speciesId);
    }
    @Test public void savesPublishedSpeciesId1ForPlant(){assertAgreedSpeciesRoundTrip(1L,"PLANT_ID");}
    @Test public void savesPublishedSpeciesId7(){assertAgreedSpeciesRoundTrip(7L,"ANIMAL_ID");}
    @Test public void savesPublishedSpeciesId9(){assertAgreedSpeciesRoundTrip(9L,"ANIMAL_ID");}
    @Test public void savesPublishedSpeciesId10(){assertAgreedSpeciesRoundTrip(10L,"ANIMAL_ID");}
    @Test public void speciesMayBeUnknownAndConfidenceBoundaryAllowed(){Long id=task();service.saveResult(id,null,BigDecimal.ZERO,"SIMULATED");assertNull(db.results.get(1L).speciesId);service.saveResult(task(),1L,BigDecimal.ONE,"MODEL");}
    @Test public void rejectsInvalidConfidenceAndSpecies(){Long id=task();for(BigDecimal c:new BigDecimal[]{null,new BigDecimal("-0.01"),new BigDecimal("1.01")})reject(422,()->service.saveResult(id,1L,c,"SIMULATED"));reject(422,()->service.saveResult(id,0L,BigDecimal.ONE,"SIMULATED"));assertTrue(db.results.isEmpty());}
    @Test public void rejectsInventedSourceAndExpertSpoofing(){Long id=task();reject(422,()->service.saveResult(id,1L,BigDecimal.ONE,"FAKE"));reject(403,()->service.saveResult(id,1L,BigDecimal.ONE,"EXPERT"));}
    @Test public void expertSourceRequiresRoleAndPermission(){Long id=task();expert=true;reject(403,()->service.saveResult(id,1L,BigDecimal.ONE,"EXPERT"));verify=true;service.saveResult(id,1L,BigDecimal.ONE,"EXPERT");}
    @Test public void resultSaveChecksTaskOwnership(){Long id=task();login(8L);reject(404,()->service.saveResult(id,1L,BigDecimal.ONE,"SIMULATED"));assertTrue(db.results.isEmpty());}
    @Test public void completedTaskRejectsSecondResult(){Long id=task();service.saveResult(id,1L,BigDecimal.ONE,"SIMULATED");reject(409,()->service.saveResult(id,2L,BigDecimal.ONE,"SIMULATED"));assertEquals(1,db.results.size());}
    @Test public void allowedAndForbiddenStateTransitions(){Long id=task();service.markProcessing(id);assertEquals("PROCESSING",db.rows.get(id).status);reject(409,()->service.markProcessing(id));service.markFailed(id);assertEquals("FAILED",db.rows.get(id).status);reject(409,()->service.saveResult(id,1L,BigDecimal.ONE,"SIMULATED"));reject(409,()->service.markFailed(id));}
    @Test public void pendingMayFailWithoutResults(){Long id=task();service.markFailed(id);assertEquals("FAILED",db.rows.get(id).status);}
    @Test public void stateChangesEnforceOwnership(){Long id=task();login(8L);reject(404,()->service.markFailed(id));reject(404,()->service.markProcessing(id));}
    @Test public void detailIsOwnedAndReturnsResults(){Long id=task();service.saveResult(id,1L,BigDecimal.ONE,"SIMULATED");assertEquals(1,service.detailMine(id).results.size());login(8L);reject(404,()->service.detailMine(id));}
    @Test public void paginationClampsAndIsolatesOwners(){for(int i=0;i<12;i++)task();PageResult<IdentifyTask> page=service.pageMine(new PageQuery(Integer.MAX_VALUE,10));assertEquals(12,page.getTotal());assertEquals(2,page.getPageNum());assertEquals(2,page.getList().size());login(8L);assertEquals(0,service.pageMine(null).getTotal());}
    @Test public void deletedTasksAreHidden(){Long id=task();db.rows.get(id).deleted=1;reject(404,()->service.detailMine(id));assertEquals(0,service.pageMine(null).getTotal());}
    @Test public void springTransactionRollsBackResultAndStateWhenCompletionFails(){
        Long id=task();db.failSuccess=true;final boolean[] rollback={false};
        AbstractPlatformTransactionManager tx=new AbstractPlatformTransactionManager(){
            Map<Long,String> states;Map<Long,IdentifyResult> results;
            protected Object doGetTransaction(){return new Object();}
            protected void doBegin(Object o,TransactionDefinition d){states=new HashMap<>();db.rows.forEach((k,v)->states.put(k,v.status));results=new LinkedHashMap<>(db.results);}
            protected void doCommit(DefaultTransactionStatus s){}
            protected void doRollback(DefaultTransactionStatus s){rollback[0]=true;states.forEach((k,v)->db.rows.get(k).status=v);db.results.clear();db.results.putAll(results);}
        };
        ProxyFactory factory=new ProxyFactory(service);factory.addAdvice(new TransactionInterceptor(tx,new AnnotationTransactionAttributeSource()));
        IdentifyTaskService proxied=(IdentifyTaskService)factory.getProxy();
        reject(409,()->proxied.saveResult(id,1L,BigDecimal.ONE,"SIMULATED"));assertTrue(rollback[0]);assertTrue(db.results.isEmpty());assertEquals("PENDING",db.rows.get(id).status);
    }
    static class FakeTasks implements IdentifyTaskMapper {
        Map<Long,IdentifyTask> rows=new LinkedHashMap<>();Map<Long,IdentifyResult> results=new LinkedHashMap<>();int locks;boolean failSuccess;
        public int insertTask(IdentifyTask t){t.id=(long)rows.size()+1;t.deleted=0;rows.put(t.id,t);return 1;}
        public IdentifyTask findOwned(Long id,Long owner){IdentifyTask t=rows.get(id);return t!=null&&owner.equals(t.submitterId)&&Integer.valueOf(0).equals(t.deleted)?t:null;}
        public IdentifyTask lockOwned(Long id,Long owner){locks++;return findOwned(id,owner);}
        public long countOwned(Long owner){return rows.values().stream().filter(t->findOwned(t.id,owner)!=null).count();}
        public List<IdentifyTask> pageOwned(Long owner,int offset,int limit){return rows.values().stream().filter(t->findOwned(t.id,owner)!=null).skip(offset).limit(limit).collect(Collectors.toList());}
        public List<IdentifyResult> resultsOwned(Long id,Long owner){if(findOwned(id,owner)==null)return Collections.emptyList();return results.values().stream().filter(r->id.equals(r.taskId)).collect(Collectors.toList());}
        public int start(Long id,Long owner){IdentifyTask t=findOwned(id,owner);if(t==null||!"PENDING".equals(t.status))return 0;t.status="PROCESSING";return 1;}
        public int succeed(Long id,Long owner){IdentifyTask t=findOwned(id,owner);if(failSuccess||t==null||!"PROCESSING".equals(t.status))return 0;t.status="SUCCESS";return 1;}
        public int fail(Long id,Long owner){IdentifyTask t=findOwned(id,owner);if(t==null||!Arrays.asList("PENDING","PROCESSING").contains(t.status))return 0;t.status="FAILED";return 1;}
        public int insertResult(IdentifyResult r){r.id=(long)results.size()+1;results.put(r.id,r);return 1;}
    }
}
