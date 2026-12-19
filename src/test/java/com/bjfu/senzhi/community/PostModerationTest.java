package com.bjfu.senzhi.community;

import com.bjfu.senzhi.controller.community.PostController;
import com.bjfu.senzhi.controller.community.BatchDeleteMethodResolver;
import com.bjfu.senzhi.controller.LoginController;
import com.bjfu.senzhi.interceptor.LoginInterceptor;
import com.bjfu.senzhi.service.UserService;
import com.bjfu.senzhi.controller.community.ReportController;
import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PostDraftRequest;
import com.bjfu.senzhi.dto.PostInteractionCounts;
import com.bjfu.senzhi.dto.PostLikeResult;
import com.bjfu.senzhi.dto.PublicPost;
import com.bjfu.senzhi.dto.PublicPostComment;
import com.bjfu.senzhi.dto.PublicPostDetail;
import com.bjfu.senzhi.entity.ContentReview;
import com.bjfu.senzhi.entity.Post;
import com.bjfu.senzhi.entity.ReportRecord;
import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.PostMapper;
import com.bjfu.senzhi.mapper.PostImageMapper;
import com.bjfu.senzhi.mapper.PostRevisionMapper;
import com.bjfu.senzhi.entity.PostRevision;
import com.bjfu.senzhi.entity.identify.FileInfo;
import com.bjfu.senzhi.service.identify.IdentifyFileService;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;
import com.bjfu.senzhi.mapper.ReportMapper;
import com.bjfu.senzhi.service.BizHistoryService;
import com.bjfu.senzhi.service.NotifyService;
import com.bjfu.senzhi.service.PostService;
import com.bjfu.senzhi.service.ReportService;
import com.bjfu.senzhi.service.RoleService;
import com.bjfu.senzhi.service.impl.PostServiceImpl;
import com.bjfu.senzhi.service.impl.ReportServiceImpl;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.session.Configuration;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;
import org.springframework.transaction.support.SmartTransactionObject;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.context.support.StaticApplicationContext;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.InputStream;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.lang.reflect.Field;
import java.net.URLDecoder;
import java.util.concurrent.atomic.AtomicReference;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

import static org.junit.Assert.*;

public class PostModerationTest {
    private final State state = new State("DRAFT");
    private final Map<String, Object> session = new HashMap<>();
    private PostService service;
    private IdentifyFileService files;
    private final List<Long> images = new ArrayList<>();
    private PostRevision pending;
    private ReportService reportService;
    private final List<String> lockOrder = new ArrayList<>();
    private boolean failReportHistory;
    private boolean lostReportUpdate;
    private RoleService roles;
    private boolean failHistory;
    private boolean failNotification;
    private boolean lostUpdate;
    private String notificationKey;
    private int notificationCount;
    private int commits;
    private int rollbacks;
    private final List<List<Long>> countedPostIds = new ArrayList<>();
    private List<PublicPost> publishedPage;
    private final Map<Long, Integer> likeRows = new HashMap<>();
    private int likeInserts;
    private int likeUpdates;
    private long commentClock = 100;
    private final Map<Long, Long> lastCommentTimes = new HashMap<>();
    private String savedComment;
    private List<Object> commentsPageArgs;
    private long visibleCommentCount = 1;
    private boolean secondPublicPost;

