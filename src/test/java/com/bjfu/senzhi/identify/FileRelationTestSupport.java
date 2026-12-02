package com.bjfu.senzhi.identify;
import com.bjfu.senzhi.entity.identify.*;
import org.springframework.transaction.*;
import org.springframework.transaction.support.*;
import org.springframework.dao.DeadlockLoserDataAccessException;
import java.sql.SQLException;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.concurrent.locks.ReentrantLock;
import java.util.stream.Collectors;
import static org.junit.Assert.*;

/** 每文件独立锁及可加入外层事务的模型；不连接MySQL。 */
final class FileRelationTestSupport {
    static final class Holder {int id;boolean rollbackOnly;Map<Long,Map<Long,FileRelation>> snapshots=new HashMap<>();}
    static final class Tx implements SmartTransactionObject {
        Holder holder;Tx(Holder h){holder=h;}
        public boolean isRollbackOnly(){return holder!=null&&holder.rollbackOnly;}
        public void flush(){}
    }
    static final class Manager extends AbstractPlatformTransactionManager {
        final Mapper db;final ThreadLocal<Holder> current=new ThreadLocal<>();
        final AtomicInteger begins=new AtomicInteger(),commits=new AtomicInteger(),rollbacks=new AtomicInteger(),commitDeadlocks=new AtomicInteger();
        final List<String> lifecycle=Collections.synchronizedList(new ArrayList<>());
        Manager(Mapper db){this.db=db;db.manager=this;}
        protected Object doGetTransaction(){return new Tx(current.get());}
        protected boolean isExistingTransaction(Object tx){return ((Tx)tx).holder!=null;}
        protected void doBegin(Object tx,TransactionDefinition definition){Holder h=new Holder();h.id=begins.incrementAndGet();((Tx)tx).holder=h;current.set(h);lifecycle.add("begin:"+h.id);}
        protected void doCommit(DefaultTransactionStatus status){Holder h=((Tx)status.getTransaction()).holder;if(commitDeadlocks.getAndUpdate(n->Math.max(0,n-1))>0){db.restore(h);throw new TransactionSystemException("modeled commit deadlock",new SQLException("deadlock","40001",1213));}commits.incrementAndGet();lifecycle.add("commit:"+h.id);}
        protected void doRollback(DefaultTransactionStatus status){Holder h=((Tx)status.getTransaction()).holder;db.restore(h);rollbacks.incrementAndGet();lifecycle.add("rollback:"+h.id);}
        protected void doSetRollbackOnly(DefaultTransactionStatus status){((Tx)status.getTransaction()).holder.rollbackOnly=true;}
        protected Object doSuspend(Object tx){Holder h=((Tx)tx).holder;((Tx)tx).holder=null;current.remove();return h;}
        protected void doResume(Object tx,Object suspended){((Tx)tx).holder=(Holder)suspended;current.set((Holder)suspended);}
        protected void doCleanupAfterCompletion(Object tx){Holder h=((Tx)tx).holder;lifecycle.add("cleanup:"+h.id);current.remove();}
    }
    static class Mapper extends IdentifyFileServiceTest.FakeMapper {
        final Map<Long,FileRelation> relations=new ConcurrentHashMap<>();final Map<Long,ReentrantLock> locks=new ConcurrentHashMap<>();
        final AtomicLong sequence=new AtomicLong();final AtomicInteger fileLocks=new AtomicInteger(),inserts=new AtomicInteger(),restores=new AtomicInteger(),deletes=new AtomicInteger(),upserts=new AtomicInteger(),deadlocks=new AtomicInteger();
        final List<String> events=Collections.synchronizedList(new ArrayList<>());
        Manager manager;boolean failInsert,failUpdate,zeroInsert;int duplicateRows=0;Long deadlockFileId;
        CountDownLatch differentFilesEntered,releaseDifferentFiles;
        static FileRelation copy(FileRelation r){FileRelation c=new FileRelation();c.id=r.id;c.fileId=r.fileId;c.bizType=r.bizType;c.bizId=r.bizId;c.deleted=r.deleted;c.createBy=r.createBy;c.updateBy=r.updateBy;c.createTime=r.createTime;c.updateTime=r.updateTime;return c;}
        private void held(Long file){assertTrue(locks.get(file).isHeldByCurrentThread());}
        private FileRelation lookup(Long file,String type,Long biz){return relations.values().stream().filter(r->file.equals(r.fileId)&&type.equals(r.bizType)&&biz.equals(r.bizId)).findFirst().orElse(null);}
        public FileInfo lockOwnedFile(Long fileId,Long owner){
            assertTrue(TransactionSynchronizationManager.isActualTransactionActive());ReentrantLock lock=locks.computeIfAbsent(fileId,k->new ReentrantLock());
            try{if(!lock.tryLock(5,TimeUnit.SECONDS))throw new IllegalStateException("modeled lock timeout");}catch(InterruptedException e){Thread.currentThread().interrupt();throw new IllegalStateException(e);}
            Holder tx=manager.current.get();if(!tx.snapshots.containsKey(fileId)){Map<Long,FileRelation> before=new HashMap<>();relations.forEach((k,v)->{if(fileId.equals(v.fileId))before.put(k,copy(v));});tx.snapshots.put(fileId,before);}
            fileLocks.incrementAndGet();events.add("lock:"+fileId+":tx"+tx.id);
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronizationAdapter(){public void afterCompletion(int status){lock.unlock();}});
            return findOwned(fileId,owner);
        }
        public int upsertRelation(FileRelation input){
            held(input.fileId);upserts.incrementAndGet();events.add("upsert:"+input.fileId+":tx"+manager.current.get().id);
            if(differentFilesEntered!=null){differentFilesEntered.countDown();try{if(!releaseDifferentFiles.await(5,TimeUnit.SECONDS))throw new AssertionError("different files serialized");}catch(InterruptedException e){Thread.currentThread().interrupt();throw new IllegalStateException(e);}}
            if((deadlockFileId==null||deadlockFileId.equals(input.fileId))&&deadlocks.getAndUpdate(n->Math.max(0,n-1))>0)throw new DeadlockLoserDataAccessException("modeled deadlock",new SQLException("deadlock","40001",1213));
            FileRelation existing=lookup(input.fileId,input.bizType,input.bizId);
            if(existing==null){if(zeroInsert)return 0;FileRelation r=copy(input);r.id=sequence.incrementAndGet();r.deleted=0;r.createTime=new Date();relations.put(r.id,r);inserts.incrementAndGet();if(failInsert)throw new IllegalStateException("mock insert failure");return 1;}
            if(existing.deleted==1){existing.updateBy=input.createBy;existing.deleted=0;existing.updateTime=new Date();restores.incrementAndGet();if(failUpdate)throw new IllegalStateException("mock restore failure");return 2;}
            return duplicateRows;
        }
        public FileRelation findRelationForUpdate(Long fileId,String type,Long biz){held(fileId);events.add("current-read:"+fileId+":tx"+manager.current.get().id);return lookup(fileId,type,biz);}
        public int deleteRelationLogically(Long fileId,String type,Long biz,Long owner){held(fileId);events.add("unbind:"+fileId+":tx"+manager.current.get().id);FileRelation r=lookup(fileId,type,biz);if(r==null||findOwned(fileId,owner)==null||r.deleted!=0)return 0;r.deleted=1;r.updateBy=owner;deletes.incrementAndGet();if(failUpdate)throw new IllegalStateException("mock unbind failure");return 1;}
        public List<FileInfo> listOwnedByBiz(String type,Long biz,Long owner){return relations.values().stream().filter(r->type.equals(r.bizType)&&biz.equals(r.bizId)&&r.deleted==0).sorted(Comparator.comparing(r->r.id)).map(r->findOwned(r.fileId,owner)).filter(Objects::nonNull).collect(Collectors.toList());}
        void restore(Holder tx){tx.snapshots.forEach((file,before)->{relations.entrySet().removeIf(e->file.equals(e.getValue().fileId));before.forEach((k,v)->relations.put(k,copy(v)));});}
        void assertUnlocked(){for(ReentrantLock lock:locks.values())assertFalse(lock.isLocked());}
    }
}
