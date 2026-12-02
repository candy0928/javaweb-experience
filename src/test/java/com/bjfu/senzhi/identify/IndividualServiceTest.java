package com.bjfu.senzhi.identify;
import com.bjfu.senzhi.dto.*;
import com.bjfu.senzhi.dto.identify.*;
import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.entity.identify.Individual;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.identify.IndividualMapper;
import com.bjfu.senzhi.service.FieldIntegration;
import com.bjfu.senzhi.service.identify.IndividualService;
import com.bjfu.senzhi.service.impl.identify.IndividualServiceImpl;
import org.junit.*;
import org.springframework.web.context.request.*;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.transaction.*;
import org.springframework.transaction.support.*;
import org.springframework.transaction.interceptor.*;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import java.lang.reflect.Proxy;
import java.util.*;
import java.util.stream.Collectors;
import static org.junit.Assert.*;
/** Mapper替身及Spring事务代理测试，不连接真实MySQL。 */
public class IndividualServiceTest {
 Fake db; IndividualServiceImpl service; boolean validSpecies;
 @Before public void setup(){db=new Fake();service=new IndividualServiceImpl(db);validSpecies=true;
  FieldIntegration integration=(FieldIntegration)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{FieldIntegration.class},(p,m,a)->{
   if(m.getName().equals("speciesExists"))return validSpecies;
   throw new UnsupportedOperationException(m.getName());
  });setReferences(integration);login(7L);
 }
 @After public void done(){RequestContextHolder.resetRequestAttributes();}
 void setReferences(FieldIntegration integration){try{java.lang.reflect.Field f=IndividualServiceImpl.class.getDeclaredField("references");f.setAccessible(true);f.set(service,integration);}catch(ReflectiveOperationException ex){throw new AssertionError(ex);}}
 void login(Long id){RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(new IdentifyFileControllerTest().request(id,new byte[0],true)));}

 IndividualCreateCommand input(){IndividualCreateCommand c=new IndividualCreateCommand();c.setOrgId(2L);c.setSpeciesId(6L);c.setAreaId(3L);c.setIndividualCode("MONKEY-01");c.setIndividualName("观察个体");return c;}
 Long create(){return service.createIndividual(input());}
 void reject(int code,Runnable action){try{action.run();fail("expected BizException");}catch(BizException ex){assertEquals(code,ex.getCode());}}
 @Test public void createsWithSessionIdentityAndReturnsId(){Long id=create();assertNotNull(id);assertEquals(Long.valueOf(7),db.rows.get(id).getCreateBy());assertEquals(Long.valueOf(6),service.getIndividual(id).getSpeciesId());}
 @Test public void duplicateNumberReturns409(){create();reject(409,()->create());assertEquals(1,db.rows.size());}
 @Test public void duplicateCaseInsensitiveAndDeletedCodeStillReserved(){Long id=create();db.rows.get(id).setDeleted(1);IndividualCreateCommand c=input();c.setIndividualCode("monkey-01");reject(409,()->service.createIndividual(c));}
 @Test public void invalidSpeciesRejected(){validSpecies=false;reject(422,()->create());assertTrue(db.rows.isEmpty());}
 @Test public void unavailableSpeciesAdapterFailsClosed(){setReferences(null);reject(503,()->create());assertTrue(db.rows.isEmpty());}
 @Test public void invalidOrganizationRejected(){db.organization=false;reject(422,()->create());}
 @Test public void zeroAndNullOrganizationRejected(){IndividualCreateCommand c=input();c.setOrgId(null);reject(422,()->service.createIndividual(c));c.setOrgId(0L);reject(422,()->service.createIndividual(c));}
 @Test public void nonMemberCannotCreate(){login(9L);reject(403,()->create());}
 @Test public void invalidOrCrossOrganizationAreaRejected(){db.area=false;reject(422,()->create());assertTrue(db.rows.isEmpty());}
 @Test public void unknownAreaMayBeNull(){IndividualCreateCommand c=input();c.setAreaId(null);assertNotNull(service.createIndividual(c));}
 @Test public void allOperationsRequireLogin(){RequestContextHolder.resetRequestAttributes();reject(401,()->create());reject(401,()->service.getIndividual(1L));reject(401,()->service.listBySpecies(6L,null));reject(401,()->service.updateIndividual(1L,new IndividualUpdateCommand()));reject(401,()->service.validateForObservation(1L,6L,2L));}
 @Test public void crossOrganizationReadsAndUpdatesHidden(){Long id=create();login(9L);reject(404,()->service.getIndividual(id));reject(404,()->service.updateIndividual(id,new IndividualUpdateCommand()));assertEquals(0,service.listBySpecies(6L,null).getTotal());}
 @Test public void sameOrgMemberCanEditAndPreservesCreator(){Long id=create();Individual before=db.rows.get(id);Date created=before.getCreateTime();login(8L);assertNotNull(service.getIndividual(id));IndividualUpdateCommand c=new IndividualUpdateCommand();c.setIndividualName("同单位成员修订");c.setAreaId(3L);service.updateIndividual(id,c);Individual r=db.rows.get(id);assertEquals("同单位成员修订",r.getIndividualName());assertEquals(Long.valueOf(7),r.getCreateBy());assertEquals(created,r.getCreateTime());assertEquals(Long.valueOf(8),r.getUpdateBy());assertNotNull(r.getUpdateTime());assertTrue(r.getUpdateTime().after(created));assertEquals(Long.valueOf(2),r.getOrgId());}
 @Test public void otherOrganizationMemberCannotEditEvenTheirOwnCreatedRow(){Long id=create();db.rows.get(id).setCreateBy(9L);login(9L);reject(404,()->service.updateIndividual(id,new IndividualUpdateCommand()));assertEquals(0,db.updates);}
 @Test public void revokedMemberCannotEdit(){Long id=create();login(8L);db.membership=false;reject(404,()->service.updateIndividual(id,new IndividualUpdateCommand()));assertEquals(0,db.updates);}
 @Test public void serviceRechecksMembershipOfStoredOrganizationAfterLock(){Long id=create();login(8L);db.revokeAfterLock=true;reject(403,()->service.updateIndividual(id,new IndividualUpdateCommand()));assertEquals(0,db.updates);}
 @Test public void sqlGuardRejectsMembershipChangeBeforeWrite(){Long id=create();login(8L);db.revokeBeforeUpdate=true;IndividualUpdateCommand c=new IndividualUpdateCommand();c.setIndividualName("被拒绝");reject(409,()->service.updateIndividual(id,c));assertEquals("观察个体",db.rows.get(id).getIndividualName());assertEquals(0,db.updates);}
 @Test public void updateDtoCannotSpoofOrganizationActorOrAudit(){Set<String> setters=Arrays.stream(IndividualUpdateCommand.class.getMethods()).map(m->m.getName()).collect(Collectors.toSet());for(String method:new String[]{"setOrgId","setCreateBy","setUpdateBy","setUpdateTime","setCreateTime","setSpeciesId"})assertFalse(setters.contains(method));}

 @Test public void creatorCanUpdateBasicFields(){Long id=create();IndividualUpdateCommand c=new IndividualUpdateCommand();c.setIndividualName("新名称");c.setAreaId(3L);service.updateIndividual(id,c);Individual r=db.rows.get(id);assertEquals("新名称",r.getIndividualName());assertEquals("MONKEY-01",r.getIndividualCode());assertEquals(Long.valueOf(6),r.getSpeciesId());assertEquals(Long.valueOf(2),r.getOrgId());}
 @Test public void unchangedUpdateDoesNotRequireAffectedRowsOne(){Long id=create();IndividualUpdateCommand c=new IndividualUpdateCommand();c.setIndividualName("观察个体");c.setAreaId(3L);service.updateIndividual(id,c);assertEquals(0,db.updates);}
 @Test public void deletedRowsHiddenForEveryAccessPath(){Long id=create();db.rows.get(id).setDeleted(1);reject(404,()->service.getIndividual(id));reject(404,()->service.updateIndividual(id,new IndividualUpdateCommand()));reject(404,()->service.validateForObservation(id,6L,2L));assertEquals(0,service.listBySpecies(6L,null).getTotal());}
 @Test public void revokedMembershipImmediatelyLosesAccess(){Long id=create();db.membership=false;reject(404,()->service.getIndividual(id));assertEquals(0,service.listBySpecies(6L,null).getTotal());}
 @Test public void listFiltersSpeciesAndPaginates(){for(int i=0;i<12;i++){IndividualCreateCommand c=input();c.setIndividualCode("CODE-"+i);service.createIndividual(c);}PageResult<IndividualView> result=service.listBySpecies(6L,new PageQuery(Integer.MAX_VALUE,10));assertEquals(12,result.getTotal());assertEquals(2,result.getPageNum());assertEquals(2,result.getList().size());assertEquals(0,service.listBySpecies(10L,null).getTotal());}
 @Test public void observationSpeciesAndOrganizationMustMatch(){Long id=create();assertEquals(id,service.validateForObservation(id,6L,2L).getId());reject(422,()->service.validateForObservation(id,10L,2L));reject(422,()->service.validateForObservation(id,6L,5L));reject(422,()->service.validateForObservation(id,null,2L));}
 @Test public void nullIdAndMissingRowRejected(){reject(422,()->service.getIndividual(null));reject(404,()->service.getIndividual(999L));}
 @Test public void manualNumberRequiredNoRandomFallback(){IndividualCreateCommand c=input();c.setIndividualCode(" ");reject(422,()->service.createIndividual(c));assertTrue(db.rows.isEmpty());}
 @Test public void lengthAndControlCharactersRejected(){IndividualCreateCommand c=input();c.setIndividualCode(String.join("",Collections.nCopies(51,"A")));reject(422,()->service.createIndividual(c));c.setIndividualCode("AB\nCD");reject(422,()->service.createIndividual(c));}
 @Test public void createDtoCannotSpecifyActorDeletionOrAudit(){Set<String> methods=Arrays.stream(IndividualCreateCommand.class.getMethods()).map(m->m.getName()).collect(Collectors.toSet());assertFalse(methods.contains("setCreateBy"));assertFalse(methods.contains("setDeleted"));assertFalse(methods.contains("setCreateTime"));}
 @Test public void insertFailureAndOuterTransactionRollBack(){
  final boolean[] rolledBack={false};
  AbstractPlatformTransactionManager tx=new AbstractPlatformTransactionManager(){
   Map<Long,Individual> before; boolean active;
   protected Object doGetTransaction(){return new Object();}
   protected boolean isExistingTransaction(Object o){return active;}
   protected void doCleanupAfterCompletion(Object o){active=false;}
   protected void doBegin(Object o,TransactionDefinition d){active=true;before=new LinkedHashMap<>(db.rows);}
   protected void doCommit(DefaultTransactionStatus s){}
   protected void doRollback(DefaultTransactionStatus s){db.rows.clear();db.rows.putAll(before);rolledBack[0]=true;}
  };
  ProxyFactory pf=new ProxyFactory(service);pf.addAdvice(new TransactionInterceptor(tx,new AnnotationTransactionAttributeSource()));IndividualService proxied=(IndividualService)pf.getProxy();
  db.failInsert=true;try{proxied.createIndividual(input());fail();}catch(IllegalStateException expected){}assertTrue(rolledBack[0]);assertTrue(db.rows.isEmpty());
  db.failInsert=false;rolledBack[0]=false;
  try{new TransactionTemplate(tx).execute(s->{proxied.createIndividual(input());throw new IllegalStateException("observation failed");});fail();}catch(IllegalStateException expected){}assertTrue(rolledBack[0]);assertTrue(db.rows.isEmpty());
 }
 static class Fake implements IndividualMapper {
  Map<Long,Individual> rows=new LinkedHashMap<>();boolean organization=true,membership=true,area=true,failInsert,revokeAfterLock,revokeBeforeUpdate;long sequence;int updates;
  public int organizationExists(Long org){return organization&&Long.valueOf(2).equals(org)?1:0;}
  public int member(Long org,Long actor){return membership&&organizationExists(org)==1&&(actor==7||actor==8)?1:0;}
  public int areaExists(Long a,Long org){return area&&a==3&&org==2?1:0;}
  public int insert(Individual r){for(Individual old:rows.values())if(old.getOrgId().equals(r.getOrgId())&&old.getIndividualCode().equalsIgnoreCase(r.getIndividualCode()))throw new DuplicateKeyException("duplicate");r.setId(++sequence);r.setDeleted(0);r.setCreateTime(new Date(1));rows.put(r.getId(),r);if(failInsert)throw new IllegalStateException("db failed");return 1;}
  public Individual findAccessible(Long id,Long actor){Individual r=rows.get(id);return r!=null&&r.getDeleted()==0&&member(r.getOrgId(),actor)>0?r:null;}
  public Individual lockAccessible(Long id,Long actor){Individual row=findAccessible(id,actor);if(revokeAfterLock)membership=false;return row;}
  public long countBySpecies(Long species,Long actor){return rows.values().stream().filter(r->species.equals(r.getSpeciesId())&&findAccessible(r.getId(),actor)!=null).count();}
  public List<Individual> listBySpecies(Long species,Long actor,int offset,int limit){return rows.values().stream().filter(r->species.equals(r.getSpeciesId())&&findAccessible(r.getId(),actor)!=null).skip(offset).limit(limit).collect(Collectors.toList());}
  public int updateBasic(Individual changed,Long actor){if(revokeBeforeUpdate)membership=false;Individual r=findAccessible(changed.getId(),actor);if(r==null)return 0;updates++;r.setAreaId(changed.getAreaId());r.setIndividualName(changed.getIndividualName());r.setFeatureDescription(changed.getFeatureDescription());r.setRemark(changed.getRemark());r.setUpdateBy(actor);r.setUpdateTime(new Date());return 1;}
 }
}
