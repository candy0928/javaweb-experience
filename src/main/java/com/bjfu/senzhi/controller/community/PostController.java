package com.bjfu.senzhi.controller.community;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.DeleteResult;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.dto.PostDraftRequest;
import com.bjfu.senzhi.dto.PostLikeResult;
import com.bjfu.senzhi.dto.PublicPost;
import com.bjfu.senzhi.dto.PublicPostDetail;
import com.bjfu.senzhi.dto.Result;
import com.bjfu.senzhi.entity.Post;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.service.PostService;
import com.bjfu.senzhi.service.RoleService;
import com.bjfu.senzhi.util.CurrentUser;
import com.bjfu.senzhi.util.StatusDict;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static com.bjfu.senzhi.controller.community.CommunityRequest.*;

@Controller
public class PostController {
    private static final String EDIT_VIEW = "community/post_edit";
    private static final String OWNED_REDIRECT = "redirect:/community/post/mine";
    private static final String REVIEW_PATH = "/admin/community/post/list";
    private static final String PUBLIC_PATH = "/community/posts";
    private final PostService posts;
    private final RoleService roles;
    private final com.bjfu.senzhi.service.identify.IdentifyFileService files;

    // 构造方法：注入帖子、角色权限和文件服务。
    public PostController(PostService posts, RoleService roles,
                          com.bjfu.senzhi.service.identify.IdentifyFileService files) {
        this.posts = posts;
        this.roles = roles;
        this.files = files;
    }

    // 限制草稿表单允许绑定的字段。
    @InitBinder("draft")
    public void bindDraft(WebDataBinder binder) {
        binder.setAllowedFields("id", "category", "title", "content");
    }

    // 打开新建帖子页面，检查发帖权限并准备编辑数据。
    @GetMapping("/community/post/new")
    public String newPost(HttpServletRequest request, Model model) {
        requirePostPermission();
        prepareEditor(request, model, new PostDraftRequest());
        return EDIT_VIEW;
    }

    // 打开帖子编辑页面，加载草稿、已发布内容或待审修订稿。
    @GetMapping("/community/post/{id}/edit")
    public String editPost(@PathVariable("id") String id, HttpServletRequest request, Model model) {
        Long postId = parseId(id);
        Post post;
        try {
            post = posts.getOwnedDraft(actor(), postId);
        } catch (BizException notDraft) {
            // 已发布 / 修订待审：允许编辑，内容优先取待审修订稿
            post = posts.ownedByAuthor(actor(), postId);
            if (!"PUBLISHED".equals(post.getStatus()) && !"REVISION_REVIEW".equals(post.getStatus())) {
                throw notDraft;
            }
        }
        com.bjfu.senzhi.entity.PostRevision revision = posts.pendingRevision(postId);
        PostDraftRequest draft = new PostDraftRequest();
        draft.setId(post.getId().toString());
        draft.setCategory(post.getCategory());
        draft.setTitle(revision != null ? revision.getTitle() : post.getTitle());
        draft.setContent(revision != null ? revision.getContent() : post.getContent());
        editorState(model, post);
        if (revision != null) model.addAttribute("postImages", revision.imageFileIds());
        model.addAttribute("revisionMode", "PUBLISHED".equals(post.getStatus()) || "REVISION_REVIEW".equals(post.getStatus()));
        prepareEditor(request, model, draft);
        return EDIT_VIEW;
    }

    // 查询本人帖子列表，支持状态、关键词和分页筛选。
    @GetMapping("/community/post/list")
    public String list(@RequestParam(value = "status", required = false) String status,
                       @RequestParam(value = "keyword", required = false) String keyword,
                       @RequestParam(value = "pageNum", defaultValue = "1") int pageNum,
                       @RequestParam(value = "pageSize", defaultValue = "10") int pageSize,
                       HttpServletRequest request, Model model) {
        owned(status, keyword, pageNum, pageSize, "/community/post/list", request, model);
        return "community/post_list";
    }

    // 查询本人草稿箱，固定筛选 DRAFT 状态。
    @GetMapping("/community/post/drafts")
    public String drafts(@RequestParam(value = "pageNum", defaultValue = "1") int pageNum,
                         @RequestParam(value = "keyword", required = false) String keyword,
                         @RequestParam(value = "pageSize", defaultValue = "10") int pageSize,
                         HttpServletRequest request, Model model) {
        requirePostPermission();
        owned("DRAFT", keyword, pageNum, pageSize, "/community/post/drafts", request, model);
        return "community/post_drafts";
    }