    @Before
    public void setUp() {
        PostMapper mapper = proxy(PostMapper.class, (obj, method, args) -> {
            switch (method.getName()) {
                case "countOwned":
                    return owned(args) ? 1L : 0L;
                case "selectOwnedPage":
                    return owned(args) ? Collections.singletonList(post()) : Collections.emptyList();
                case "selectOwnedById":
                case "lockOwnedById":
                    return !state.deleted && Long.valueOf(7).equals(args[0]) && Long.valueOf(3).equals(args[1]) ? post() : null;
                case "insertDraft":
                    ((Post) args[0]).setId(7L);
                    return 1;
                case "deleteDraft":
                    if (lostUpdate) return 0;
                    state.deleted = true;
                    return 1;
                case "updateDraft":
                    return lostUpdate ? 0 : 1;
                case "hasDraftRelations":
                    return false;
                case "submitOwned":
                case "sendOfflineToReview":
                    state.status = "REVIEW";
                    return 1;
                case "updateOwnedStatus":
                    state.status = (String) args[3];
                    return 1;
                case "countPublished":
                    return isPublic() ? (publishedPage == null ? 1L : (long) publishedPage.size()) : 0L;
                case "selectPublishedPage":
                    if (!isPublic()) return Collections.emptyList();
                    return publishedPage == null ? Collections.singletonList(publicPost()) : publishedPage;
                case "selectPublishedById":
                    return isPublic() && Long.valueOf(7).equals(args[0]) ? publicPost() : null;
                case "selectInteractionCounts":
                    @SuppressWarnings("unchecked")
                    List<Long> ids = (List<Long>) args[0];
                    countedPostIds.add(ids);
                    return Collections.singletonList(new PostInteractionCounts(7L, visibleCommentCount, 2));
                case "selectPublicComments":
                    commentsPageArgs = Arrays.asList(args);
                    return Collections.<PublicPostComment>emptyList();
                case "lockCommentAuthor":
                    return args[0];
                case "hasRecentComment":
                    Long last = lastCommentTimes.get(args[0]);
                    return last != null && commentClock - last <= 10;
                case "insertComment":
                    savedComment = (String) args[2];
                    lastCommentTimes.put((Long) args[1], commentClock);
                    return 1;
                case "selectLikeDeleted":
                    return likeRows.get(args[1]);
                case "insertLike":
                    if (likeRows.putIfAbsent((Long) args[1], 0) != null) throw new AssertionError("重复插入");
                    likeInserts++;
                    return 1;
                case "updateLikeDeleted":
                    likeRows.put((Long) args[1], (Integer) args[2]);
                    likeUpdates++;
                    return 1;
                case "countActiveLikes":
                    return likeRows.values().stream().filter(deleted -> deleted == 0).count();
                case "lockForReview":
                    lockOrder.add("post");
                    if (secondPublicPost && Long.valueOf(8).equals(args[0])) return post();
                case "selectForReview":
                    return !state.deleted && Long.valueOf(7).equals(args[0]) ? post() : null;
                case "finishReview":
                    if (lostUpdate) return 0;
                    state.status = (String) args[3];
                    return 1;
                case "insertReview":
                    ContentReview row = (ContentReview) args[0];
                    assertEquals(Long.valueOf(5), row.getOperatorId());
                    row.setId(90L);
                    state.reviews++;
                    return 1;
                case "selectRejectionIds":
                    return Arrays.asList(10L, 90L);
                default:
                    throw new AssertionError(method.getName());
            }
        });
        roles = proxy(RoleService.class, (obj, method, args) ->
                ("POST".equals(args[1]) && Arrays.asList(3L, 4L, 6L).contains(args[0]))
                        || ("CONTENT_AUDIT".equals(args[1]) && Long.valueOf(5).equals(args[0])));
        BizHistoryService history = proxy(BizHistoryService.class, (obj, method, args) -> {
            if (failHistory || (failReportHistory && "REPORT".equals(args[0]))) {
                throw new IllegalStateException("历史写入失败");
            }
            state.history++;
            state.transitions.add(args[0] + ":" + args[2] + ">" + args[3]);
            return null;
        });
        NotifyService notify = proxy(NotifyService.class, (obj, method, args) -> {
            assertTrue("通知必须发生在提交之后", commits > 0);
            assertEquals(3L, args[0]);
            assertEquals(NotifyService.BIZ_REVIEW_RETURN, args[1]);
            assertEquals(7L, args[2]);
            notificationKey = (String) args[3];
            notificationCount++;
            if (failNotification) throw new IllegalStateException("通知失败");
            return true;
        });
        ReportMapper reportMapper = proxy(ReportMapper.class, (obj, method, args) -> {
            switch (method.getName()) {
                case "findPending":
                    return state.reports.values().stream()
                            .filter(row -> args[0].equals(row.getBizId()) && args[1].equals(row.getReporterId())
                                    && "PENDING".equals(row.getStatus()))
                            .map(ReportRecord::getId).findFirst().orElse(null);
                case "insert":
                    ReportRecord inserted = (ReportRecord) args[0];
                    inserted.setId(100L + state.reports.size());
                    inserted.setStatus("PENDING");
                    state.reports.put(inserted.getId(), copyReport(inserted));
                    return 1;
                case "lock":
                    lockOrder.add("report");
                    return copyReport(state.reports.get(args[0]));
                case "get":
                    return copyReport(state.reports.get(args[0]));
                case "finish":
                    if (lostReportUpdate) return 0;
                    ReportRecord stored = state.reports.get(args[0]);
                    stored.setStatus((String) args[2]);
                    stored.setHandlerId((Long) args[1]);
                    stored.setHandleOpinion((String) args[3]);
                    return 1;
                default:
                    throw new AssertionError(method.getName());
            }
        });
        MemoryTransactions manager = new MemoryTransactions();
        PostImageMapper imageMapper = proxy(PostImageMapper.class, (obj, method, args) -> {
            assertEquals(7L, args[0]);
            switch (method.getName()) {
                case "listFileIds": return new ArrayList<>(images);
                case "deleteByPost": images.clear(); return 1;
                case "insert": images.add((Long) args[1]); return 1;
                default: throw new AssertionError(method.getName());
            }
        });
        PostRevisionMapper revisions = proxy(PostRevisionMapper.class, (obj, method, args) -> {
            switch (method.getName()) {
                case "findPending": return pending;
                case "insert":
                case "updatePending": pending = (PostRevision) args[0]; return 1;
                default: throw new AssertionError(method.getName());
            }
        });
        files = proxy(IdentifyFileService.class, (obj, method, args) -> {
            assertEquals("metadataMine", method.getName());
            assertEquals(3L, args[0]);
            FileInfo info = new FileInfo();
            info.setMediaType("IMAGE");
            return info;
        });
        service = transactional(PostService.class,
                new PostServiceImpl(mapper, history, roles, notify, imageMapper, files, revisions), manager);
        reportService = transactional(ReportService.class,
                new ReportServiceImpl(reportMapper, mapper, service, history, roles), manager);
    }

    @After
    public void clearRequest() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    public void draftFormPreservesReplacesAndExplicitlyClearsImages() {
        PostController controller = new PostController(service, roles, files, reportService);
        ExtendedModelMap editor = new ExtendedModelMap();
        images.add(41L);
        controller.editPost("7", request(3L, null), editor);
        assertEquals(Collections.singletonList(41L), editor.get("postImages"));
        PostDraftRequest draft = (PostDraftRequest) editor.get("draft");
        draft.setCategory("SCIENCE");
        draft.setTitle("改标题");
        draft.setContent("正文");
        HttpServletRequest req = request(3L, (String) editor.get("csrfToken"));
        RedirectAttributesModelMap redirect = new RedirectAttributesModelMap();
        assertEquals("redirect:/community/post/mine", controller.saveForm(draft, null, false, req, editor, redirect));
        assertEquals(Collections.singletonList(41L), images);
        controller.saveForm(draft, Collections.emptyList(), false, req, editor, redirect);
        assertEquals(Collections.singletonList(41L), images);
        controller.saveForm(draft, Arrays.asList(41L, 42L), false, req, editor, redirect);
        assertEquals(Arrays.asList(41L, 42L), images);
        controller.saveForm(draft, Collections.singletonList(42L), false, req, editor, redirect);
        controller.saveForm(draft, null, true, req, editor, redirect);
        assertTrue(images.isEmpty());
    }

