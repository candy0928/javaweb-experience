package com.bjfu.senzhi.identify;

import com.bjfu.senzhi.entity.identify.*;
import com.bjfu.senzhi.dto.identify.FileView;
import com.bjfu.senzhi.service.identify.*;
import com.bjfu.senzhi.service.impl.identify.IdentifyFileServiceImpl;
import com.bjfu.senzhi.exception.BizException;
import org.junit.*;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.transaction.*;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import org.springframework.transaction.support.*;
import org.springframework.web.context.request.RequestContextHolder;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;
import java.util.stream.Collectors;
import static org.junit.Assert.*;

/** Spring事务代理+内存Mapper/锁模型；不作为MySQL实际行锁、唯一约束或并发验收证据。 */
public class FileRelationServiceTest {
    RelationMapper db;IdentifyFileService service;AtomicInteger rollbacks;
    FileRelationTestSupport.Manager tx;
    @Before public void setup(){
        IdentifyFileServiceTest.login(7L);db=new RelationMapper();tx=new FileRelationTestSupport.Manager(db);rollbacks=tx.rollbacks;
        db.rows.put(1L,file(1L,7L));db.rows.put(2L,file(2L,8L));
        IdentifyFileServiceImpl target=new IdentifyFileServiceImpl(db,new LocalImageStorage(IdentifyFileServiceTest.BASE.resolve("relation-no-io"),LocalImageStorage.MAX_IMAGE_BYTES),new FileRelationTransactions(tx));
        ProxyFactory proxy=new ProxyFactory(target);proxy.addAdvice(new TransactionInterceptor(tx,new AnnotationTransactionAttributeSource()));service=(IdentifyFileService)proxy.getProxy();
    }
    @After public void cleanup(){RequestContextHolder.resetRequestAttributes();db.assertUnlocked();}
    static FileInfo file(Long id,Long owner){FileInfo f=new FileInfo();f.setId(id);f.setUploaderId(owner);f.setDeleted(0);f.setMediaType("IMAGE");f.setFileType("image/png");return f;}
    void reject(int code,Runnable call){try{call.run();fail("Expected rejection");}catch(BizException e){assertEquals(code,e.getCode());}}
    @Test public void normalBindPersistsOwnerAndReturnsId(){Long id=service.bind(1L,"OBSERVATION",99L,7L);assertEquals(Long.valueOf(1),id);FileRelation r=db.relations.get(id);assertEquals(Long.valueOf(1),r.fileId);assertEquals("OBSERVATION",r.bizType);assertEquals(Long.valueOf(99),r.bizId);assertEquals(Long.valueOf(7),r.createBy);assertEquals(Integer.valueOf(0),r.deleted);assertEquals(1,service.listByBiz("OBSERVATION",99L).size());}
    @Test public void duplicateBindIsNoOp(){Long id=service.bind(1L,"OBSERVATION",99L,7L);assertEquals(id,service.bind(1L,"OBSERVATION",99L,7L));assertEquals(1,db.inserts.get());assertEquals(0,db.restores.get());assertEquals(1,db.relations.size());}
    @Test public void unbindIsLogicalAndKeepsFile(){Long id=service.bind(1L,"OBSERVATION",99L,7L);service.unbind(1L,"OBSERVATION",99L,7L);assertEquals(Integer.valueOf(1),db.relations.get(id).deleted);assertEquals(Long.valueOf(7),db.relations.get(id).updateBy);assertTrue(service.listByBiz("OBSERVATION",99L).isEmpty());assertEquals(Integer.valueOf(0),db.rows.get(1L).getDeleted());}
    @Test public void repeatedAndMissingUnbindHaveNoExtraWrites(){service.unbind(1L,"OBSERVATION",99L,7L);assertEquals(0,db.deletes.get());service.bind(1L,"OBSERVATION",99L,7L);service.unbind(1L,"OBSERVATION",99L,7L);service.unbind(1L,"OBSERVATION",99L,7L);assertEquals(1,db.deletes.get());}
    @Test public void rebindRestoresOriginalRecord(){Long id=service.bind(1L,"OBSERVATION",99L,7L);service.unbind(1L,"OBSERVATION",99L,7L);assertEquals(id,service.bind(1L,"OBSERVATION",99L,7L));assertEquals(1,db.relations.size());assertEquals(1,db.inserts.get());assertEquals(1,db.restores.get());assertEquals(Integer.valueOf(0),db.relations.get(id).deleted);}
    @Test public void nonexistentFilesRejected(){reject(404,()->service.bind(999L,"OBSERVATION",99L,7L));reject(404,()->service.unbind(999L,"OBSERVATION",99L,7L));assertTrue(db.relations.isEmpty());}
    @Test public void deletedFilesCannotBindUnbindOrAppear(){Long id=service.bind(1L,"OBSERVATION",99L,7L);db.rows.get(1L).setDeleted(1);reject(404,()->service.bind(1L,"OBSERVATION",99L,7L));reject(404,()->service.unbind(1L,"OBSERVATION",99L,7L));assertTrue(service.listByBiz("OBSERVATION",99L).isEmpty());assertEquals(Integer.valueOf(0),db.relations.get(id).deleted);}
    @Test public void cannotBindOrUnbindAnotherOwnersFile(){reject(404,()->service.bind(2L,"OBSERVATION",99L,7L));reject(404,()->service.unbind(2L,"OBSERVATION",99L,7L));}
    @Test public void forgedOperatorRejectedBeforeFileLock(){reject(403,()->service.bind(2L,"OBSERVATION",99L,8L));reject(403,()->service.unbind(2L,"OBSERVATION",99L,8L));assertEquals(0,db.fileLocks.get());}
    @Test public void loginRequiredForEveryMethod(){RequestContextHolder.resetRequestAttributes();reject(401,()->service.bind(1L,"OBSERVATION",99L,7L));reject(401,()->service.unbind(1L,"OBSERVATION",99L,7L));reject(401,()->service.listByBiz("OBSERVATION",99L));}
    @Test public void sharedBusinessStillReturnsOnlyOwnFiles(){service.bind(1L,"OBSERVATION",99L,7L);IdentifyFileServiceTest.login(8L);service.bind(2L,"OBSERVATION",99L,8L);assertEquals(Long.valueOf(2),service.listByBiz("OBSERVATION",99L).get(0).getFileId());IdentifyFileServiceTest.login(7L);List<FileView> list=service.listByBiz("OBSERVATION",99L);assertEquals(1,list.size());assertEquals(Long.valueOf(1),list.get(0).getFileId());}
    @Test public void unbindDoesNotAffectOtherOwnersAssociation(){service.bind(1L,"OBSERVATION",99L,7L);IdentifyFileServiceTest.login(8L);Long other=service.bind(2L,"OBSERVATION",99L,8L);IdentifyFileServiceTest.login(7L);reject(404,()->service.unbind(2L,"OBSERVATION",99L,7L));assertEquals(Integer.valueOf(0),db.relations.get(other).deleted);service.unbind(1L,"OBSERVATION",99L,7L);assertEquals(Integer.valueOf(0),db.relations.get(other).deleted);}
    @Test public void inputValidationAndTrim(){for(String type:new String[]{null," ",String.join("",Collections.nCopies(31,"x"))})reject(422,()->service.bind(1L,type,99L,7L));reject(422,()->service.bind(0L,"OBSERVATION",99L,7L));reject(422,()->service.listByBiz("OBSERVATION",0L));reject(422,()->service.unbind(1L,"OBSERVATION",null,7L));Long id=service.bind(1L," OBSERVATION ",99L,7L);assertEquals("OBSERVATION",db.relations.get(id).bizType);}
    @Test public void businessPermissionsRemainCallersResponsibility(){assertNotNull(service.bind(1L,"CALLER_DEFINED",987654L,7L));assertEquals(1,service.listByBiz("CALLER_DEFINED",987654L).size());}
    @Test public void databaseInsertFailureRollsBack(){db.failInsert=true;try{service.bind(1L,"OBSERVATION",99L,7L);fail();}catch(IllegalStateException expected){}assertEquals(1,rollbacks.get());assertTrue(db.relations.isEmpty());}
    @Test public void databaseUnbindFailureRollsBackLogicalState(){Long id=service.bind(1L,"OBSERVATION",99L,7L);db.failUpdate=true;try{service.unbind(1L,"OBSERVATION",99L,7L);fail();}catch(IllegalStateException expected){}assertEquals(Integer.valueOf(0),db.relations.get(id).deleted);assertEquals(1,rollbacks.get());}
    @Test public void databaseRestoreFailureRollsBackLogicalState(){Long id=service.bind(1L,"OBSERVATION",99L,7L);service.unbind(1L,"OBSERVATION",99L,7L);db.failUpdate=true;try{service.bind(1L,"OBSERVATION",99L,7L);fail();}catch(IllegalStateException expected){}assertEquals(Integer.valueOf(1),db.relations.get(id).deleted);}
    @Test public void zeroAffectedRowsWithoutStoredRecordIsFailure(){db.zeroInsert=true;reject(500,()->service.bind(1L,"OBSERVATION",99L,7L));assertTrue(db.relations.isEmpty());}
    @Test public void concurrentBindsReturnSameIdUnderModeledRowLock()throws Exception {List<Long> ids=parallelBinds();assertEquals(ids.get(0),ids.get(1));assertEquals(1,db.relations.size());assertEquals(1,db.inserts.get());}
    @Test public void concurrentRebindsRestoreOnlyOnceUnderModeledRowLock()throws Exception {Long id=service.bind(1L,"OBSERVATION",99L,7L);service.unbind(1L,"OBSERVATION",99L,7L);List<Long> ids=parallelBinds();assertEquals(id,ids.get(0));assertEquals(id,ids.get(1));assertEquals(1,db.inserts.get());assertEquals(1,db.restores.get());}
    @Test public void concurrentUnbindsWriteOnlyOnceUnderModeledRowLock()throws Exception {
        Long id=service.bind(1L,"OBSERVATION",99L,7L);ExecutorService pool=Executors.newFixedThreadPool(2);CountDownLatch start=new CountDownLatch(1);
        Callable<Void> unbind=()->{IdentifyFileServiceTest.login(7L);try{if(!start.await(5,TimeUnit.SECONDS))throw new AssertionError("start timeout");service.unbind(1L,"OBSERVATION",99L,7L);return null;}finally{RequestContextHolder.resetRequestAttributes();}};
        try{Future<Void> a=pool.submit(unbind),b=pool.submit(unbind);start.countDown();a.get(10,TimeUnit.SECONDS);b.get(10,TimeUnit.SECONDS);assertEquals(1,db.deletes.get());assertEquals(Integer.valueOf(1),db.relations.get(id).deleted);assertEquals(1,db.relations.size());}
        finally{start.countDown();pool.shutdownNow();assertTrue(pool.awaitTermination(5,TimeUnit.SECONDS));}
    }
    private List<Long> parallelBinds()throws Exception {
        ExecutorService pool=Executors.newFixedThreadPool(2);CountDownLatch ready=new CountDownLatch(2),start=new CountDownLatch(1);
        Callable<Long> bind=()->{IdentifyFileServiceTest.login(7L);ready.countDown();try{if(!start.await(5,TimeUnit.SECONDS))throw new AssertionError("start timeout");return service.bind(1L,"OBSERVATION",99L,7L);}finally{RequestContextHolder.resetRequestAttributes();}};
        try{Future<Long> a=pool.submit(bind),b=pool.submit(bind);assertTrue(ready.await(5,TimeUnit.SECONDS));start.countDown();return Arrays.asList(a.get(10,TimeUnit.SECONDS),b.get(10,TimeUnit.SECONDS));}
        finally{start.countDown();pool.shutdownNow();assertTrue(pool.awaitTermination(5,TimeUnit.SECONDS));}
    }
    static class RelationMapper extends FileRelationTestSupport.Mapper { }
}