    // 打开我的帖子页面，查询本人帖子并准备缩略图。
    @GetMapping("/community/post/mine")
    public String mine(@RequestParam(value = "status", required = false) String status,
                       @RequestParam(value = "keyword", required = false) String keyword,
                       @RequestParam(value = "pageNum", defaultValue = "1") int pageNum,
                       @RequestParam(value = "pageSize", defaultValue = "10") int pageSize,
                       HttpServletRequest request, Model model) {
        owned(status, keyword, pageNum, pageSize, "/community/post/mine", request, model);
        Object pageObj = model.asMap().get("page");
        if (pageObj instanceof com.bjfu.senzhi.dto.PageResult) {
            java.util.Map<Long, Long> thumbs = new java.util.LinkedHashMap<Long, Long>();
            for (Object row : ((com.bjfu.senzhi.dto.PageResult<?>) pageObj).getList()) {
                if (row instanceof Post) {
                    java.util.List<Long> ids = posts.imageFileIds(((Post) row).getId());
                    if (!ids.isEmpty()) thumbs.put(((Post) row).getId(), ids.get(0));
                }
            }
            model.addAttribute("postThumbs", thumbs);
        }
        return "community/post_mine";
    }

    // 处理页面表单的草稿删除请求，删除后跳转草稿箱。
    @PostMapping("/community/post/{id}/delete")
    public String deleteForm(@PathVariable("id") String id, HttpServletRequest request,
                             RedirectAttributes redirect) {
        verifyCsrf(request);
        posts.deleteDraft(actor(), parseId(id));
        redirect.addFlashAttribute("notice", "草稿已删除");
        return "redirect:/community/post/drafts";
    }

    // 处理草稿删除 API 请求，返回统一结果。
    @PostMapping("/api/post/{id}/delete")
    @ResponseBody
    public Result<Void> deleteApi(@PathVariable("id") String id, HttpServletRequest request) {
        verifyCsrf(request);
        posts.deleteDraft(actor(), parseId(id));
        return Result.ok();
    }

    /** 帖子图片：已发布帖对所有人可见；未发布仅上传者本人与审核人员可见。 */
    @GetMapping("/community/post/{postId}/image/{fileId}")
    public void postImage(@PathVariable("postId") String postId, @PathVariable("fileId") String fileId,
                          HttpServletRequest request, HttpServletResponse response) throws java.io.IOException {
        Long pid = parseId(postId);
        Long fid = parseId(fileId);
        Long uploader = posts.imageUploader(pid, fid);
        boolean revisionImage = false;
        if (uploader == null) {
            // 可能是待审修订里的新图：只有作者与审核人员能预览
            if (posts.pendingRevisionImageIds(pid).contains(fid)) {
                Long current = com.bjfu.senzhi.util.CurrentUser.id();
                boolean isReviewer = current != null && roles.hasFunc(current, "CONTENT_AUDIT");
                Post owner = null;
                try {
                    owner = current == null ? null : posts.ownedByAuthor(current, pid);
                } catch (RuntimeException notOwner) { }
                if (owner == null && !isReviewer) {
                    throw new BizException(404, "图片不存在");
                }
                revisionImage = true;   // 图片归属者稍后按 file_info 反查
            } else {
                throw new BizException(404, "图片不存在");
            }
        }
        boolean published;
        try {
            posts.getPublished(pid);
            published = true;
        } catch (RuntimeException notPublished) {
            published = false;
        }
        Long viewer = com.bjfu.senzhi.util.CurrentUser.id();   // 游客为 null：已发布帖的图片允许匿名读取
        boolean reviewer = viewer != null && roles.hasFunc(viewer, "CONTENT_AUDIT");
        if (!published && !(viewer != null && (viewer.equals(uploader) || reviewer))) {
            throw new BizException(404, "图片不存在");
        }
        com.bjfu.senzhi.entity.identify.FileInfo info = revisionImage || uploader == null
                ? files.metadataAny(fid)
                : files.metadataOfOwner(uploader, fid);
        if (!"IMAGE".equals(info.getMediaType())) {
            throw new BizException(415, "只支持图片");
        }
        try (java.io.InputStream in = revisionImage || uploader == null
                ? files.openAny(fid)
                : files.openOfOwner(uploader, fid)) {
            response.setContentType(info.getFileType());
            response.setContentLengthLong(info.getFileSize());
            response.setHeader("X-Content-Type-Options", "nosniff");
            response.setHeader("Cache-Control", "private, max-age=60");
            response.setHeader("Content-Disposition", "inline");
            byte[] buffer = new byte[8192];
            int n;
            while ((n = in.read(buffer)) != -1) response.getOutputStream().write(buffer, 0, n);
        }
    }