    @Test
    public void revisionRetainsSelectionAndRedisplaysSubmittedContentAfterValidationError() {
        state.status = "PUBLISHED";
        images.add(41L);
        service.saveRevision(3L, 7L, "SCIENCE", "标题", "修订正文", null);
        assertEquals("41", pending.getImageIds());
        service.saveRevision(3L, 7L, "SCIENCE", "标题", "移除图片", Collections.emptyList());
        service.saveRevision(3L, 7L, "SCIENCE", "仅改标题", "正文", null);
        assertTrue(pending.imageFileIds().isEmpty());
        PostController controller = new PostController(service, roles, files, reportService);
        ExtendedModelMap editor = new ExtendedModelMap();
        controller.editPost("7", request(3L, null), editor);
        assertEquals(Collections.emptyList(), editor.get("postImages"));
        PostDraftRequest draft = (PostDraftRequest) editor.get("draft");
        draft.setTitle("");
        draft.setContent("校验失败时保留这段修改");
        ExtendedModelMap failed = new ExtendedModelMap();
        assertEquals("community/post_edit", controller.saveForm(draft, Arrays.asList(42L, 43L), false,
                request(3L, (String) editor.get("csrfToken")), failed, new RedirectAttributesModelMap()));
        assertSame(draft, failed.get("draft"));
        assertNotNull(failed.get("error"));
        assertEquals(true, failed.get("revisionMode"));
        assertEquals(Arrays.asList(42L, 43L), failed.get("postImages"));
        assertEquals(Collections.singletonList(41L), images);
    }

    @Test
    public void ownedPagingAndDraftEditing() {
        assertEquals(1, service.pageOwned(3L, null, new PageQuery()).getTotal());
        assertEquals(1, service.pageOwned(3L, "DRAFT", new PageQuery()).getList().size());
        assertEquals(0, service.pageOwned(3L, "REVIEW", new PageQuery()).getTotal());
        assertEquals(0, service.pageOwned(5L, "DRAFT", new PageQuery()).getList().size());
        assertError(422, () -> service.pageOwned(3L, "UNKNOWN", new PageQuery()));
        assertEquals(7L, service.saveDraft(3L, 7L, "SCIENCE", "标题", "正文").longValue());
        assertError(403, () -> service.getOwnedDraft(5L, 7L));
        assertError(404, () -> service.getOwnedDraft(3L, 8L));
        lostUpdate = true;
        assertError(409, () -> service.saveDraft(3L, 7L, "SCIENCE", "标题", "正文"));
        lostUpdate = false;
        service.submitDraft(3L, 7L);
        assertEquals("REVIEW", state.status);
        assertEquals(1, state.history);
        assertError(409, () -> service.saveDraft(3L, 7L, "SCIENCE", "标题", "正文"));
    }

    @Test
    public void publicAccessAndMapperConditions() throws Exception {
        for (String hidden : Arrays.asList("DRAFT", "REVIEW", "REJECTED", "OFFLINE")) {
            state.status = hidden;
            assertEquals(0, service.pagePublished(null, null, new PageQuery()).getList().size());
            assertError(404, () -> service.getPublished(7L));
        }
        state.status = "PUBLISHED";
        assertEquals(1, service.pagePublished(null, null, new PageQuery()).getTotal());
        assertEquals(Long.valueOf(7), service.getPublished(7L).getId());

        Configuration config = new Configuration();
        String resource = "mybatis/mapper/PostMapper.xml";
        try (InputStream xml = getClass().getClassLoader().getResourceAsStream(resource)) {
            assertNotNull(xml);
            new XMLMapperBuilder(xml, config, resource, config.getSqlFragments()).parse();
        }
        Map<String, Object> params = new HashMap<>();
        params.put("status", "DRAFT");
        for (String statement : Arrays.asList("countOwned", "selectOwnedPage")) {
            assertTrue(sql(config, statement, params).contains("author_id = ? AND deleted = 0 AND status = ?"));
        }
        for (String statement : Arrays.asList("countPublished", "selectPublishedPage", "selectPublishedById")) {
            assertTrue(sql(config, statement, params).contains("p.status IN ('PUBLISHED','REVISION_REVIEW') AND p.deleted = 0"));
        }
        params.put("postIds", Arrays.asList(7L, 8L));
        String counts = sql(config, "selectInteractionCounts", params);
        assertTrue(counts.contains("FROM post_comment c WHERE c.status = 'PUBLISHED' AND c.deleted = 0"));
        assertTrue(counts.contains("FROM post_like WHERE deleted = 0"));
        assertTrue(counts.contains("UNION ALL"));
        assertEquals(4, config.getMappedStatement(PostMapper.class.getName() + ".selectInteractionCounts")
                .getBoundSql(params).getParameterMappings().size());
        String commentPage = sql(config, "selectPublicComments", params);
        assertTrue(commentPage.contains("c.post_id = ? AND c.status = 'PUBLISHED' AND c.deleted = 0"));
        assertTrue(commentPage.contains("ORDER BY c.create_time DESC, c.id DESC LIMIT ?, ?"));
        assertTrue(sql(config, "lockCommentAuthor", params).endsWith("FOR UPDATE"));
        assertFalse(sql(config, "hasRecentComment", params).contains("post_id"));
        assertTrue(sql(config, "hasRecentComment", params).contains("INTERVAL 10 SECOND"));
        assertTrue(sql(config, "insertComment", params).contains("'PUBLISHED'"));
        assertFalse(sql(config, "updateLikeDeleted", params).contains("create_"));
        assertTrue(sql(config, "finishReview", params).contains("status = ? AND deleted = 0"));
        assertTrue(sql(config, "updateDraft", params).contains("status = ? AND status IN ('DRAFT', 'REJECTED') AND deleted = 0"));
        params.put("keyword", "银杏");
        assertTrue(sql(config, "selectOwnedPage", params).contains("LOCATE(?, title)"));
    }

