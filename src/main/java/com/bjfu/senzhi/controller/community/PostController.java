package com.bjfu.senzhi.controller.community;

import com.bjfu.senzhi.dto.PageQuery;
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
import java.util.Map;

import static com.bjfu.senzhi.controller.community.CommunityRequest.*;

@Controller
public class PostController {
    private static final String EDIT_VIEW = "community/post_edit";
    private static final String OWNED_REDIRECT = "redirect:/community/post/mine";
    private static final String REVIEW_PATH = "/admin/community/post/list";
    private static final String PUBLIC_PATH = "/community/posts";
    private final PostService posts;
    private final RoleService roles;

    public PostController(PostService posts, RoleService roles) {
        this.posts = posts;
        this.roles = roles;
    }

    @InitBinder("draft")
    public void bindDraft(WebDataBinder binder) {
        binder.setAllowedFields("id", "category", "title", "content");
    }

    @GetMapping("/community/post/new")
    public String newPost(HttpServletRequest request, Model model) {
        requirePostPermission();
        prepareEditor(request, model, new PostDraftRequest());
        return EDIT_VIEW;
    }

    @GetMapping("/community/post/{id}/edit")
    public String editPost(@PathVariable("id") String id, HttpServletRequest request, Model model) {
        Post post = posts.getOwnedDraft(actor(), parseId(id));
        PostDraftRequest draft = new PostDraftRequest();
        draft.setId(post.getId().toString());
        draft.setCategory(post.getCategory());
        draft.setTitle(post.getTitle());
        draft.setContent(post.getContent());
        prepareEditor(request, model, draft);
        return EDIT_VIEW;
    }

    @GetMapping("/community/post/list")
    public String list(@RequestParam(value = "status", required = false) String status,
                       @RequestParam(value = "pageNum", defaultValue = "1") int pageNum,
                       @RequestParam(value = "pageSize", defaultValue = "10") int pageSize,
                       HttpServletRequest request, Model model) {
        owned(status, pageNum, pageSize, "/community/post/list", request, model);
        return "community/post_list";
    }

    @GetMapping("/community/post/drafts")
    public String drafts(@RequestParam(value = "pageNum", defaultValue = "1") int pageNum,
                         @RequestParam(value = "pageSize", defaultValue = "10") int pageSize,
                         HttpServletRequest request, Model model) {
        requirePostPermission();
        owned("DRAFT", pageNum, pageSize, "/community/post/drafts", request, model);
        return "community/post_drafts";
    }

    @GetMapping("/community/post/mine")
    public String mine(@RequestParam(value = "status", required = false) String status,
                       @RequestParam(value = "pageNum", defaultValue = "1") int pageNum,
                       @RequestParam(value = "pageSize", defaultValue = "10") int pageSize,
                       HttpServletRequest request, Model model) {
        owned(status, pageNum, pageSize, "/community/post/mine", request, model);
        return "community/post_mine";
    }

    @PostMapping("/community/post/{id}/delete")
    public String deleteForm(@PathVariable("id") String id, HttpServletRequest request,
                             RedirectAttributes redirect) {
        verifyCsrf(request);
        posts.deleteDraft(actor(), parseId(id));
        redirect.addFlashAttribute("notice", "草稿已删除");
        return "redirect:/community/post/drafts";
    }

    @PostMapping("/api/post/{id}/delete")
    @ResponseBody
    public Result<Void> deleteApi(@PathVariable("id") String id, HttpServletRequest request) {
        verifyCsrf(request);
        posts.deleteDraft(actor(), parseId(id));
        return Result.ok();
    }

    @PostMapping("/community/post/save")
    public String saveForm(@ModelAttribute("draft") PostDraftRequest draft, HttpServletRequest request,
                           Model model, RedirectAttributes redirect) {
        verifyCsrf(request);
        try {
            save(draft);
        } catch (BizException e) {
            if (e.getCode() != 422) {
                throw e;
            }
            prepareEditor(request, model, draft);
            model.addAttribute("error", e.getMessage());
            return EDIT_VIEW;
        }
        redirect.addFlashAttribute("notice", "草稿已保存");
        return OWNED_REDIRECT;
    }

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

