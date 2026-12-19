package com.bjfu.senzhi.community;

import com.bjfu.senzhi.controller.community.PostController;
import com.bjfu.senzhi.controller.community.ReportController;
import com.bjfu.senzhi.entity.Post;
import com.bjfu.senzhi.service.identify.IdentifyFileService;
import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.DeleteResult;
import com.bjfu.senzhi.dto.PostLikeResult;
import com.bjfu.senzhi.dto.PublicPostDetail;
import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.service.PostService;
import com.bjfu.senzhi.service.ReportService;
import com.bjfu.senzhi.service.RoleService;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;
import org.springframework.context.support.GenericXmlApplicationContext;
import org.springframework.context.support.PropertySourcesPlaceholderConfigurer;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.junit.Assert.*;

/** 仅显式运行，启动前核对独立实例的端口、库名和 UUID。 */
public class PostInteractionDatabaseIT {
    private static final String SCHEMA = "senzhi_m6_interaction_it";
    private static final String URL = "jdbc:mysql://127.0.0.1:13367/" + SCHEMA
            + "?sslMode=DISABLED&connectionTimeZone=Asia/Shanghai&connectTimeout=5000&socketTimeout=10000";
    private static GenericXmlApplicationContext context;
    private static PostService posts;
    private static JdbcTemplate jdbc;

    @BeforeClass
    public static void openIsolatedContext() {
        String expectedUuid = System.getProperty("m6.mysql.uuid", "");
        assertTrue("需要显式传入临时实例 UUID",
                expectedUuid.matches("[0-9a-fA-F]{8}(-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}"));
        DriverManagerDataSource probe = new DriverManagerDataSource(URL, "root", "");
        JdbcTemplate probeJdbc = new JdbcTemplate(probe);
        assertEquals(expectedUuid, probeJdbc.queryForObject("SELECT @@server_uuid", String.class));
        assertEquals(SCHEMA, probeJdbc.queryForObject("SELECT DATABASE()", String.class));
        assertEquals(Integer.valueOf(13367), probeJdbc.queryForObject("SELECT @@port", Integer.class));
        assertEquals("PUBLISHED", probeJdbc.queryForObject("SELECT COLUMN_DEFAULT FROM information_schema.COLUMNS "
                + "WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='post_comment' AND COLUMN_NAME='status'", String.class));

        context = new GenericXmlApplicationContext();
        context.load("classpath:spring/spring-context.xml");
        String[] definitions = Arrays.stream(context.getBeanDefinitionNames())
                .filter(name -> PropertySourcesPlaceholderConfigurer.class.getName()
                        .equals(context.getBeanDefinition(name).getBeanClassName())).toArray(String[]::new);
        assertEquals("需要且仅允许一个应用占位符配置", 1, definitions.length);
        context.removeBeanDefinition(definitions[0]);
        // 使用已核对的测试数据源，跳过项目及本机 JDBC 属性文件。
        Properties settings = new Properties();
        settings.setProperty("jdbc.url", URL);
        settings.setProperty("jdbc.driver", "com.mysql.cj.jdbc.Driver");
        settings.setProperty("jdbc.username", "root");
        settings.setProperty("jdbc.password", "");
        PropertySourcesPlaceholderConfigurer properties = new PropertySourcesPlaceholderConfigurer();
        properties.setProperties(settings);
        properties.setLocalOverride(true);
        context.addBeanFactoryPostProcessor(properties);
        context.refresh();
        jdbc = new JdbcTemplate(context.getBean(javax.sql.DataSource.class));
        assertEquals(expectedUuid, jdbc.queryForObject("SELECT @@server_uuid", String.class));
        posts = context.getBean(PostService.class);
    }

    @AfterClass
    public static void close() {
        if (context != null) context.close();
    }