    @Test
    public void batchRequiresOriginAndAjaxHeaderAndRejectsMalformedId() {
        PostController controller = new PostController(service, roles, files, reportService);
        request(3L, null);
        Map<String, String> headers = new HashMap<>();
        AtomicReference<String> host = new AtomicReference<>("127.0.0.1");
        HttpServletRequest browser = proxy(HttpServletRequest.class, (obj, method, args) -> {
            switch (method.getName()) {
                case "getHeader": return headers.get(args[0]);
                case "getServerName": return host.get();
                case "getLocalAddr": return "127.0.0.1";
                case "getLocalName": return "localhost";
                case "getServerPort":
                case "getLocalPort": return 18080;
                case "isSecure": return false;
                default: return null;
            }
        });
        headers.put("Origin", "http://127.0.0.1:18080");
        ExtendedModelMap ownerPage = new ExtendedModelMap();
        controller.mine(null, null, 1, 10, request(3L, null), ownerPage);
        headers.put("X-CSRF-Token", (String) ownerPage.get("csrfToken"));
        assertError(403, () -> controller.batchDelete(Collections.singletonList("7"), browser));
        headers.put("X-Requested-With", "XMLHttpRequest");
        for (String origin : Arrays.asList("http://127.0.0.1:19000", "https://127.0.0.1:18080",
                "http://localhost:18080", "http://127.0.0.1.evil.test:18080", "null",
                "http://127.0.0.1:18080/path", "http://who@127.0.0.1:18080")) {
            headers.put("Origin", origin);
            assertError(403, () -> controller.batchDelete(Collections.singletonList("7"), browser));
        }
        headers.put("Origin", "http://evil.test:18080");
        host.set("evil.test");
        assertError(403, () -> controller.batchDelete(Collections.singletonList("7"), browser));
        host.set("127.0.0.1");
        headers.put("Referer", "http://127.0.0.1:18080/senzhi/community/post/drafts?keyword=demo");
        assertError(403, () -> controller.batchDelete(Collections.singletonList("7"), browser));
        headers.put("Origin", "http://127.0.0.1:18080");
        assertError(422, () -> controller.batchDelete(Arrays.asList("7", "bad"), browser));
        headers.remove("Origin");
        headers.remove("X-CSRF-Token");
        request(5L, null);
        assertError(403, () -> controller.batchDelete(Collections.singletonList("7"), browser));
        request(null, null);
        assertError(401, () -> controller.batchDelete(Collections.singletonList("7"), browser));
        request(3L, null);
        assertFalse(state.deleted);
        assertEquals(1, controller.batchDelete(Arrays.asList("7", "8"), browser).getData().getSuccessCount());
        assertTrue(state.deleted);
    }

    @Test
    public void batchGetIsRejectedBySpringMapping() throws Exception {
        try (StaticApplicationContext context = new StaticApplicationContext()) {
            context.getBeanFactory().registerSingleton("posts", new PostController(service, roles, files, reportService));
            context.refresh();
            RequestMappingHandlerMapping mapping = new RequestMappingHandlerMapping();
            mapping.setApplicationContext(context);
            mapping.afterPropertiesSet();
            HttpServletRequest get = proxy(HttpServletRequest.class, (obj, method, args) -> {
                switch (method.getName()) {
                    case "getMethod": return "GET";
                    case "getRequestURI": return "/senzhi/community/post/batchDelete";
                    case "getContextPath": return "/senzhi";
                    case "getServletPath": return "";
                    default: return null;
                }
            });
            try {
                mapping.getHandler(get);
                fail("应由 Spring 拒绝 GET");
            } catch (HttpRequestMethodNotSupportedException e) {
                assertArrayEquals(new String[]{"POST"}, e.getSupportedMethods());
                AtomicReference<Integer> status = new AtomicReference<>();
                AtomicReference<String> allow = new AtomicReference<>();
                HttpServletResponse response = proxy(HttpServletResponse.class, (obj, method, args) -> {
                    if ("setStatus".equals(method.getName())) status.set((Integer) args[0]);
                    if ("setHeader".equals(method.getName()) && "Allow".equals(args[0])) allow.set((String) args[1]);
                    return null;
                });
                assertNotNull(new BatchDeleteMethodResolver().resolveException(get, response, null, e));
                assertEquals(Integer.valueOf(405), status.get());
                assertEquals("POST", allow.get());
            }
        }
    }

    @Test
    public void expiredSessionCanReturnToFilteredPostPage() throws Exception {
        String path = "/community/post/mine?status=DRAFT&pageNum=2";
        AtomicReference<String> redirect = new AtomicReference<>();
        HttpServletRequest expired = proxy(HttpServletRequest.class, (obj, method, args) -> {
            switch (method.getName()) {
                case "getRequestURI": return "/senzhi/community/post/mine";
                case "getContextPath": return "/senzhi";
                case "getQueryString": return "status=DRAFT&pageNum=2";
                default: return null;
            }
        });
        HttpServletResponse response = proxy(HttpServletResponse.class, (obj, method, args) -> {
            if ("sendRedirect".equals(method.getName())) redirect.set((String) args[0]);
            return null;
        });
        assertFalse(new LoginInterceptor().preHandle(expired, response, null));
        assertTrue(redirect.get().startsWith("/senzhi/login?redirect="));
        String target = URLDecoder.decode(redirect.get().split("redirect=", 2)[1], "UTF-8");
        assertEquals(path, target);

        LoginController login = new LoginController();
        HttpSession session = proxy(HttpSession.class, (obj, method, args) -> null);
        HttpServletRequest loginRequest = proxy(HttpServletRequest.class, (obj, method, args) -> {
            if ("getParameter".equals(method.getName()) && "redirect".equals(args[0])) return target;
            if ("getSession".equals(method.getName()) && Boolean.TRUE.equals(args[0])) return session;
            return null;
        });
        assertEquals(path, URLDecoder.decode(login.loginPage(loginRequest).split("&redirect=", 2)[1], "UTF-8"));
        Field users = LoginController.class.getDeclaredField("userService");
        users.setAccessible(true);
        SysUser member = new SysUser();
        member.setId(3L);
        users.set(login, proxy(UserService.class, (obj, method, args) -> member));
        Field loginRoles = LoginController.class.getDeclaredField("roleService");
        loginRoles.setAccessible(true);
        loginRoles.set(login, roles);
        assertEquals("redirect:" + path, login.doLogin("fixture", "fixture", target, loginRequest, new ExtendedModelMap()));
    }

