package com.bjfu.senzhi.service.identify;

import com.bjfu.senzhi.exception.BizException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.*;
import org.springframework.dao.DeadlockLoserDataAccessException;
import java.sql.SQLException;
import java.util.*;
import java.util.function.Supplier;

/** 成员2内部事务边界：只重试自己完整拥有的事务，不重试调用方事务的一部分。 */
@Component
public class FileRelationTransactions {
    public static final int MAX_ATTEMPTS=3;
    private static final Object LOCK_ORDER_KEY=new Object();
    private final TransactionTemplate required;
    @Autowired public FileRelationTransactions(@Qualifier("transactionManager") PlatformTransactionManager manager) {
        required=new TransactionTemplate(manager);
        required.setName("m2-file-relation");
    }
    public <T> T execute(Supplier<T> work) {
        if(TransactionSynchronizationManager.isActualTransactionActive()) {
            // REQUIRED参与外层事务。失败由事务模板标记回滚并向外传播，绝不局部重试。
            return required.execute(status->work.get());
        }
        for(int attempt=1;;attempt++) {
            try { return required.execute(status->work.get()); }
            catch(RuntimeException failure) {
                if(!isDeadlock(failure)||attempt>=MAX_ATTEMPTS
                        ||TransactionSynchronizationManager.isActualTransactionActive())throw failure;
                // execute返回/抛出前已完成提交或回滚及资源清理，下一次是新事务。
                try { Thread.sleep(20L*attempt); }
                catch(InterruptedException interrupted) { Thread.currentThread().interrupt();throw failure; }
            }
        }
    }
    public static boolean isDeadlock(Throwable failure) {
        Set<Throwable> seen=Collections.newSetFromMap(new IdentityHashMap<Throwable,Boolean>());
        Deque<Throwable> pending=new ArrayDeque<>();if(failure!=null)pending.add(failure);
        while(!pending.isEmpty()) {
            Throwable item=pending.removeFirst();if(!seen.add(item))continue;
            if(item instanceof DeadlockLoserDataAccessException)return true;
            if(item instanceof SQLException) {
                SQLException sql=(SQLException)item;
                if(sql.getErrorCode()==1213&&"40001".equals(sql.getSQLState()))return true;
                if(sql.getNextException()!=null)pending.add(sql.getNextException());
            }
            if(item.getCause()!=null)pending.add(item.getCause());
        }
        return false;
    }
    @SuppressWarnings("unchecked")
    public void beforeFileLock(Long fileId) {
        if(!TransactionSynchronizationManager.isActualTransactionActive()
                ||!TransactionSynchronizationManager.isSynchronizationActive())throw new IllegalStateException("File relation requires an active transaction");
        SortedSet<Long> held=(SortedSet<Long>)TransactionSynchronizationManager.getResource(LOCK_ORDER_KEY);
        if(held==null) {
            final SortedSet<Long> transactionFiles=new TreeSet<>();held=transactionFiles;
            TransactionSynchronizationManager.bindResource(LOCK_ORDER_KEY,held);
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronizationAdapter(){
                @Override public void suspend(){TransactionSynchronizationManager.unbindResource(LOCK_ORDER_KEY);}
                @Override public void resume(){TransactionSynchronizationManager.bindResource(LOCK_ORDER_KEY,transactionFiles);}
                @Override public void afterCompletion(int status){
                    if(TransactionSynchronizationManager.getResource(LOCK_ORDER_KEY)==transactionFiles)
                        TransactionSynchronizationManager.unbindResource(LOCK_ORDER_KEY);
                }
            });
        }
        if(!held.contains(fileId)&&!held.isEmpty()&&fileId<held.last())
            throw new BizException(409,"同一事务请按fileId升序关联文件");
        held.add(fileId);
    }
}
