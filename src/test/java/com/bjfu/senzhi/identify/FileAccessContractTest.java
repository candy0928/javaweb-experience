package com.bjfu.senzhi.identify;
import com.bjfu.senzhi.service.identify.*;
import com.bjfu.senzhi.dto.identify.FileContent;
import com.bjfu.senzhi.exception.BizException;
import org.junit.*;import static org.junit.Assert.*;
import java.util.*;import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.transaction.*;import org.springframework.transaction.support.*;
/** 真实临时磁盘/框架事务，授权和Mapper为替身，不代表成员5生产策略验收。 */
public class FileAccessContractTest {
 RelatedFileReadTest f;boolean allow=true,logFail=false;int logs;
 @Before public void setup()throws Exception{f=new RelatedFileReadTest();f.setup();policy();
  ObservationIndividualCreationTest.set(f.service,"audit",new RelatedFileReadAudit(null){@Override public void record(Long actor,Long file,String ip){logs++;assertEquals(Long.valueOf(8),actor);if(logFail)throw new IllegalStateException("log unavailable");}});
 }
 void policy()throws Exception{ObservationIndividualCreationTest.set(f.service,"businessPolicies",Arrays.asList(new BizAccessPolicy(){public boolean supports(String t){return true;}public boolean canRead(Long actor,String t,Long id){return allow;}}));}
 @After public void clean()throws Exception{f.cleanup();}
 void denied(int code,Long actor,String type)throws Exception{try(FileContent c=f.service.readRelated(actor,type,1L,f.file.getId())){fail();}catch(BizException e){assertEquals(code,e.getCode());}assertEquals(0,logs);}
 @Test public void fourAuthorizedTypesReadCrossOwnerAndAudit()throws Exception{for(String t:Arrays.asList("QUESTION","EXPERT_PROOF","IDENTIFY_TASK","POST","OBSERVATION"))try(FileContent c=f.service.readRelated(8L,t,1L,f.file.getId())){assertTrue(c.getContent().read()>=0);assertNull(c.getMetadata().getServerPath());assertNull(c.getMetadata().getServerName());assertEquals(f.file.getId(),c.getMetadata().getId());}assertEquals(5,logs);}
 @Test public void deniedBusinessIs404()throws Exception{allow=false;denied(404,8L,"QUESTION");}
 @Test public void absentRelationIs404()throws Exception{f.relation=false;denied(404,8L,"QUESTION");}
 @Test public void unboundRelationIs404()throws Exception{f.relation=false;denied(404,8L,"EXPERT_PROOF");}
 @Test public void deletedFileIs404()throws Exception{f.file.setDeleted(1);denied(404,8L,"POST");}
 @Test public void badBizTypeIs422()throws Exception{denied(422,8L,"UNKNOWN");}
 @Test public void missingPolicyIs503()throws Exception{ObservationIndividualCreationTest.set(f.service,"businessPolicies",Collections.emptyList());denied(503,8L,"QUESTION");}
 @Test public void observationMissingPolicyFailsClosed()throws Exception{ObservationIndividualCreationTest.set(f.service,"businessPolicies",Collections.emptyList());denied(503,8L,"OBSERVATION");}
 @Test public void spoofedActorIs404()throws Exception{denied(404,7L,"QUESTION");}
 @Test public void noLoginIs401()throws Exception{RequestContextHolder.resetRequestAttributes();denied(401,8L,"QUESTION");}
 @Test public void failedAuditDoesNotBreakReading()throws Exception{logFail=true;try(FileContent c=f.service.readRelated(8L,"QUESTION",1L,f.file.getId())){assertTrue(c.getContent().read()>=0);}assertEquals(1,logs);}
 @Test public void auditRunsAfterCommitNotAfterRollback()throws Exception{
  PlatformTransactionManager manager=new AbstractPlatformTransactionManager(){protected Object doGetTransaction(){return new Object();}protected void doBegin(Object t,TransactionDefinition d){}protected void doCommit(DefaultTransactionStatus s){}protected void doRollback(DefaultTransactionStatus s){}};
  new TransactionTemplate(manager).execute(status->{try(FileContent c=f.service.readRelated(8L,"POST",1L,f.file.getId())){assertEquals(0,logs);}catch(Exception e){throw new RuntimeException(e);}return null;});assertEquals(1,logs);
  new TransactionTemplate(manager).execute(status->{try(FileContent c=f.service.readRelated(8L,"POST",1L,f.file.getId())){assertEquals(1,logs);}catch(Exception e){throw new RuntimeException(e);}status.setRollbackOnly();return null;});assertEquals(1,logs);
 }
 @Test public void ambiguousPoliciesFailClosed()throws Exception{BizAccessPolicy p=new BizAccessPolicy(){public boolean supports(String t){return true;}public boolean canRead(Long a,String t,Long b){return true;}};ObservationIndividualCreationTest.set(f.service,"businessPolicies",Arrays.asList(p,p));denied(503,8L,"POST");}
}