    @Test
    public void publicPageBatchesInteractionCountsWithoutChangingJson() {
        state.status = "PUBLISHED";
        PublicPost noInteractions = new PublicPost();
        noInteractions.setId(8L);
        publishedPage = Arrays.asList(publicPost(), noInteractions);
        List<PublicPost> posts = service.pagePublished("SCIENCE", null, new PageQuery()).getList();
        assertEquals(Collections.singletonList(Arrays.asList(7L, 8L)), countedPostIds);
        assertEquals(1, posts.get(0).getCommentCount());
        assertEquals(2, posts.get(0).getLikeCount());
        assertEquals(0, posts.get(1).getCommentCount());
        assertEquals(0, posts.get(1).getLikeCount());
        assertFalse(new ObjectMapper().valueToTree(posts.get(0)).has("commentCount"));
        assertFalse(new ObjectMapper().valueToTree(posts.get(0)).has("likeCount"));

        countedPostIds.clear();
        state.deleted = true;
        assertTrue(service.pagePublished(null, null, new PageQuery()).getList().isEmpty());
        assertTrue(countedPostIds.isEmpty());
    }

    @Test
    public void guestViewsAndFragmentsHideWriteFormAndUnpublishedPosts() {
        PostController controller = new PostController(service, roles, files, reportService);
        HttpServletRequest guest = proxy(HttpServletRequest.class, (obj, method, args) -> {
            if ("getSession".equals(method.getName()) && (args == null || !Boolean.FALSE.equals(args[0]))) {
                fail("游客公开访问不应创建会话");
            }
            return null;
        });
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(guest));
        HttpServletResponse response = proxy(HttpServletResponse.class, (obj, method, args) -> null);
        state.status = "PUBLISHED";
        for (String fragment : Arrays.asList(null, "1")) {
            boolean partial = "1".equals(fragment);
            ExtendedModelMap list = new ExtendedModelMap();
            assertEquals(partial ? "community/list_fragment" : "community/public_posts",
                    controller.publicPage("SCIENCE", "观察", 1, 20, fragment, list));
            assertEquals(20, list.get("listPageSize"));
            assertEquals("SCIENCE", ((Map<?, ?>) list.get("listFilters")).get("category"));
            ExtendedModelMap detail = new ExtendedModelMap();
            assertEquals(partial ? "community/detail_fragment" : "community/public_post",
                    controller.publicDetail("7", "SCIENCE", "观察", 2, 20, 1, 10, fragment, guest, response, detail));
            assertEquals(2, detail.get("listPageNum"));
            assertEquals(Boolean.FALSE, detail.get("canReport"));
            assertFalse(detail.containsKey("csrfToken"));
        }
        assertError(401, () -> controller.publicApi(null, null, 1, 10));
        assertError(401, () -> controller.publicDetailApi("7"));
        assertError(401, () -> controller.comment("7", "评论", guest));
        assertError(401, () -> controller.like("7", "true", guest));
        for (String fragment : Arrays.asList(null, "1")) {
            for (String status : Arrays.asList("DRAFT", "REVIEW", "REJECTED", "OFFLINE", "PUBLISHED")) {
                state.status = status;
                state.deleted = "PUBLISHED".equals(status);
                assertError(404, () -> controller.publicDetail("7", null, null, 1, 10, 1, 10,
                        fragment, guest, response, new ExtendedModelMap()));
            }
        }
    }

    @Test
    public void publicDetailUsesPermissionAndOwnershipForReportForm() {
        state.status = "PUBLISHED";
        PostController controller = new PostController(service, roles, files, reportService);
        HttpServletResponse response = proxy(HttpServletResponse.class, (obj, method, args) -> null);
        for (Long userId : Arrays.asList(3L, 5L, 6L)) {
            ExtendedModelMap model = new ExtendedModelMap();
            controller.publicDetail("7", null, null, 1, 10, 1, 10, "1", request(userId, null), response, model);
            assertEquals(userId.equals(6L), model.get("canReport"));
            assertEquals(!userId.equals(5L), model.containsKey("csrfToken"));
        }
    }

    @Test
    public void commentValidatesContentAndThrottlesAcrossPosts() {
        state.status = "PUBLISHED";
        secondPublicPost = true;
        assertError(422, () -> service.comment(6L, 7L, " \t　"));
        String boundary = String.join("", Collections.nCopies(1000, "🌿"));
        assertError(422, () -> service.comment(6L, 7L, boundary + "叶"));
        service.comment(6L, 7L, " " + boundary + " ");
        assertEquals(boundary, savedComment);
        commentClock += 9;
        assertError(429, () -> service.comment(6L, 8L, "跨帖"));
        service.comment(4L, 8L, "另一个用户");
        commentClock += 2;
        service.comment(6L, 8L, "通过");
        assertEquals("通过", savedComment);
        state.status = "OFFLINE";
        assertError(404, () -> service.comment(6L, 7L, "已下架"));
        assertError(404, () -> service.setLiked(6L, 7L, false));
        state.status = "PUBLISHED";
        state.deleted = true;
        assertError(404, () -> service.comment(6L, 7L, "已删除"));
        assertError(404, () -> service.setLiked(6L, 7L, true));
    }

    @Test
    public void commentPagingUsesEffectiveTotalAndSeparateOffset() {
        state.status = "PUBLISHED";
        visibleCommentCount = 21;
        PublicPostDetail detail = service.getPublishedDetail(7L, null, new PageQuery(9, 10));
        assertEquals(21, detail.getComments().getTotal());
        assertEquals(3, detail.getComments().getPageNum());
        assertEquals(Arrays.asList(7L, 20L, 10), commentsPageArgs);
    }

    @Test
    public void likeChangesAreIdempotentAndReuseOriginalRow() {
        state.status = "PUBLISHED";
        assertLike(false, 0, service.setLiked(6L, 7L, false));
        assertEquals(0, likeRows.size());
        assertLike(true, 1, service.setLiked(6L, 7L, true));
        assertLike(true, 1, service.setLiked(6L, 7L, true));
        assertLike(false, 0, service.setLiked(6L, 7L, false));
        assertLike(false, 0, service.setLiked(6L, 7L, false));
        assertLike(true, 1, service.setLiked(6L, 7L, true));
        assertTrue(service.getPublishedDetail(7L, 6L, new PageQuery()).isLiked());
        assertEquals(1, likeInserts);
        assertEquals(2, likeUpdates);
        assertEquals(1, likeRows.size());
    }

    @Test
    public void interactionRequiresPermissionAndCsrf() {
        state.status = "PUBLISHED";
        PostController controller = new PostController(service, roles, files, reportService);
        HttpServletResponse response = proxy(HttpServletResponse.class, (obj, method, args) -> null);
        HttpServletRequest noToken = request(6L, null);
        assertError(403, () -> controller.comment("7", "缺少令牌", noToken));
        assertError(403, () -> controller.like("7", "true", noToken));
        ExtendedModelMap model = new ExtendedModelMap();
        controller.publicDetail("7", null, null, 1, 10, 1, 10, null, noToken, response, model);
        String token = (String) model.get("csrfToken");
        HttpServletRequest admin = request(5L, token);
        assertError(403, () -> controller.comment("7", "缺少权限", admin));
        assertError(403, () -> controller.like("7", "true", admin));
        HttpServletRequest member = request(6L, token);
        assertError(422, () -> controller.like("7", "yes", member));
        assertEquals(0, controller.comment("7", "校验通过", member).getCode());
        assertLike(true, 1, controller.like("7", "true", member).getData());
    }

    private void assertLike(boolean liked, long count, PostLikeResult result) {
        assertEquals(liked, result.isLiked());
        assertEquals(count, result.getLikeCount());
    }

    @Test
    public void approvalRejectsInvalidAndDuplicateActions() {
        state.status = "REVIEW";
        assertError(403, () -> service.review(3L, 7L, "PASS", "通过"));
        assertError(403, () -> service.getForReview(3L, 7L));
        assertError(422, () -> service.review(5L, 7L, "PASS", "　"));
        assertError(409, () -> service.review(5L, 7L, "OFFLINE", "下架"));
        lostUpdate = true;
        assertError(409, () -> service.review(5L, 7L, "PASS", "通过"));
        assertEquals(0, state.history);
        assertEquals(0, state.reviews);
        lostUpdate = false;
        assertEquals(90L, service.review(5L, 7L, "PASS", "通过").get("reviewId"));
        assertEquals("PUBLISHED", state.status);
        assertError(409, () -> service.review(5L, 7L, "PASS", "重复"));
        assertEquals(1, state.history);
        assertEquals(1, state.reviews);
        assertEquals(0, notificationCount);
    }

    @Test
    public void rollbackAndAfterCommitNotification() {
        state.status = "REVIEW";
        failHistory = true;
        try {
            service.review(5L, 7L, "REJECT", "补充信息");
            fail("应传播历史写入异常");
        } catch (IllegalStateException expected) {
            assertEquals("历史写入失败", expected.getMessage());
        }
        assertEquals("REVIEW", state.status);
        assertEquals(0, state.reviews);
        assertEquals(0, state.history);
        assertEquals(1, rollbacks);
        assertEquals(0, notificationCount);
        failHistory = false;
        failNotification = true;
        service.review(5L, 7L, "REJECT", "补充信息");
        assertEquals("REJECTED", state.status);
        assertEquals(1, state.reviews);
        assertEquals(1, state.history);
        assertEquals(1, notificationCount);
        assertEquals("REVIEW_RETURN#7#R2", notificationKey);
    }

    @Test
    public void writesRequireSessionToken() {
        PostController controller = new PostController(service, roles, files, reportService);
        HttpServletRequest noToken = request(3L, null);
        ExtendedModelMap model = new ExtendedModelMap();
        controller.newPost(noToken, model);
        String token = (String) model.get("csrfToken");
        PostDraftRequest draft = new PostDraftRequest();
        draft.setId("7");
        draft.setCategory("SCIENCE");
        draft.setTitle("标题");
        draft.setContent("正文");
        assertError(403, () -> controller.saveJson(draft, noToken));
        assertError(403, () -> controller.submitApi("7", noToken));
        assertEquals(0, controller.saveJson(draft, request(3L, token)).getCode());
        assertEquals(0, controller.submitApi("7", request(3L, token)).getCode());
        HttpServletRequest adminNoToken = request(5L, null);
        assertError(403, () -> controller.reviewApiForm("7", "PASS", "通过", adminNoToken));
        assertEquals("REVIEW", state.status);
        assertEquals(0, controller.reviewApiForm("7", "PASS", "通过", request(5L, token)).getCode());
    }

    @Test
    public void draftCreationAndSoftDeletionRetainHistory() {
        assertEquals(7L, service.saveDraft(3L, "SCIENCE", "新稿", "正文").longValue());
        assertEquals(Collections.singletonList("POST:null>DRAFT"), state.transitions);
        assertError(403, () -> service.deleteDraft(5L, 7L));
        assertError(404, () -> service.deleteDraft(4L, 7L));
        lostUpdate = true;
        assertError(409, () -> service.deleteDraft(3L, 7L));
        lostUpdate = false;
        service.deleteDraft(3L, 7L);
        assertEquals("DRAFT", state.status);
        assertTrue(state.deleted);
        assertEquals(0, service.pageOwned(3L, "DRAFT", new PageQuery()).getTotal());
        assertError(404, () -> service.deleteDraft(3L, 7L));
        assertError(404, () -> service.submitDraft(3L, 7L));
        assertEquals(1, state.history);
    }

    @Test
    public void submittedReportChecksPermissionOwnershipAndPendingDuplicate() {
        state.status = "PUBLISHED";
        assertError(403, () -> reportService.submit(5L, "POST", 7L, "无发帖权限"));
        try {
            reportService.submit(3L, "POST", 7L, "本人");
            fail("禁止自举报");
        } catch (BizException e) {
            assertEquals(403, e.getCode());
            assertEquals("不能举报自己的帖子", e.getMessage());
        }
        assertError(422, () -> reportService.submit(4L, "COMMENT", 7L, "评论"));
        assertError(422, () -> reportService.submit(4L, "POST", 7L, "　"));
        assertError(404, () -> reportService.submit(4L, "POST", 8L, "不存在"));
        Long first = reportService.submit(4L, "POST", 7L, "内容不实");
        assertError(409, () -> reportService.submit(4L, "POST", 7L, "重复"));
        assertError(403, () -> reportService.get(4L, first));
        assertError(403, () -> reportService.handle(4L, first, "REJECTED", "越权"));
        reportService.handle(5L, first, "REJECTED", "核实不成立");
        assertEquals("PUBLISHED", state.status);
        assertEquals(0, state.reviews);
        Long second = reportService.submit(4L, "POST", 7L, "新的证据");
        assertNotEquals(first, second);
        assertEquals("PENDING", state.reports.get(second).getStatus());
        assertEquals(Arrays.asList("REPORT:null>PENDING", "REPORT:PENDING>REJECTED", "REPORT:null>PENDING"),
                state.transitions);
    }

    @Test
    public void acceptedReportMakesPostPrivateAndRejectsDuplicateActions() {
        state.status = "PUBLISHED";
        Long first = reportService.submit(4L, "POST", 7L, "举报原因");
        Long second = reportService.submit(6L, "POST", 7L, "另一举报");
        lockOrder.clear();
        reportService.handle(5L, first, "ACCEPTED", "成立，下架");
        assertEquals(Arrays.asList("post", "report"), lockOrder.subList(0, 2));
        assertEquals("OFFLINE", state.status);
        assertEquals("ACCEPTED", state.reports.get(first).getStatus());
        assertError(404, () -> service.getPublished(7L));
        assertError(409, () -> reportService.handle(5L, first, "ACCEPTED", "重复"));
        assertError(409, () -> reportService.handle(5L, second, "ACCEPTED", "已下架"));
        assertEquals("PENDING", state.reports.get(second).getStatus());
        assertEquals(1, state.reviews);
        assertEquals(Arrays.asList("REPORT:null>PENDING", "REPORT:null>PENDING",
                "POST:PUBLISHED>OFFLINE", "REPORT:PENDING>ACCEPTED"), state.transitions);
    }

    @Test
    public void acceptedReportRollbackRestoresAllRequiredWrites() {
        state.status = "PUBLISHED";
        Long id = reportService.submit(4L, "POST", 7L, "举报原因");
        failReportHistory = true;
        try {
            reportService.handle(5L, id, "ACCEPTED", "成立，下架");
            fail("应传播举报历史写入失败");
        } catch (IllegalStateException expected) {
            assertEquals("历史写入失败", expected.getMessage());
        }
        assertEquals("PUBLISHED", state.status);
        assertEquals("PENDING", state.reports.get(id).getStatus());
        assertEquals(0, state.reviews);
        assertEquals(Collections.singletonList("REPORT:null>PENDING"), state.transitions);
        failReportHistory = false;
        lostReportUpdate = true;
        assertError(409, () -> reportService.handle(5L, id, "ACCEPTED", "并发失效"));
        assertEquals("PUBLISHED", state.status);
        assertEquals(0, state.reviews);
        assertEquals(1, state.history);
    }

    @Test
    public void ownerAndAdminRequeueWithoutPrematurePass() {
        state.status = "PUBLISHED";
        service.review(5L, 7L, "OFFLINE", "下架核查");
        assertError(409, () -> service.review(5L, 7L, "PASS", "禁止直发"));
        assertError(404, () -> service.submitDraft(4L, 7L));
        service.submitDraft(3L, 7L);
        assertEquals("REVIEW", state.status);
        assertEquals(1, state.reviews);
        assertError(404, () -> service.getPublished(7L));
        service.review(5L, 7L, "PASS", "复核通过");
        assertEquals(7L, service.getPublished(7L).getId().longValue());
        service.review(5L, 7L, "OFFLINE", "再次下架");
        assertError(403, () -> service.sendOfflineToReview(3L, 7L));
        service.sendOfflineToReview(5L, 7L);
        assertError(409, () -> service.sendOfflineToReview(5L, 7L));
        assertEquals(3, state.reviews);
        service.review(5L, 7L, "PASS", "再次批准");
        assertEquals("PUBLISHED", state.status);
        assertEquals(4, state.reviews);
        assertEquals(6, state.history);
    }

    @Test
    public void reportAndNewPostActionsRejectMissingCsrf() {
        PostController posts = new PostController(service, roles, files, reportService);
        ReportController reports = new ReportController(reportService, service);
        HttpServletRequest request = request(4L, null);
        assertError(403, () -> reports.submitApiForm("POST", "7", "举报原因", request));
        assertError(403, () -> posts.deleteApi("7", request));
        HttpServletRequest admin = request(5L, null);
        assertError(403, () -> reports.handleApiForm("100", "ACCEPTED", "处理意见", admin));
        assertError(403, () -> posts.resubmitOfflineApi("7", admin));
        assertEquals(0, state.history);
    }

    @Test
    public void reportMapperUsesTargetTypeAndOriginalState() throws Exception {
        Configuration configuration = new Configuration();
        String resource = "mybatis/mapper/ReportMapper.xml";
        try (InputStream xml = getClass().getClassLoader().getResourceAsStream(resource)) {
            assertNotNull(xml);
            new XMLMapperBuilder(xml, configuration, resource, configuration.getSqlFragments()).parse();
        }
        Map<String, Object> args = new HashMap<>();
        String prefix = ReportMapper.class.getName() + ".";
        String pending = configuration.getMappedStatement(prefix + "findPending").getBoundSql(args)
                .getSql().replaceAll("\\s+", " ").trim();
        assertTrue(pending.contains("r.biz_type = 'POST' AND r.deleted = 0"));
        assertTrue(pending.contains("r.biz_id = ? AND r.reporter_id = ? AND r.status = 'PENDING'"));
        assertTrue(pending.endsWith("FOR UPDATE"));
        String finish = configuration.getMappedStatement(prefix + "finish").getBoundSql(args)
                .getSql().replaceAll("\\s+", " ").trim();
        assertTrue(finish.contains("biz_type = 'POST' AND status = 'PENDING' AND deleted = 0"));
    }

    private String sql(Configuration config, String name, Map<String, Object> params) {
        return config.getMappedStatement(PostMapper.class.getName() + "." + name)
                .getBoundSql(params).getSql().replaceAll("\\s+", " ").trim();
    }

    private boolean owned(Object[] params) {
        return !state.deleted && Long.valueOf(3).equals(params[0]) && (params[1] == null || state.status.equals(params[1]));
    }

    private Post post() {
        Post post = new Post();
        post.setId(7L);
        post.setAuthorId(3L);
        post.setStatus(state.status);
        post.setCategory("SCIENCE");
        post.setTitle("标题");
        post.setContent("正文");
        return post;
    }

    private PublicPost publicPost() {
        PublicPost post = new PublicPost();
        post.setId(7L);
        post.setAuthorId(3L);
        return post;
    }

    private boolean isPublic() {
        return !state.deleted && "PUBLISHED".equals(state.status);
    }

    private HttpServletRequest request(Long userId, String token) {
        SysUser user = new SysUser();
        user.setId(userId);
        HttpSession httpSession = proxy(HttpSession.class, (object, method, args) -> {
            if ("getAttribute".equals(method.getName())) return session.get(args[0]);
            if ("setAttribute".equals(method.getName())) session.put((String) args[0], args[1]);
            return null;
        });
        HttpServletRequest req = proxy(HttpServletRequest.class, (object, method, args) -> {
            switch (method.getName()) {
                case "getSession": return httpSession;
                case "getAttribute": return "loginUser".equals(args[0]) ? user : null;
                case "getHeader": return "X-CSRF-Token".equals(args[0]) ? token : null;
                default: return null;
            }
        });
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(req));
        return req;
    }

    private void assertError(int code, Runnable call) {
        try {
            call.run();
            fail("预期业务异常 " + code);
        } catch (BizException e) {
            assertEquals(code, e.getCode());
        }
    }

    private static <T> T proxy(Class<T> type, InvocationHandler handler) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, handler));
    }

    private <T> T transactional(Class<T> type, T implementation, MemoryTransactions manager) {
        ProxyFactory factory = new ProxyFactory(implementation);
        factory.addAdvice(new TransactionInterceptor(manager, new AnnotationTransactionAttributeSource()));
        return type.cast(factory.getProxy());
    }

    private ReportRecord copyReport(ReportRecord source) {
        if (source == null) return null;
        ReportRecord target = new ReportRecord();
        target.setId(source.getId());
        target.setBizId(source.getBizId());
        target.setReason(source.getReason());
        target.setReporterId(source.getReporterId());
        target.setStatus(source.getStatus());
        target.setHandlerId(source.getHandlerId());
        target.setHandleOpinion(source.getHandleOpinion());
        return target;
    }

    private static final class State {
        private String status;
        private boolean deleted;
        private int reviews;
        private int history;
        private final Map<Long, ReportRecord> reports = new LinkedHashMap<>();
        private final List<String> transitions = new ArrayList<>();

        State(String status) {
            this.status = status;
        }
    }

    private static final class TestTransaction implements SmartTransactionObject {
        private final State before;
        private boolean rollbackOnly;

        TestTransaction(State before) {
            this.before = before;
        }

        @Override public boolean isRollbackOnly() { return rollbackOnly; }
        @Override public void flush() { }
    }

    private final class MemoryTransactions extends AbstractPlatformTransactionManager {
        private TestTransaction active;

        @Override
        protected Object doGetTransaction() {
            if (active != null) return active;
            State previous = new State(state.status);
            previous.deleted = state.deleted;
            previous.reviews = state.reviews;
            previous.history = state.history;
            state.reports.forEach((id, report) -> previous.reports.put(id, copyReport(report)));
            previous.transitions.addAll(state.transitions);
            return new TestTransaction(previous);
        }

        @Override
        protected boolean isExistingTransaction(Object tx) {
            return active == tx;
        }

        @Override
        protected void doBegin(Object tx, TransactionDefinition definition) {
            active = (TestTransaction) tx;
        }

        @Override
        protected void doSetRollbackOnly(DefaultTransactionStatus tx) {
            ((TestTransaction) tx.getTransaction()).rollbackOnly = true;
        }

        @Override
        protected void doCommit(DefaultTransactionStatus tx) {
            commits++;
        }

        @Override
        protected void doRollback(DefaultTransactionStatus tx) {
            State previous = ((TestTransaction) tx.getTransaction()).before;
            state.status = previous.status;
            state.deleted = previous.deleted;
            state.reviews = previous.reviews;
            state.history = previous.history;
            state.reports.clear();
            state.reports.putAll(previous.reports);
            state.transitions.clear();
            state.transitions.addAll(previous.transitions);
            rollbacks++;
        }

        @Override
        protected void doCleanupAfterCompletion(Object tx) {
            active = null;
        }
    }
}
