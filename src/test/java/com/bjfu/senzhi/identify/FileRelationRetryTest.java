package com.bjfu.senzhi.identify;
import com.bjfu.senzhi.entity.identify.*;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.service.identify.FileRelationTransactions;
import org.junit.*;
import org.springframework.dao.*;
import org.springframework.transaction.UnexpectedRollbackException;
import org.springframework.transaction.support.*;
import org.springframework.web.context.request.RequestContextHolder;
import java.sql.SQLException;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.Assert.*;

/** 每文件并发模型及真实Spring事务边界；不执行数据库DML。 */
public class FileRelationRetryTest {
    FileRelationServiceTest f;
    @Before public void setup(){f=new FileRelationServiceTest();f.setup();f.db.rows.get(2L).setUploaderId(7L);}
    @After public void cleanup(){f.cleanup();assertFalse(TransactionSynchronizationManager.isActualTransactionActive());}
    Long bind(long file){return f.service.bind(file,"OBSERVATION",99L,7L);}
    @Test public void noOpAndFoundRowsDoNotChangeAuditFields(){Long id=bind(1);FileRelation original=f.db.relations.get(id);original.updateBy=88L;Date created=original.createTime,updated=original.updateTime;assertEquals(id,bind(1));f.db.duplicateRows=1;assertEquals(id,bind(1));assertEquals(Long.valueOf(88),original.updateBy);assertSame(created,original.createTime);assertSame(updated,original.updateTime);assertEquals(1,f.db.inserts.get());}
    @Test public void currentReadRunsAfterAtomicUpsert(){bind(1);assertEquals(Arrays.asList("lock:1:tx1","upsert:1:tx1","current-read:1:tx1"),f.db.events);}
    @Test public void deadlockRetriesOnlyAfterPreviousTransactionCleanup(){f.db.deadlocks.set(1);Long id=bind(1);assertNotNull(id);assertEquals(2,f.tx.begins.get());assertEquals(1,f.tx.rollbacks.get());assertEquals(1,f.tx.commits.get());assertTrue(f.tx.lifecycle.indexOf("cleanup:1")<f.tx.lifecycle.indexOf("begin:2"));assertEquals(2,f.db.fileLocks.get());}
    @Test public void deadlockRetryIsBounded(){f.db.deadlocks.set(10);try{bind(1);fail();}catch(DeadlockLoserDataAccessException expected){}assertEquals(FileRelationTransactions.MAX_ATTEMPTS,f.tx.begins.get());assertEquals(3,f.tx.rollbacks.get());assertTrue(f.db.relations.isEmpty());}
    @Test public void onlyDeadlocksAreClassified(){SQLException deadlock=new SQLException("deadlock","40001",1213);assertTrue(FileRelationTransactions.isDeadlock(new CannotAcquireLockException("nested",deadlock)));SQLException chain=new SQLException("wrapper");chain.setNextException(deadlock);assertTrue(FileRelationTransactions.isDeadlock(chain));assertFalse(FileRelationTransactions.isDeadlock(new SQLException("timeout","HY000",1205)));assertFalse(FileRelationTransactions.isDeadlock(new SQLException("duplicate","23000",1062)));assertFalse(FileRelationTransactions.isDeadlock(new SQLException("other serialization","40001",0)));assertFalse(FileRelationTransactions.isDeadlock(new BizException(403,"denied")));}
    @Test public void ordinaryPersistenceFailureIsNotRetried(){f.db.failInsert=true;try{bind(1);fail();}catch(IllegalStateException expected){}assertEquals(1,f.tx.begins.get());assertEquals(1,f.tx.rollbacks.get());assertTrue(f.db.relations.isEmpty());}
    @Test public void outerFailureRollsBackAllAssociatedFiles(){try{new TransactionTemplate(f.tx).execute(status->{bind(1);bind(2);throw new IllegalStateException("outer failure");});fail();}catch(IllegalStateException expected){}assertTrue(f.db.relations.isEmpty());assertEquals(1,f.tx.begins.get());assertEquals(1,f.tx.rollbacks.get());}
    @Test public void existingOuterTransactionNeverRetriesPartialWork(){f.db.deadlocks.set(1);AtomicInteger outerCalls=new AtomicInteger();try{new TransactionTemplate(f.tx).execute(status->{outerCalls.incrementAndGet();bind(1);return null;});fail();}catch(DeadlockLoserDataAccessException expected){}assertEquals(1,outerCalls.get());assertEquals(1,f.tx.begins.get());assertEquals(1,f.db.upserts.get());assertTrue(f.db.relations.isEmpty());}
    @Test public void caughtInnerDeadlockStillMarksOuterRollbackOnly(){f.db.deadlocks.set(1);try{new TransactionTemplate(f.tx).execute(status->{try{bind(1);fail();}catch(DeadlockLoserDataAccessException expected){}assertTrue(status.isRollbackOnly());return null;});fail();}catch(UnexpectedRollbackException expected){}assertEquals(1,f.tx.begins.get());assertTrue(f.db.relations.isEmpty());}
    @Test public void ascendingMultipleFilesAndRevisitingHeldFileAreAllowed(){new TransactionTemplate(f.tx).execute(status->{Long first=bind(1);bind(2);assertEquals(first,bind(1));return null;});assertEquals(2,f.db.relations.size());assertEquals(1,f.tx.begins.get());}
    @Test public void reverseNewFileLockIsRejectedAndOuterWorkRollsBack(){try{new TransactionTemplate(f.tx).execute(status->{bind(2);bind(1);return null;});fail();}catch(BizException e){assertEquals(409,e.getCode());}assertEquals(1,f.db.fileLocks.get());assertTrue(f.db.relations.isEmpty());}
    @Test public void orderStateIsReleasedAfterTransaction(){bind(2);bind(1);assertEquals(2,f.db.relations.size());assertEquals(2,f.tx.begins.get());}
    @Test public void completeOptInCallbackRetriesEntireTransaction(){FileRelationTransactions executor=new FileRelationTransactions(f.tx);f.db.deadlockFileId=2L;f.db.deadlocks.set(1);AtomicInteger calls=new AtomicInteger();List<Long> ids=executor.execute(()->{calls.incrementAndGet();return Arrays.asList(bind(1),bind(2));});assertEquals(2,calls.get());assertEquals(2,f.tx.begins.get());assertEquals(1,f.tx.rollbacks.get());assertEquals(2,f.db.relations.size());assertTrue(f.db.relations.containsKey(ids.get(0)));assertTrue(f.db.relations.containsKey(ids.get(1)));}
    @Test public void commitDeadlockStartsFreshTransaction(){f.tx.commitDeadlocks.set(1);Long id=bind(1);assertEquals(2,f.tx.begins.get());assertEquals(1,f.db.relations.size());assertTrue(f.db.relations.containsKey(id));assertTrue(f.tx.lifecycle.indexOf("cleanup:1")<f.tx.lifecycle.indexOf("begin:2"));}
    @Test public void differentFilesAreNotHiddenBehindAGlobalMockLock()throws Exception {
        f.db.differentFilesEntered=new CountDownLatch(2);f.db.releaseDifferentFiles=new CountDownLatch(1);ExecutorService pool=Executors.newFixedThreadPool(2);
        try{Future<Long> first=pool.submit(()->threadBind(1)),second=pool.submit(()->threadBind(2));assertTrue("both files must enter upsert before release",f.db.differentFilesEntered.await(5,TimeUnit.SECONDS));f.db.releaseDifferentFiles.countDown();assertNotEquals(first.get(10,TimeUnit.SECONDS),second.get(10,TimeUnit.SECONDS));assertEquals(2,f.db.relations.size());}
        finally{f.db.releaseDifferentFiles.countDown();pool.shutdownNow();assertTrue(pool.awaitTermination(5,TimeUnit.SECONDS));}
    }
    Long threadBind(long file){IdentifyFileServiceTest.login(7L);try{return bind(file);}finally{RequestContextHolder.resetRequestAttributes();}}
    @Test public void concurrentBindAndUnbindAreLinearizedBySameFileLock()throws Exception {
        Long id=bind(1);ExecutorService pool=Executors.newFixedThreadPool(2);CountDownLatch start=new CountDownLatch(1);
        try{Future<Long> a=pool.submit(()->{IdentifyFileServiceTest.login(7L);try{start.await();return bind(1);}finally{RequestContextHolder.resetRequestAttributes();}});Future<?> b=pool.submit(()->{IdentifyFileServiceTest.login(7L);try{if(!start.await(5,TimeUnit.SECONDS))throw new AssertionError();f.service.unbind(1L,"OBSERVATION",99L,7L);}catch(InterruptedException e){throw new IllegalStateException(e);}finally{RequestContextHolder.resetRequestAttributes();}});start.countDown();assertEquals(id,a.get(10,TimeUnit.SECONDS));b.get(10,TimeUnit.SECONDS);String last=null;for(String event:f.db.events)if(event.startsWith("upsert:")||event.startsWith("unbind:"))last=event;assertEquals(Integer.valueOf(last.startsWith("upsert:")?0:1),f.db.relations.get(id).deleted);assertEquals(1,f.db.inserts.get());assertEquals(1,f.db.relations.size());}
        finally{start.countDown();pool.shutdownNow();assertTrue(pool.awaitTermination(5,TimeUnit.SECONDS));}
    }
    @Test public void noTransactionCannotAcquireOrderGuard(){try{new FileRelationTransactions(f.tx).beforeFileLock(1L);fail();}catch(IllegalStateException expected){}assertEquals(0,f.db.fileLocks.get());}
}