    // 处理帖子保存表单，保存草稿或提交已发布帖修订审核。
    @PostMapping("/community/post/save")
    public String saveForm(@ModelAttribute("draft") PostDraftRequest draft,
                           @RequestParam(value = "imageFileId", required = false) java.util.List<Long> imageFileIds,
                           @RequestParam(value = "clearImages", defaultValue = "false") boolean clearImages,
                           HttpServletRequest request,
                           Model model, RedirectAttributes redirect) {
        verifyCsrf(request);

        if (imageFileIds == null || imageFileIds.isEmpty()) {
            imageFileIds = clearImages ? java.util.Collections.emptyList() : null;
        }

        Post existing = null;
        boolean revision = false;
        try {
            Long draftId = draft.getId() == null ? null : parseId(draft.getId());
            if (draftId != null) {
                existing = posts.ownedByAuthor(actor(), draftId);
                revision = "PUBLISHED".equals(existing.getStatus()) || "REVISION_REVIEW".equals(existing.getStatus());
            }
            if (imageFileIds != null && imageFileIds.stream().anyMatch(id -> id == null || id <= 0)) {
                throw new BizException(422, "无效的帖子图片");
            }
            Post saved = revision
                    ? posts.saveRevision(actor(), draftId, draft.getCategory(), draft.getTitle(), draft.getContent(), imageFileIds)
                    : save(draft, imageFileIds);
            redirect.addFlashAttribute("notice", revision ? "修改已提交审核，审核期间原版本继续公开" : ("REJECTED".equals(saved.getStatus()) ? "补正已保存" : "草稿已保存"));
        } catch (BizException e) {
            if (e.getCode() != 422) {
                throw e;
            }
            if (existing != null) {
                editorState(model, existing);
                model.addAttribute("revisionMode", revision);
                if (revision && imageFileIds == null) {
                    com.bjfu.senzhi.entity.PostRevision pending = posts.pendingRevision(existing.getId());
                    if (pending != null) model.addAttribute("postImages", pending.imageFileIds());
                }
            }
            if (imageFileIds != null) {
                model.addAttribute("postImages", imageFileIds);
                model.addAttribute("clearImages", imageFileIds.isEmpty());
            }
            prepareEditor(request, model, draft);
            model.addAttribute("error", e.getMessage());
            return EDIT_VIEW;
        }
        return OWNED_REDIRECT;
    }

    // 批量删除本人草稿，校验请求及所选记录数量。
    @PostMapping("/community/post/batchDelete")
    @ResponseBody
    public Result<DeleteResult> batchDelete(@RequestParam(value = "ids[]", required = false) List<String> ids,
                                           HttpServletRequest request) {
        // TODO 待 list-ui.js 支持 data-csrf 传输后，改回标准 CSRF Token 校验
        verifyBatchCsrf(request);
        if (ids == null || ids.isEmpty() || ids.size() > 200) {
            throw new BizException(422, "请选择 1 至 200 条记录");
        }
        List<Long> postIds = ids.stream().map(CommunityRequest::parseId).collect(Collectors.toList());
        return Result.ok(posts.batchDeleteDrafts(actor(), postIds));
    }

    // 处理草稿提审表单，提交后返回我的帖子并保留分页。
    @PostMapping("/community/post/{id}/submit")
    public String submitForm(@PathVariable("id") String id,
                             @RequestParam(value = "pageNum", defaultValue = "1") int pageNum,
                             @RequestParam(value = "pageSize", defaultValue = "10") int pageSize,
                             HttpServletRequest request, RedirectAttributes redirect) {
        verifyCsrf(request);
        posts.submitDraft(actor(), parseId(id));
        redirect.addFlashAttribute("notice", "已提交审核");
        PageQuery page = new PageQuery(pageNum, pageSize);
        redirect.addAttribute("pageNum", page.getPageNum());
        redirect.addAttribute("pageSize", page.getPageSize());
        return OWNED_REDIRECT;
    }