    @PostMapping(value = "/api/post/save", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public Result<Map<String, Object>> saveJson(@RequestBody(required = false) PostDraftRequest draft,
                                                 HttpServletRequest request) {
        verifyCsrf(request);
        return writeResult(save(draft), "DRAFT");
    }

    @PostMapping(value = "/api/post/save", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    @ResponseBody
    public Result<Map<String, Object>> saveApiForm(@ModelAttribute("draft") PostDraftRequest draft,
                                                    HttpServletRequest request) {
        verifyCsrf(request);
        return writeResult(save(draft), "DRAFT");
    }

    @PostMapping("/api/post/{id}/submit")
    @ResponseBody
    public Result<Map<String, Object>> submitApi(@PathVariable("id") String id, HttpServletRequest request) {
        verifyCsrf(request);
        Long postId = parseId(id);
        posts.submitDraft(actor(), postId);
        return writeResult(postId, "REVIEW");
    }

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

    @GetMapping("/api/post/{id}")
    @ResponseBody
    public Result<PublicPost> publicDetailApi(@PathVariable("id") String id) {
        actor();
        return Result.ok(posts.getPublished(parseId(id)));
    }

    @PostMapping("/api/post/{id}/comment")
    @ResponseBody
    public Result<Void> comment(@PathVariable("id") String id,
                                @RequestParam(value = "content", required = false) String content,
                                HttpServletRequest request) {
        verifyCsrf(request);
        posts.comment(actor(), parseId(id), content);
        return Result.ok();
    }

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

    @GetMapping(PUBLIC_PATH)
    public String publicPage(@RequestParam(value = "category", required = false) String category,
                             @RequestParam(value = "keyword", required = false) String keyword,
                             @RequestParam(value = "pageNum", defaultValue = "1") int pageNum,
                             @RequestParam(value = "pageSize", defaultValue = "10") int pageSize,
                             @RequestParam(value = "fragment", required = false) String fragment,
                             Model model) {
        // 游客可浏览公开帖子（任务书 3(1)）；此处不调用 actor()
        PageResult<PublicPost> page = posts.pagePublished(category, keyword, new PageQuery(pageNum, pageSize));
        pageModel(model, page, PUBLIC_PATH);
        filters(model, null, category, keyword);
        model.addAttribute("activeCategory", category);
        publicNavigation(model, page.getPageNum(), page.getPageSize());
        return "1".equals(fragment) ? "community/list_fragment" : "community/public_posts";
    }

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

    private void publicNavigation(Model model, int pageNum, int pageSize) {
        model.addAttribute("listPageNum", pageNum);
        model.addAttribute("listPageSize", pageSize);
    }

    @GetMapping("/api/admin/post/list")
    @ResponseBody
    public Result<PageResult<Post>> reviewApi(@RequestParam(value = "status", defaultValue = "REVIEW") String status,
            @RequestParam(value = "category", required = false) String category,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "pageNum", defaultValue = "1") int pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") int pageSize) {
        return Result.ok(posts.pageReviewQueue(actor(), status, category, keyword, new PageQuery(pageNum, pageSize)));
    }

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

    @GetMapping("/admin/community/post/{id}")
    public String reviewDetail(@PathVariable("id") String id, HttpServletRequest request, Model model) {
        model.addAttribute("post", posts.getForReview(actor(), parseId(id)));
        model.addAttribute("csrfToken", csrf(request));
        return "community/post_review_detail";
    }

    @PostMapping("/api/admin/post/{id}/resubmit")
    @ResponseBody
    public Result<Map<String, Object>> resubmitOfflineApi(@PathVariable("id") String id,
                                                         HttpServletRequest request) {
        verifyCsrf(request);
        Long postId = parseId(id);
        posts.sendOfflineToReview(actor(), postId);
        return writeResult(postId, "REVIEW");
    }

    @PostMapping("/admin/community/post/{id}/resubmit")
    public String resubmitOfflineForm(@PathVariable("id") String id, HttpServletRequest request,
                                      RedirectAttributes redirect) {
        verifyCsrf(request);
        posts.sendOfflineToReview(actor(), parseId(id));
        redirect.addFlashAttribute("notice", "帖子已送回审核队列");
        return "redirect:" + REVIEW_PATH;
    }

    @PostMapping(value = "/api/admin/post/review", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public Result<Map<String, Object>> reviewJson(@RequestBody ReviewRequest review, HttpServletRequest request) {
        verifyCsrf(request);
        return Result.ok(posts.review(actor(), review.getPostId(), review.getResult(), review.getOpinion()));
    }

    @PostMapping(value = "/api/admin/post/review", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    @ResponseBody
    public Result<Map<String, Object>> reviewApiForm(@RequestParam("postId") String id,
            @RequestParam("result") String result, @RequestParam("opinion") String opinion,
            HttpServletRequest request) {
        verifyCsrf(request);
        return Result.ok(posts.review(actor(), parseId(id), result, opinion));
    }

    @PostMapping("/admin/community/post/review")
    public String reviewForm(@RequestParam("postId") String id, @RequestParam("result") String result,
                             @RequestParam("opinion") String opinion, HttpServletRequest request,
                             RedirectAttributes redirect) {
        verifyCsrf(request);
        posts.review(actor(), parseId(id), result, opinion);
        redirect.addFlashAttribute("notice", "审核结果已保存");
        return "redirect:" + REVIEW_PATH;
    }

    @ExceptionHandler(BizException.class)
    public Object handleBiz(BizException e, HttpServletRequest request) {
        return error(e, request);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class,
            org.springframework.web.bind.MissingServletRequestParameterException.class,
            org.springframework.web.bind.MethodArgumentNotValidException.class,
            org.springframework.validation.BindException.class,
            org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class})
    public Object handleInvalidInput(HttpServletRequest request) {
        return handleBiz(new BizException(422, "请求格式或参数不正确"), request);
    }

    private void owned(String status, int pageNum, int pageSize, String path,
                       HttpServletRequest request, Model model) {
        Long owner = actor();
        pageModel(model, posts.pageOwned(owner, status, new PageQuery(pageNum, pageSize)), path);
        filters(model, status, null, null);
        model.addAttribute("canPost", roles.hasFunc(owner, "POST"));
        model.addAttribute("csrfToken", csrf(request));
    }

    private void pageModel(Model model, PageResult<?> page, String path) {
        model.addAttribute("page", page);
        model.addAttribute("pageSizes", Arrays.asList(10, 20, 50, 100));
        model.addAttribute("listBasePath", path);
    }

    private void filters(Model model, String status, String category, String keyword) {
        Map<String, String> filters = new LinkedHashMap<>();
        if (status != null && !status.isEmpty()) filters.put("status", status);
        if (category != null && !category.isEmpty()) filters.put("category", category);
        if (keyword != null && !keyword.isEmpty()) filters.put("keyword", keyword);
        model.addAttribute("listFilters", filters);
        model.addAttribute("statusOptions", StatusDict.options(StatusDict.POST));
        model.addAttribute("categories", StatusDict.options(StatusDict.POST_CATEGORY));
    }

    private void prepareEditor(HttpServletRequest request, Model model, PostDraftRequest draft) {
        model.addAttribute("draft", draft);
        model.addAttribute("categories", StatusDict.options(StatusDict.POST_CATEGORY));
        model.addAttribute("csrfToken", csrf(request));
    }

    private Long save(PostDraftRequest draft) {
        if (draft == null) {
            throw new BizException(422, "请填写草稿内容");
        }
        Long id = draft.getId() == null ? null : parseId(draft.getId());
        return posts.saveDraft(actor(), id, draft.getCategory(), draft.getTitle(), draft.getContent());
    }


    private void requirePostPermission() {
        if (!roles.hasFunc(actor(), "POST")) {
            throw new BizException(403, "没有发帖权限");
        }
    }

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

        public Long getPostId() { return postId; }
        public void setPostId(Long postId) { this.postId = postId; }
        public String getResult() { return result; }
        public void setResult(String result) { this.result = result; }
        public String getOpinion() { return opinion; }
        public void setOpinion(String opinion) { this.opinion = opinion; }
    }
}
