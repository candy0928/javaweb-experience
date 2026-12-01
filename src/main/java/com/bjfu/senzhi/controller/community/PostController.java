package com.bjfu.senzhi.controller.community;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PostDraftRequest;
import com.bjfu.senzhi.dto.Result;
import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.interceptor.LoginInterceptor;
import com.bjfu.senzhi.service.PostService;
import com.bjfu.senzhi.util.StatusDict;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import javax.servlet.http.HttpServletRequest;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

@Controller
public class PostController {

    private static final String EDIT_VIEW = "community/post_edit";
    private static final String LIST_REDIRECT = "redirect:/community/post/list";

    private final PostService postService;

    @Autowired
    public PostController(PostService postService) {
        this.postService = postService;
    }

    @InitBinder("draft")
    public void bindDraft(WebDataBinder binder) {
        binder.setAllowedFields("id", "category", "title", "content");
    }

    @GetMapping("/community/post/new")
    public String newPost(Model model) {
        model.addAttribute("draft", new PostDraftRequest());
        addCategories(model);
        return EDIT_VIEW;
    }

    @GetMapping("/community/post/list")
    public String list(@RequestParam(value = "pageNum", defaultValue = "1") int pageNum,
                       @RequestParam(value = "pageSize", defaultValue = "10") int pageSize,
                       HttpServletRequest request, Model model) {
        model.addAttribute("page", postService.pageOwned(currentUserId(request), new PageQuery(pageNum, pageSize)));
        model.addAttribute("pageSizes", Arrays.asList(10, 20, 50, 100));
        return "community/post_list";
    }

    @PostMapping("/community/post/save")
    public String saveForm(@ModelAttribute("draft") PostDraftRequest draft, HttpServletRequest request,
                           Model model, RedirectAttributes redirect) {
        try {
            save(draft, request);
        } catch (BizException e) {
            addCategories(model);
            model.addAttribute("error", e.getMessage());
            return EDIT_VIEW;
        }
        redirect.addFlashAttribute("notice", "草稿已保存");
        return LIST_REDIRECT;
    }

    @PostMapping("/community/post/{id}/submit")
    public String submitForm(@PathVariable("id") String id,
                             @RequestParam(value = "pageNum", defaultValue = "1") int pageNum,
                             @RequestParam(value = "pageSize", defaultValue = "10") int pageSize,
                             HttpServletRequest request, RedirectAttributes redirect) {
        try {
            postService.submitDraft(currentUserId(request), parseId(id));
            redirect.addFlashAttribute("notice", "已提交审核");
        } catch (BizException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        PageQuery page = new PageQuery(pageNum, pageSize);
        redirect.addAttribute("pageNum", page.getPageNum());
        redirect.addAttribute("pageSize", page.getPageSize());
        return LIST_REDIRECT;
    }

    @PostMapping(value = "/api/post/save", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public Result<Map<String, Object>> saveJson(@RequestBody(required = false) PostDraftRequest draft,
                                                 HttpServletRequest request) {
        return writeResult(save(draft, request), "DRAFT");
    }

    @PostMapping(value = "/api/post/save", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    @ResponseBody
    public Result<Map<String, Object>> saveApiForm(@ModelAttribute("draft") PostDraftRequest draft,
                                                    HttpServletRequest request) {
        return writeResult(save(draft, request), "DRAFT");
    }

    @PostMapping("/api/post/{id}/submit")
    @ResponseBody
    public Result<Map<String, Object>> submitApi(@PathVariable("id") String id, HttpServletRequest request) {
        Long postId = parseId(id);
        postService.submitDraft(currentUserId(request), postId);
        return writeResult(postId, "REVIEW");
    }

    @ExceptionHandler(BizException.class)
    public Object handleBiz(BizException e, HttpServletRequest request) {
        if (request.getRequestURI().startsWith(request.getContextPath() + "/api/post/")) {
            return ResponseEntity.status(e.getCode()).body(Result.fail(e.getCode(), e.getMessage()));
        }
        ModelAndView view = new ModelAndView("error");
        view.addObject("code", e.getCode());
        view.addObject("message", e.getMessage());
        return view;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Result<Void>> handleUnreadableJson() {
        return ResponseEntity.unprocessableEntity().body(Result.fail(422, "请求 JSON 格式不正确"));
    }

    private Long save(PostDraftRequest draft, HttpServletRequest request) {
        if (draft == null) {
            throw new BizException(422, "请填写草稿内容");
        }
        if (draft.getId() != null) {
            throw new BizException(422, "本轮仅支持新建草稿");
        }
        return postService.saveDraft(currentUserId(request), draft.getCategory(), draft.getTitle(), draft.getContent());
    }

    private Long currentUserId(HttpServletRequest request) {
        Object user = request.getAttribute(LoginInterceptor.SESSION_USER);
        return user instanceof SysUser ? ((SysUser) user).getId() : null;
    }

    private Long parseId(String value) {
        try {
            return Long.valueOf(value);
        } catch (NumberFormatException e) {
            throw new BizException(422, "无效的帖子 ID");
        }
    }

    private void addCategories(Model model) {
        model.addAttribute("categories", StatusDict.options(StatusDict.POST_CATEGORY));
    }

    private Result<Map<String, Object>> writeResult(Long id, String status) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", id);
        data.put("status", status);
        return Result.ok(data);
    }
}