    // 接收 JSON 格式的草稿保存 API 请求。
    @PostMapping(value = "/api/post/save", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public Result<Map<String, Object>> saveJson(@RequestBody(required = false) PostDraftRequest draft,
                                                 HttpServletRequest request) {
        verifyCsrf(request);
        Post saved = save(draft);
        return writeResult(saved.getId(), saved.getStatus());
    }

    // 接收表单格式的草稿保存 API 请求。
    @PostMapping(value = "/api/post/save", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    @ResponseBody
    public Result<Map<String, Object>> saveApiForm(@ModelAttribute("draft") PostDraftRequest draft,
                                                    HttpServletRequest request) {
        verifyCsrf(request);
        Post saved = save(draft);
        return writeResult(saved.getId(), saved.getStatus());
    }

    // 处理草稿提交审核 API 请求。
    @PostMapping("/api/post/{id}/submit")
    @ResponseBody
    public Result<Map<String, Object>> submitApi(@PathVariable("id") String id, HttpServletRequest request) {
        verifyCsrf(request);
        Long postId = parseId(id);
        posts.submitDraft(actor(), postId);
        return writeResult(postId, "REVIEW");
    }

    // 查询公开帖子分页数据的 API（要求登录）。
    @GetMapping("/api/post/list")
    @ResponseBody
    public Result<PageResult<PublicPost>> publicApi(
            @RequestParam(value = "category", required = false) String category,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "pageNum", defaultValue = "1") int pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") int pageSize) {
        actor();
        return Result.ok(posts.pagePublished(category, keyword, new PageQuery(pageNum, pageSize)));
    }

    // 查询单个公开帖子数据的 API（要求登录）。
    @GetMapping("/api/post/{id}")
    @ResponseBody
    public Result<PublicPost> publicDetailApi(@PathVariable("id") String id) {
        actor();
        return Result.ok(posts.getPublished(parseId(id)));
    }

    // 处理发表评论请求，校验 CSRF 后调用评论业务。
    @PostMapping("/api/post/{id}/comment")
    @ResponseBody
    public Result<Void> comment(@PathVariable("id") String id,
                                @RequestParam(value = "content", required = false) String content,
                                HttpServletRequest request) {
        verifyCsrf(request);
        posts.comment(actor(), parseId(id), content);
        return Result.ok();
    }

    // 处理点赞或取消点赞请求，校验 liked 参数。
    @PostMapping("/api/post/{id}/like")
    @ResponseBody
    public Result<PostLikeResult> like(@PathVariable("id") String id,
                                       @RequestParam(value = "liked", required = false) String liked,
                                       HttpServletRequest request) {
        verifyCsrf(request);
        if (!"true".equals(liked) && !"false".equals(liked)) {
            throw new BizException(422, "liked 须为 true 或 false");
        }
        return Result.ok(posts.setLiked(actor(), parseId(id), "true".equals(liked)));
    }

    // 接收公开帖子列表的GET请求
    @GetMapping(PUBLIC_PATH)
    public String publicPage(@RequestParam(value = "category", required = false) String category,
                            @RequestParam(value = "keyword", required = false) String keyword,
                            @RequestParam(value = "pageNum", defaultValue = "1") int pageNum,
                            @RequestParam(value = "pageSize", defaultValue = "10") int pageSize,
                            @RequestParam(value = "fragment", required = false) String fragment,
                            Model model) {
        // 游客可浏览公开帖子（任务书 3(1)）；此处不调用 actor()
        PageResult<PublicPost> page = posts.pagePublished(category, keyword, new PageQuery(pageNum, pageSize));
        // 提供帖子查询结果及分页相关数据
        pageModel(model, page, PUBLIC_PATH);
        // 提供筛选条件及分类、状态选项
        filters(model, null, category, keyword);
        // 记录当前选中的分类
        model.addAttribute("activeCategory", category);
        // 获取当前用户ID并判断登录状态
        Long viewer = CurrentUser.id();
        boolean signedIn = viewer != null && viewer > 0;
        // 设置社区导航及个人帖子查看、发帖权限标识
        communityNavigation(model, "public", signedIn, signedIn && roles.hasFunc(viewer, "POST"));
        // 设置实际分页导航数据
        publicNavigation(model, page.getPageNum(), page.getPageSize());
        // 根据请求参数决定返回完整页面还是列表片段
        return "1".equals(fragment) ? "community/list_fragment" : "community/public_posts";
    }

    // 打开公开帖子详情，准备评论、图片及互动权限数据。
    @GetMapping(PUBLIC_PATH + "/{id}")
    public String publicDetail(@PathVariable("id") String id,
                               @RequestParam(value = "category", required = false) String category,
                               @RequestParam(value = "keyword", required = false) String keyword,
                               @RequestParam(value = "pageNum", defaultValue = "1") int pageNum,
                               @RequestParam(value = "pageSize", defaultValue = "10") int pageSize,
                               @RequestParam(value = "commentPageNum", defaultValue = "1") int commentPageNum,
                               @RequestParam(value = "commentPageSize", defaultValue = "10") int commentPageSize,
                               @RequestParam(value = "fragment", required = false) String fragment,
                               HttpServletRequest request, HttpServletResponse response, Model model) {
        response.setHeader("Cache-Control", "private, no-store");
        Long viewer = CurrentUser.id();   // 允许为空：游客也能看详情
        boolean canInteract = viewer != null && viewer > 0 && roles.hasFunc(viewer, "POST");
        PublicPostDetail detail = posts.getPublishedDetail(parseId(id), canInteract ? viewer : null,
                new PageQuery(commentPageNum, commentPageSize));
        PublicPost post = detail.getPost();
        PageQuery page = new PageQuery(pageNum, pageSize);
        // 返回列表时保留来源分类，丢弃无效的筛选上下文。
        String listCategory = StatusDict.isValid(StatusDict.POST_CATEGORY, category) ? category : null;
        String term = keyword == null ? "" : keyword.trim();
        filters(model, null, listCategory, term.codePointCount(0, term.length()) <= 200 ? term : null);
        publicNavigation(model, page.getPageNum(), page.getPageSize());
        model.addAttribute("post", post);
        model.addAttribute("postImages", posts.imageFileIds(post.getId()));
        model.addAttribute("activeCategory", post.getCategory());
        model.addAttribute("comments", detail.getComments());
        model.addAttribute("liked", detail.isLiked());
        model.addAttribute("canInteract", canInteract);
        boolean canReport = canInteract && !viewer.equals(post.getAuthorId());
        model.addAttribute("canReport", canReport);
        if (canInteract) {
            model.addAttribute("csrfToken", csrf(request));
        }
        return "1".equals(fragment) ? "community/detail_fragment" : "community/public_post";
    }

    // 向 Model 写入返回公开列表时使用的分页参数。
    private void publicNavigation(Model model, int pageNum, int pageSize) {
        model.addAttribute("listPageNum", pageNum);
        model.addAttribute("listPageSize", pageSize);
    }

    // 查询管理员帖子审核队列的分页 API。
    @GetMapping("/api/admin/post/list")
    @ResponseBody
    public Result<PageResult<Post>> reviewApi(@RequestParam(value = "status", defaultValue = "REVIEW") String status,
            @RequestParam(value = "category", required = false) String category,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "pageNum", defaultValue = "1") int pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") int pageSize) {
        return Result.ok(posts.pageReviewQueue(actor(), status, category, keyword, new PageQuery(pageNum, pageSize)));
    }

