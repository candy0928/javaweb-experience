package com.bjfu.senzhi.community;

import com.bjfu.senzhi.dto.PostLikeResult;
import com.bjfu.senzhi.entity.Post;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.PostMapper;
import com.bjfu.senzhi.service.PostService;
import com.bjfu.senzhi.service.RoleService;
import com.bjfu.senzhi.service.impl.PostServiceImpl;
import org.junit.Test;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;
import org.springframework.transaction.support.TransactionSynchronizationAdapter;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;

import static org.junit.Assert.*;

/** 用事务结束时释放的行锁替身验证 Service 调用顺序。 */
public class PostInteractionConcurrencyTest {
    private final ReentrantLock rowLock = new ReentrantLock();
    private final CountDownLatch firstWrite = new CountDownLatch(1);
    private final CountDownLatch lockAttempts = new CountDownLatch(2);
    private final CountDownLatch finishFirst = new CountDownLatch(1);
    private final AtomicInteger writes = new AtomicInteger();

    @Test
    public void sameUserAcrossPostsHasOneAcceptedComment() throws Exception {
        PostService service = service((obj, method, args) -> {
            switch (method.getName()) {
                case "lockCommentAuthor":
                    assertEquals(6L, args[0]);
                    lockRow();
                    return args[0];
                case "lockForReview":
                    assertTrue(rowLock.isHeldByCurrentThread());
                    return publishedPost((Long) args[0]);
                case "hasRecentComment":
                    assertTrue(rowLock.isHeldByCurrentThread());
                    return writes.get() != 0;
                case "insertComment":
                    insert();
                    return 1;
                default: throw new AssertionError(method.getName());
            }
        });
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<?> first = pool.submit(() -> service.comment(6L, 7L, "第一条"));
            await(firstWrite);
            Future<Integer> second = pool.submit(() -> {
                try {
                    service.comment(6L, 8L, "第二条");
                    return 0;
                } catch (BizException e) {
                    return e.getCode();
                }
            });
            await(lockAttempts);
            finishFirst.countDown();
            first.get(5, TimeUnit.SECONDS);
            assertEquals(429, second.get(5, TimeUnit.SECONDS).intValue());
            assertEquals(1, writes.get());
        } finally {
            finishFirst.countDown();
            pool.shutdownNow();
        }
    }

    @Test
    public void concurrentLikesReturnSameCountAndInsertOnce() throws Exception {
        PostService service = service((obj, method, args) -> {
            switch (method.getName()) {
                case "lockForReview":
                    assertEquals(7L, args[0]);
                    lockRow();
                    return publishedPost((Long) args[0]);
                case "selectLikeDeleted":
                    assertTrue(rowLock.isHeldByCurrentThread());
                    return writes.get() == 0 ? null : 0;
                case "insertLike":
                    insert();
                    return 1;
                case "countActiveLikes":
                    assertTrue(rowLock.isHeldByCurrentThread());
                    return (long) writes.get();
                default: throw new AssertionError(method.getName());
            }
        });
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<PostLikeResult> first = pool.submit(() -> service.setLiked(6L, 7L, true));
            await(firstWrite);
            Future<PostLikeResult> second = pool.submit(() -> service.setLiked(6L, 7L, true));
            await(lockAttempts);
            finishFirst.countDown();
            assertEquals(1, first.get(5, TimeUnit.SECONDS).getLikeCount());
            PostLikeResult result = second.get(5, TimeUnit.SECONDS);
            assertTrue(result.isLiked());
            assertEquals(1, result.getLikeCount());
            assertEquals(1, writes.get());
        } finally {
            finishFirst.countDown();
            pool.shutdownNow();
        }
    }

    private void insert() throws InterruptedException {
        assertTrue(rowLock.isHeldByCurrentThread());
        firstWrite.countDown();
        await(finishFirst);
        assertEquals(1, writes.incrementAndGet());
    }

    private void lockRow() throws InterruptedException {
        lockAttempts.countDown();
        rowLock.lockInterruptibly();
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronizationAdapter() {
            @Override
            public void afterCompletion(int status) {
                rowLock.unlock();
            }
        });
    }

    private static void await(CountDownLatch latch) throws InterruptedException {
        assertTrue("并发测试等待超时", latch.await(5, TimeUnit.SECONDS));
    }

    private static Post publishedPost(Long id) {
        Post post = new Post();
        post.setId(id);
        post.setStatus("PUBLISHED");
        return post;
    }

    private PostService service(InvocationHandler handler) {
        PostMapper mapper = (PostMapper) Proxy.newProxyInstance(PostMapper.class.getClassLoader(),
                new Class<?>[]{PostMapper.class}, handler);
        RoleService roles = (RoleService) Proxy.newProxyInstance(RoleService.class.getClassLoader(),
                new Class<?>[]{RoleService.class}, (obj, method, args) -> "POST".equals(args[1]));
        AbstractPlatformTransactionManager transactions = new AbstractPlatformTransactionManager() {
            @Override protected Object doGetTransaction() { return new Object(); }
            @Override protected void doBegin(Object tx, TransactionDefinition definition) {
                assertEquals(TransactionDefinition.ISOLATION_READ_COMMITTED, definition.getIsolationLevel());
            }
            @Override protected void doCommit(DefaultTransactionStatus status) { }
            @Override protected void doRollback(DefaultTransactionStatus status) { }
        };
        ProxyFactory factory = new ProxyFactory(new PostServiceImpl(mapper, null, roles, null,
                unused(com.bjfu.senzhi.mapper.PostImageMapper.class),
                unused(com.bjfu.senzhi.service.identify.IdentifyFileService.class),
                unused(com.bjfu.senzhi.mapper.PostRevisionMapper.class)));
        factory.addAdvice(new TransactionInterceptor(transactions, new AnnotationTransactionAttributeSource()));
        return (PostService) factory.getProxy();
    }

    private static <T> T unused(Class<T> type) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type},
                (obj, method, args) -> { throw new AssertionError(method.getName()); }));
    }
}