    @Test
    public void commentLengthStatusAndCrossPostThrottle() {
        long first = post("PUBLISHED", 0);
        long second = post("PUBLISHED", 0);
        String text = String.join("", Collections.nCopies(1000, "🌿"));
        assertCode(422, () -> posts.comment(3L, first, "　  "));
        assertCode(422, () -> posts.comment(3L, first, text + "叶"));
        posts.comment(3L, first, " " + text + " ");
        Map<String, Object> row = jdbc.queryForMap("SELECT status, content, create_by, deleted FROM post_comment "
                + "WHERE post_id=? AND user_id=3", first);
        assertEquals("PUBLISHED", row.get("status"));
        assertEquals(text, row.get("content"));
        assertEquals(3L, ((Number) row.get("create_by")).longValue());
        assertEquals(0, ((Number) row.get("deleted")).intValue());
        assertCode(429, () -> posts.comment(3L, first, "同帖重复"));
        assertCode(429, () -> posts.comment(3L, second, "跨帖重复"));
        jdbc.update("UPDATE post_comment SET create_time=CURRENT_TIMESTAMP - INTERVAL 11 SECOND "
                + "WHERE post_id=? AND user_id=3", first);
        posts.comment(3L, second, "超过窗口");
        assertEquals(1L, count("SELECT COUNT(*) FROM post_comment WHERE post_id=? AND user_id=3", second));
    }

    @Test
    public void sameUserConcurrentCommentsOnDifferentPostsHaveOneWinner() throws Exception {
        long first = post("PUBLISHED", 0);
        long second = post("PUBLISHED", 0);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Future<Integer> a = pool.submit(() -> commentCode(start, first));
            Future<Integer> b = pool.submit(() -> commentCode(start, second));
            start.countDown();
            int firstCode = a.get(10, TimeUnit.SECONDS);
            int secondCode = b.get(10, TimeUnit.SECONDS);
            assertTrue(firstCode == 0 && secondCode == 429 || firstCode == 429 && secondCode == 0);
            assertEquals(1L, count("SELECT COUNT(*) FROM post_comment WHERE user_id=4 AND post_id IN (?,?)",
                    first, second));
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    public void publicCommentsPageAndCountUseSamePredicate() {
        long postId = post("PUBLISHED", 0);
        for (int i = 0; i < 11; i++) seedComment(postId, "评论" + i, "PUBLISHED", 0, "2026-01-01 01:00:00");
        seedComment(postId, "较新评论", "PUBLISHED", 0, "2026-01-02 01:00:00");
        seedComment(postId, "隐藏评论", "OFFLINE", 0, "2026-01-03 01:00:00");
        seedComment(postId, "已删评论", "PUBLISHED", 1, "2026-01-04 01:00:00");
        PublicPostDetail first = posts.getPublishedDetail(postId, null, new PageQuery(1, 10));
        PublicPostDetail second = posts.getPublishedDetail(postId, null, new PageQuery(2, 10));
        assertEquals(12, first.getComments().getTotal());
        assertEquals(12, first.getPost().getCommentCount());
        assertEquals(10, first.getComments().getList().size());
        assertEquals("较新评论", first.getComments().getList().get(0).getContent());
        assertEquals("评论10", first.getComments().getList().get(1).getContent());
        assertEquals(2, second.getComments().getList().size());
        assertEquals("评论1", second.getComments().getList().get(0).getContent());
        assertEquals("评论0", second.getComments().getList().get(1).getContent());
    }

    @Test
    public void likeTransitionsAreIdempotentAndPreserveCreationAudit() throws Exception {
        long postId = post("PUBLISHED", 0);
        assertLike(false, 0, posts.setLiked(8L, postId, false));
        assertEquals(0L, count("SELECT COUNT(*) FROM post_like WHERE post_id=?", postId));
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Future<PostLikeResult> a = pool.submit(() -> { await(start); return posts.setLiked(8L, postId, true); });
            Future<PostLikeResult> b = pool.submit(() -> { await(start); return posts.setLiked(8L, postId, true); });
            start.countDown();
            assertLike(true, 1, a.get(10, TimeUnit.SECONDS));
            assertLike(true, 1, b.get(10, TimeUnit.SECONDS));
        } finally {
            pool.shutdownNow();
        }
        String auditQuery = "SELECT id,create_by,create_time FROM post_like WHERE post_id=? AND user_id=8";
        Map<String, Object> original = jdbc.queryForMap(auditQuery, postId);
        assertEquals(8L, ((Number) original.get("create_by")).longValue());
        assertEquals(1L, count("SELECT COUNT(*) FROM post_like WHERE post_id=?", postId));
        assertLike(false, 0, posts.setLiked(8L, postId, false));
        assertLike(false, 0, posts.setLiked(8L, postId, false));
        assertEquals(1L, count("SELECT COUNT(*) FROM post_like WHERE post_id=? AND deleted=1", postId));
        assertLike(true, 1, posts.setLiked(8L, postId, true));
        assertEquals(original, jdbc.queryForMap(auditQuery, postId));
        assertTrue(posts.getPublishedDetail(postId, 8L, new PageQuery()).isLiked());
    }