    // 打开后台帖子审核列表，准备分页结果和筛选条件。
    @GetMapping(REVIEW_PATH)
    public String reviewPage(@RequestParam(value = "status", defaultValue = "REVIEW") String status,
                             @RequestParam(value = "category", required = false) String category,
                             @RequestParam(value = "keyword", required = false) String keyword,
                             @RequestParam(value = "pageNum", defaultValue = "1") int pageNum,
                             @RequestParam(value = "pageSize", defaultValue = "10") int pageSize,
                             Model model) {
        pageModel(model, posts.pageReviewQueue(actor(), status, category, keyword,
                new PageQuery(pageNum, pageSize)), REVIEW_PATH);
        filters(model, status, category, keyword);
        return "community/post_review_list";
    }

    // 打开帖子审核详情，加载原帖、待审修订及图片。
    @GetMapping("/admin/community/post/{id}")
    public String reviewDetail(@PathVariable("id") String id, HttpServletRequest request, Model model) {
        com.bjfu.senzhi.entity.Post reviewPost = posts.getForReview(actor(), parseId(id));
        model.addAttribute("post", reviewPost);
        model.addAttribute("postImages", posts.imageFileIds(reviewPost.getId()));
        com.bjfu.senzhi.entity.PostRevision revision = posts.pendingRevision(reviewPost.getId());
        model.addAttribute("pendingRevision", revision);
        if (revision != null && revision.getImageIds() != null) {
            java.util.List<Long> ids = new java.util.ArrayList<Long>();
            for (String part : revision.getImageIds().split(",")) {
                try { long v = Long.parseLong(part.trim()); if (v > 0) ids.add(v); } catch (NumberFormatException ignored) { }
            }
            model.addAttribute("pendingRevisionImageIds", ids);
        }
        model.addAttribute("csrfToken", csrf(request));
        return "community/post_review_detail";
    }

