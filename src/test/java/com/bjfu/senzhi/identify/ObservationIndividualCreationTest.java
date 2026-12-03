package com.bjfu.senzhi.identify;
import com.bjfu.senzhi.dto.identify.*;import com.bjfu.senzhi.service.identify.*;import com.bjfu.senzhi.service.*;import com.bjfu.senzhi.mapper.identify.*;import com.bjfu.senzhi.entity.identify.*;import com.bjfu.senzhi.exception.BizException;
import org.junit.*;import static org.junit.Assert.*;import java.util.*;import java.lang.reflect.*;import java.util.concurrent.*;import java.util.concurrent.locks.*;
import org.springframework.aop.framework.ProxyFactory;import org.springframework.transaction.*;import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;import org.springframework.transaction.interceptor.TransactionInterceptor;import org.springframework.transaction.support.*;import org.springframework.web.context.request.RequestContextHolder;
/** 全部为Mapper替身+Spring代理；不执行真实MySQL。 */
public class ObservationIndividualCreationTest {
 IndividualServiceTest fixture;ObservationIndividualCreation target,service;boolean permission=true,species=true;ObservationContextResolver.Context context;String code="ORG1";final ReentrantLock unit=new ReentrantLock();
 @Before public void setup(){fixture=new IndividualServiceTest();fixture.setup();fixture.db.rows=new ConcurrentHashMap<>();context=new ObservationContextResolver.Context(7L,2L,6L,3L);
  RoleService roles=(RoleService)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{RoleService.class},(p,m,a)->m.getName().equals("hasFunc")&&permission);
  ObservationIndividualMapper numbers=new ObservationIndividualMapper(){public String lockOrganizationCode(Long org){unit.lock();if(TransactionSynchronizationManager.isSynchronizationActive())TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronizationAdapter(){public void afterCompletion(int status){unit.unlock();}});else unit.unlock();return code;}
   public List<String> lockCodes(Long org){List<String> list=new ArrayList<>();for(Individual r:fixture.db.rows.values())list.add(r.getIndividualCode());return list;}};
  target=new ObservationIndividualCreation(fixture.db,numbers,roles);set(target,"contexts",(ObservationContextResolver)(key,user)->context);set(target,"references",(FieldIntegration)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{FieldIntegration.class},(p,m,a)->species));
  ProxyFactory pf=new ProxyFactory(target);pf.setProxyTargetClass(true);pf.addAdvice(new TransactionInterceptor(tx(),new AnnotationTransactionAttributeSource()));service=(ObservationIndividualCreation)pf.getProxy();
 }
 @After public void cleanup(){fixture.done();}
 static void set(Object o,String key,Object v){try{Field f=o.getClass().getDeclaredField(key);f.setAccessible(true);f.set(o,v);}catch(Exception e){throw new AssertionError(e);}}
 ObservationIndividualInput input(){ObservationIndividualInput i=new ObservationIndividualInput();i.setSpeciesId(6L);i.setName("现场个体");i.setFeatures("原创测试特征");return i;}
 Long create(){return service.create("server-draft-key",input());}
 void reject(int code,Runnable action){fixture.reject(code,action);}
 PlatformTransactionManager tx(){return new AbstractPlatformTransactionManager(){ThreadLocal<Boolean> active=new ThreadLocal<>();ThreadLocal<Set<Long>> before=new ThreadLocal<>();protected Object doGetTransaction(){return new Object();}protected boolean isExistingTransaction(Object o){return Boolean.TRUE.equals(active.get());}protected void doBegin(Object o,TransactionDefinition d){active.set(true);before.set(new HashSet<>(fixture.db.rows.keySet()));}protected void doCommit(DefaultTransactionStatus s){}protected void doRollback(DefaultTransactionStatus s){fixture.db.rows.keySet().retainAll(before.get());}protected void doCleanupAfterCompletion(Object o){active.remove();before.remove();}};}
 @Test public void createsGeneratedCodeThroughSpringProxy(){assertTrue(org.springframework.aop.support.AopUtils.isAopProxy(service));Long id=create();assertEquals("ORG1-IND-1",fixture.db.rows.get(id).getIndividualCode());assertEquals(Long.valueOf(7),fixture.db.rows.get(id).getCreateBy());}
 @Test public void requiresUnit(){context=new ObservationContextResolver.Context(7L,null,6L,3L);reject(422,()->create());}
 @Test public void requiresTaskExec(){permission=false;reject(403,()->create());}
 @Test public void requiresMembership(){fixture.db.membership=false;reject(403,()->create());}
 @Test public void rejectsInvalidSpecies(){species=false;reject(422,()->create());}
 @Test public void rejectsMismatchedSpecies(){context=new ObservationContextResolver.Context(7L,2L,10L,3L);reject(422,()->create());}
 @Test public void rejectsMissingUnitCode(){code=null;reject(422,()->create());}
 @Test public void noResolverFailsClosed(){set(target,"contexts",null);reject(503,()->create());}
 @Test public void noSessionFailsClosed(){RequestContextHolder.resetRequestAttributes();reject(401,()->create());}
 @Test public void deletedCodesStillConsumeSequence(){Long id=create();fixture.db.rows.get(id).setDeleted(1);assertEquals("ORG1-IND-2",fixture.db.rows.get(create()).getIndividualCode());}
 @Test public void ignoresMismatchedContextActor(){context=new ObservationContextResolver.Context(9L,2L,6L,3L);reject(403,()->create());}
 @Test public void simulatedConcurrentTransactionsGenerateUniqueCodes()throws Exception{ExecutorService pool=Executors.newFixedThreadPool(4);try{List<Future<Long>> out=new ArrayList<>();for(int n=0;n<12;n++)out.add(pool.submit(()->{fixture.login(7L);try{return create();}finally{RequestContextHolder.resetRequestAttributes();}}));Set<Long> ids=new HashSet<>();for(Future<Long> f:out)ids.add(f.get(10,TimeUnit.SECONDS));assertEquals(12,ids.size());assertEquals(12,fixture.db.rows.values().stream().map(Individual::getIndividualCode).distinct().count());}finally{pool.shutdownNow();}}
 @Test public void outerRollbackIncludesCreatedIndividual(){PlatformTransactionManager manager=tx();ProxyFactory pf=new ProxyFactory(target);pf.setProxyTargetClass(true);pf.addAdvice(new TransactionInterceptor(manager,new AnnotationTransactionAttributeSource()));ObservationIndividualCreation joined=(ObservationIndividualCreation)pf.getProxy();try{new TransactionTemplate(manager).execute(s->{joined.create("key",input());throw new IllegalStateException("observation failure");});fail();}catch(IllegalStateException expected){}assertTrue(fixture.db.rows.isEmpty());}
 @Test public void individualEntryDelegatesThroughRequiredProxy(){set(fixture.service,"observationCreation",service);assertNotNull(fixture.service.createForObservation("key",input()));}
}