    @Test
    public void offlineTransactionBlocksWaitingInteractions() throws Exception {
        long postId = post("PUBLISHED", 0);
        TransactionTemplate tx = new TransactionTemplate(context.getBean(PlatformTransactionManager.class));
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch started = new CountDownLatch(2);
        HttpServletRequest admin = request(2L, new HashMap<>(), null);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(admin));
        try {
            tx.execute(status -> {
                assertEquals("OFFLINE", posts.review(2L, postId, "OFFLINE", "隔离库并发验证").get("status"));
                return null;
            });
            // 第二个并发场景使用新的帖子，确保写请求确实在提交前排队。
            long waitingPost = post("PUBLISHED", 0);
            java.util.List<Future<Integer>> pending = tx.execute(status -> {
                posts.review(2L, waitingPost, "OFFLINE", "隔离库行锁验证");
                Future<Integer> comment = pool.submit(() -> { started.countDown();
                    return code(() -> posts.comment(6L, waitingPost, "需拒绝")); });
                Future<Integer> like = pool.submit(() -> { started.countDown();
                    return code(() -> posts.setLiked(6L, waitingPost, true)); });
                try {
                    await(started);
                    expectWaiting(comment);
                    expectWaiting(like);
                } catch (Exception e) {
                    throw new AssertionError(e);
                }
                return Arrays.asList(comment, like);
            });
            for (Future<Integer> result : pending) assertEquals(404, result.get(10, TimeUnit.SECONDS).intValue());
            assertEquals(0L, count("SELECT COUNT(*) FROM post_like WHERE post_id=?", waitingPost));
            assertEquals(0L, count("SELECT COUNT(*) FROM post_comment WHERE post_id=?", waitingPost));
            assertCode(404, () -> posts.setLiked(6L, postId, false));
            assertCode(404, () -> posts.comment(6L, post("REVIEW", 0), "待审不可评论"));
            assertCode(404, () -> posts.setLiked(6L, post("PUBLISHED", 1), true));
        } finally {
            RequestContextHolder.resetRequestAttributes();
            pool.shutdownNow();
        }
    }

    @Test
    public void revokeAndCommunityWriteSerializeInBothOrders() throws Exception {
        RoleService roles = context.getBean(RoleService.class);
        TransactionTemplate tx = new TransactionTemplate(context.getBean(PlatformTransactionManager.class));
        ExecutorService pool = Executors.newSingleThreadExecutor();
        long actor = 7L;
        try {
            for (int round = 0; round < 20; round++) {
                long postId = post("PUBLISHED", 0);
                boolean writeFirst = round % 2 == 0;
                CountDownLatch started = new CountDownLatch(1);
                Future<Integer> pending = tx.execute(status -> {
                    if (writeFirst) {
                        assertLike(true, 1, posts.setLiked(actor, postId, true));
                    } else {
                        roles.revoke(actor, "USER", 1L, "社区权限并发验证");
                    }
                    Future<Integer> other = pool.submit(() -> {
                        started.countDown();
                        if (writeFirst) {
                            roles.revoke(actor, "USER", 1L, "社区权限并发验证");
                            return 0;
                        }
                        return code(() -> posts.setLiked(actor, postId, true));
                    });
                    try {
                        await(started);
                        expectWaiting(other);
                    } catch (Exception e) {
                        throw new AssertionError(e);
                    }
                    return other;
                });
                assertEquals(writeFirst ? 0 : 403, pending.get(10, TimeUnit.SECONDS).intValue());
                assertFalse(roles.hasFunc(actor, "POST"));
                assertCode(403, () -> posts.setLiked(actor, postId, true));
                assertEquals(writeFirst ? 1 : 0,
                        count("SELECT COUNT(*) FROM post_like WHERE post_id=? AND user_id=?", postId, actor));
                roles.grant(actor, "USER", 1L);
            }
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    public void authorCorrectsRejectedPostWithoutOverwritingReviewHistory() {
        long id = posts.saveDraft(3L, "SCIENCE", "待补正观察", "初稿");
        posts.submitDraft(3L, id);
        posts.review(2L, id, "REJECT", "请补充观察来源");
        assertEquals("请补充观察来源", posts.getOwnedDraft(3L, id).getReviewOpinion());
        assertCode(404, () -> posts.saveEditable(8L, id, "SCIENCE", "越权", "不可写"));
        assertEquals("REJECTED", posts.saveEditable(3L, id, "SCIENCE", "银杏补正", "已补充观察来源").getStatus());
        assertCode(404, () -> posts.getPublished(id));
        assertEquals(1, posts.pageOwned(3L, "REJECTED", "银杏补正", new PageQuery(20, 10)).getTotal());
        posts.submitDraft(3L, id);
        assertCode(409, () -> posts.saveEditable(3L, id, "SCIENCE", "待审", "不可改"));
        posts.review(2L, id, "PASS", "补正通过");
        assertEquals("银杏补正", posts.getPublished(id).getTitle());
        assertCode(409, () -> posts.saveEditable(3L, id, "SCIENCE", "已发布", "不可改"));
        assertEquals(1L, count("SELECT COUNT(*) FROM content_review WHERE biz_type='POST' AND biz_id=? AND result='REJECT' AND opinion='请补充观察来源'", id));
    }

    @Test
    public void draftBatchAndReportSearchUseTeamContracts() {
        long own = posts.saveDraft(3L, "SCIENCE", "本人的草稿", "草稿");
        long other = posts.saveDraft(8L, "SCIENCE", "他人的草稿", "草稿");
        long review = posts.saveDraft(3L, "SCIENCE", "已提审内容", "正文");
        posts.submitDraft(3L, review);
        long published = post("PUBLISHED", 0);
        DeleteResult result = posts.batchDeleteDrafts(3L, Arrays.asList(own, other, review, published, -1L));
        assertEquals(1, result.getSuccessCount());
        assertEquals(4, result.getFailList().size());
        assertEquals(1L, count("SELECT COUNT(*) FROM post WHERE id=? AND deleted=1", own));
        assertEquals(3L, count("SELECT COUNT(*) FROM post WHERE id IN (?,?,?) AND deleted=0", other, review, published));
        assertCode(403, () -> posts.batchDeleteDrafts(2L, Collections.singletonList(other)));
        ReportService reports = context.getBean(ReportService.class);
        String reason = "筛选验收-" + UUID.randomUUID();
        Long report = reports.submit(8L, "POST", published, reason);
        assertEquals(report, reports.page(2L, "PENDING", "POST", reason, new PageQuery(9, 10)).getList().get(0).getId());
        assertEquals(0, reports.page(2L, "ACCEPTED", "POST", reason, new PageQuery()).getTotal());
    }

    @Test
    public void reportDetailAndQueueUseTheUnifiedModerationWorkbench() {
        ReportService reports = context.getBean(ReportService.class);
        long postId = post("PUBLISHED", 0);
        String reason = "统一审核台-" + UUID.randomUUID();
        Long reportId = reports.submit(8L, "POST", postId, reason);
        HttpServletRequest admin = request(2L, new HashMap<>(), null);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(admin));
        try {
            PostController queue = new PostController(posts, context.getBean(RoleService.class),
                    context.getBean(IdentifyFileService.class), reports);
            for (String tab : Arrays.asList("posts", "reports")) {
                ExtendedModelMap model = new ExtendedModelMap();
                assertEquals("community/moderation_page", queue.reviewPage(tab, "", null, reason, 1, 10, model));
                assertEquals(tab, model.get("tab"));
                assertEquals(tab, ((Map<?, ?>) model.get("listFilters")).get("tab"));
                assertTrue(((Number) model.get("reportPending")).longValue() >= 1);
                assertNotNull(model.get("postPending"));
            }
            ReportController detail = new ReportController(reports, posts);
            assertEquals("redirect:/admin/community/post/list?tab=reports", detail.list(null, null));
            ExtendedModelMap model = new ExtendedModelMap();
            assertEquals("community/report_detail", detail.detail(reportId.toString(), admin, model));
            Post target = (Post) model.get("targetPost");
            assertEquals(Long.valueOf(postId), target.getId());
            assertEquals("隔离库临时数据", target.getContent());
            assertEquals(Collections.emptyList(), model.get("targetPostImages"));
        } finally {
            RequestContextHolder.resetRequestAttributes();
        }
    }

    @Test
    public void controllerUsesRealRolePermissionsAndCsrf() {
        long postId = post("PUBLISHED", 0);
        String id = Long.toString(postId);
        PostController controller = new PostController(posts, context.getBean(RoleService.class),
                context.getBean(IdentifyFileService.class), context.getBean(ReportService.class));
        HttpServletResponse response = proxy(HttpServletResponse.class, (obj, method, args) -> null);
        Map<String, Object> session = new HashMap<>();
        try {
            HttpServletRequest guest = request(null, session, null);
            RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(guest));
            assertCode(401, () -> controller.comment(id, "游客", guest));
            assertCode(401, () -> controller.like(id, "true", guest));
            ExtendedModelMap model = new ExtendedModelMap();
            HttpServletRequest user = request(5L, session, null);
            RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(user));
            controller.publicDetail(id, null, null, 1, 10, 1, 10, "1", user, response, model);
            String token = (String) model.get("csrfToken");
            assertNotNull(token);
            assertCode(403, () -> controller.comment(id, "缺少令牌", user));
            assertCode(403, () -> controller.like(id, "true", user));
            HttpServletRequest admin = request(2L, session, token);
            RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(admin));
            assertCode(403, () -> controller.comment(id, "无权限", admin));
            assertCode(403, () -> controller.like(id, "true", admin));
            HttpServletRequest authorized = request(5L, session, token);
            RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(authorized));
            assertEquals(0, controller.comment(id, "合法评论", authorized).getCode());
            assertLike(true, 1, controller.like(id, "true", authorized).getData());
        } finally {
            RequestContextHolder.resetRequestAttributes();
        }
    }

    private static long post(String status, int deleted) {
        String key = "m6-it-" + UUID.randomUUID();
        jdbc.update("INSERT INTO post (author_id,category,title,content,status,publish_time,deleted,demo_key) "
                + "VALUES (1,'SCIENCE','互动联调','隔离库临时数据',?,CURRENT_TIMESTAMP,?,?)", status, deleted, key);
        return jdbc.queryForObject("SELECT id FROM post WHERE demo_key=?", Long.class, key);
    }

    private static void seedComment(long postId, String content, String status, int deleted, String time) {
        jdbc.update("INSERT INTO post_comment (post_id,user_id,content,status,deleted,create_time) VALUES (?,1,?,?,?,?)",
                postId, content, status, deleted, time);
    }

    private static long count(String sql, Object... args) {
        return jdbc.queryForObject(sql, args, Long.class);
    }

    private static int commentCode(CountDownLatch start, long postId) throws InterruptedException {
        await(start);
        return code(() -> posts.comment(4L, postId, "并发评论"));
    }

    private static void await(CountDownLatch latch) throws InterruptedException {
        assertTrue(latch.await(5, TimeUnit.SECONDS));
    }

    private static void expectWaiting(Future<Integer> result) throws Exception {
        try {
            fail("下架事务结束前互动已返回 " + result.get(250, TimeUnit.MILLISECONDS));
        } catch (TimeoutException expected) {
            // 帖子锁仍由下架事务持有。
        }
    }

    private static int code(Runnable action) {
        try {
            action.run();
            return 0;
        } catch (BizException e) {
            return e.getCode();
        }
    }

    private static void assertCode(int expected, Runnable action) {
        assertEquals(expected, code(action));
    }

    private static void assertLike(boolean liked, long count, PostLikeResult result) {
        assertEquals(liked, result.isLiked());
        assertEquals(count, result.getLikeCount());
    }

    private static HttpServletRequest request(Long userId, Map<String, Object> sessionData, String csrf) {
        SysUser user = new SysUser();
        user.setId(userId);
        HttpSession session = proxy(HttpSession.class, (obj, method, args) -> {
            if ("getAttribute".equals(method.getName())) return sessionData.get(args[0]);
            if ("setAttribute".equals(method.getName())) sessionData.put((String) args[0], args[1]);
            return null;
        });
        return proxy(HttpServletRequest.class, (obj, method, args) -> {
            if ("getAttribute".equals(method.getName()) && "loginUser".equals(args[0])) {
                return userId == null ? null : user;
            }
            if ("getSession".equals(method.getName())) return userId == null ? null : session;
            if ("getHeader".equals(method.getName()) && "X-CSRF-Token".equals(args[0])) return csrf;
            return null;
        });
    }

    private static <T> T proxy(Class<T> type, InvocationHandler handler) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, handler));
    }
}