    // 处理已下线帖子重新送审的 API 请求。
    @PostMapping("/api/admin/post/{id}/resubmit")
    @ResponseBody
    public Result<Map<String, Object>> resubmitOfflineApi(@PathVariable("id") String id,
                                                         HttpServletRequest request) {
        verifyCsrf(request);
        Long postId = parseId(id);
        posts.sendOfflineToReview(actor(), postId);
        return writeResult(postId, "REVIEW");
    }

    // 处理已下线帖子重新送审的页面表单请求。
    @PostMapping("/admin/community/post/{id}/resubmit")
    public String resubmitOfflineForm(@PathVariable("id") String id, HttpServletRequest request,
                                      RedirectAttributes redirect) {
        verifyCsrf(request);
        posts.sendOfflineToReview(actor(), parseId(id));
        redirect.addFlashAttribute("notice", "帖子已送回审核队列");
        return "redirect:" + REVIEW_PATH;
    }

    // 接收 JSON 格式的帖子审核请求并返回审核结果。
    @PostMapping(value = "/api/admin/post/review", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public Result<Map<String, Object>> reviewJson(@RequestBody ReviewRequest review, HttpServletRequest request) {
        verifyCsrf(request);
        return Result.ok(posts.review(actor(), review.getPostId(), review.getResult(), review.getOpinion()));
    }

    // 接收表单格式的帖子审核 API 请求并返回审核结果。
    @PostMapping(value = "/api/admin/post/review", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    @ResponseBody
    public Result<Map<String, Object>> reviewApiForm(@RequestParam("postId") String id,
            @RequestParam("result") String result, @RequestParam("opinion") String opinion,
            HttpServletRequest request) {
        verifyCsrf(request);
        return Result.ok(posts.review(actor(), parseId(id), result, opinion));
    }

    // 处理后台审核页面表单，保存审核结果后返回审核列表。
    @PostMapping("/admin/community/post/review")
    public String reviewForm(@RequestParam("postId") String id, @RequestParam("result") String result,
                             @RequestParam("opinion") String opinion, HttpServletRequest request,
                             RedirectAttributes redirect) {
        verifyCsrf(request);
        posts.review(actor(), parseId(id), result, opinion);
        redirect.addFlashAttribute("notice", "审核结果已保存");
        return "redirect:" + REVIEW_PATH;
    }

    // 捕获业务异常，交由公共错误响应方法处理。
    @ExceptionHandler(BizException.class)
    public Object handleBiz(BizException e, HttpServletRequest request) {
        return error(e, request);
    }

    // 捕获请求格式、参数绑定等异常，统一转换为 422 错误。
    @ExceptionHandler({HttpMessageNotReadableException.class,
            org.springframework.web.bind.MissingServletRequestParameterException.class,
            org.springframework.web.bind.MethodArgumentNotValidException.class,
            org.springframework.validation.BindException.class,
            org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class})
    public Object handleInvalidInput(HttpServletRequest request) {
        return handleBiz(new BizException(422, "请求格式或参数不正确"), request);
    }

    // 复用本人帖子查询逻辑，准备分页、筛选、导航及 CSRF 数据。
    private void owned(String status, String keyword, int pageNum, int pageSize, String path,
                       HttpServletRequest request, Model model) {
        Long owner = actor();
        pageModel(model, posts.pageOwned(owner, status, keyword, new PageQuery(pageNum, pageSize)), path);
        filters(model, "/community/post/drafts".equals(path) ? null : status, null, keyword);
        communityNavigation(model, "/community/post/drafts".equals(path) ? "drafts" : "mine",
                true, roles.hasFunc(owner, "POST"));
        model.addAttribute("csrfToken", csrf(request));
    }

    // 准备列表页面所需数据
    private void pageModel(Model model, PageResult<?> page, String path) {
        model.addAttribute("page", page);
        model.addAttribute("pageSizes", Arrays.asList(10, 20, 50, 100));
        model.addAttribute("listBasePath", path);
    }

    // 准备页面筛选条件及字典选项
    private void filters(Model model, String status, String category, String keyword) {
        // 创建Map集合，保存有效的筛选条件
        Map<String, String> filters = new LinkedHashMap<>();
        if (status != null && !status.isEmpty()) filters.put("status", status);
        if (category != null && !category.isEmpty()) filters.put("category", category);
        if (keyword != null && !keyword.isEmpty()) filters.put("keyword", keyword);

        // 将筛选条件和字典选项添加到Model
        model.addAttribute("listFilters", filters);
        model.addAttribute("statusOptions", StatusDict.options(StatusDict.POST));
        model.addAttribute("categories", StatusDict.options(StatusDict.POST_CATEGORY));
    }

    // 准备新建或编辑页面的数据、分类选项和 CSRF Token。
    private void prepareEditor(HttpServletRequest request, Model model, PostDraftRequest draft) {
        javax.servlet.http.HttpSession session = request.getSession();
        synchronized (session) {
            Object token = session.getAttribute(com.bjfu.senzhi.controller.identify.IdentifyFileController.SESSION_CSRF);
            if (token == null) {
                token = java.util.UUID.randomUUID().toString();
                session.setAttribute(com.bjfu.senzhi.controller.identify.IdentifyFileController.SESSION_CSRF, token);
            }
            model.addAttribute("uploadCsrf", token.toString());
        }
        model.addAttribute("draft", draft);
        communityNavigation(model, draft.getId() == null ? "new" : "edit", true, true);
        if (!model.containsAttribute("editorTitle")) {
            model.addAttribute("editorTitle", draft.getId() == null ? "新建帖子" : "编辑草稿");
        }
        model.addAttribute("categories", StatusDict.options(StatusDict.POST_CATEGORY));
        model.addAttribute("csrfToken", csrf(request));
    }

    // 准备编辑状态、已有图片、补正标记和驳回意见。
    private void editorState(Model model, Post post) {
        if (post != null && post.getId() != null) {
            model.addAttribute("postImages", posts.imageFileIds(post.getId()));
        }
        boolean correcting = "REJECTED".equals(post.getStatus());
        model.addAttribute("correcting", correcting);
        model.addAttribute("editorTitle", correcting ? "退回补正" : "编辑草稿");
        model.addAttribute("rejectionOpinion", post.getReviewOpinion());
    }

    // 向 Model 写入当前社区导航及个人管理、发帖权限标记。
    private void communityNavigation(Model model, String active, boolean canViewOwned, boolean canPost) {
        model.addAttribute("communityNav", active);
        model.addAttribute("canViewOwned", canViewOwned);
        model.addAttribute("canPost", canPost);
    }

    // 保存不额外传入图片列表的草稿，复用重载方法。
    private Post save(PostDraftRequest draft) {
        return save(draft, null);
    }

    // 校验草稿对象、解析帖子 ID，调用 Service 保存可编辑帖子。
    private Post save(PostDraftRequest draft, java.util.List<Long> imageFileIds) {
        if (draft == null) {
            throw new BizException(422, "请填写草稿内容");
        }
        Long id = draft.getId() == null ? null : parseId(draft.getId());
        return posts.saveEditable(actor(), id, draft.getCategory(), draft.getTitle(), draft.getContent(), imageFileIds);
    }


    // 检查当前用户的发帖权限，无权限时抛出 403 异常。
    private void requirePostPermission() {
        if (!roles.hasFunc(actor(), "POST")) {
            throw new BizException(403, "没有发帖权限");
        }
    }

    // 封装帖子 ID 和状态，返回统一成功响应。
    private Result<Map<String, Object>> writeResult(Long id, String status) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", id);
        data.put("status", status);
        return Result.ok(data);
    }

    public static class ReviewRequest {
        private Long postId;
        private String result;
        private String opinion;

        // 获取待审核帖子 ID。
        public Long getPostId() { return postId; }
        // 设置待审核帖子 ID。
        public void setPostId(Long postId) { this.postId = postId; }
        // 获取审核结果。
        public String getResult() { return result; }
        // 设置审核结果。
        public void setResult(String result) { this.result = result; }
        // 获取审核意见。
        public String getOpinion() { return opinion; }
        // 设置审核意见。
        public void setOpinion(String opinion) { this.opinion = opinion; }
    }
}
