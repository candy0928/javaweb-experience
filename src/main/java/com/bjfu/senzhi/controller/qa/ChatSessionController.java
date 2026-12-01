package com.bjfu.senzhi.controller.qa;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.service.ChatSessionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.util.Arrays;
import java.util.UUID;

@Controller
@RequestMapping("/qa")
public class ChatSessionController {
    private static final String CSRF_KEY = "m5ChatCsrf";
    @Autowired
    private ChatSessionService chatSessionService;

    private Long loginId(HttpServletRequest request) {
        Object value = request.getAttribute("loginUser");
        if (!(value instanceof SysUser)) { throw new BizException(401, "请先登录"); }
        return ((SysUser) value).getId();
    }

    /** 仅本模块明确返回失败HTTP状态，不改公共异常处理器。 */
    @ExceptionHandler(BizException.class)
    public ModelAndView businessError(BizException error) {
        ModelAndView view = new ModelAndView("error");
        view.addObject("code", error.getCode());
        view.addObject("message", error.getMessage());
        view.setStatus(HttpStatus.valueOf(error.getCode()));
        return view;
    }

    @RequestMapping(method = RequestMethod.GET)
    public String index() { return "redirect:/qa/session/list"; }

    @RequestMapping(value = "/session/list", method = RequestMethod.GET)
    public String list(@RequestParam(value = "pageNum", defaultValue = "1") int pageNum,
                       @RequestParam(value = "pageSize", defaultValue = "10") int pageSize,
                       @RequestParam(value = "keyword", required = false) String keyword,
                       HttpServletRequest request, Model model) {
        Long userId = loginId(request);
        HttpSession session = request.getSession(false);
        synchronized (session) {
            if (session.getAttribute(CSRF_KEY) == null) {
                session.setAttribute(CSRF_KEY, UUID.randomUUID().toString());
            }
            model.addAttribute("csrfToken", session.getAttribute(CSRF_KEY));
        }
        model.addAttribute("page", chatSessionService.pageMine(userId, new PageQuery(pageNum, pageSize), keyword));
        model.addAttribute("keyword", keyword == null ? "" : keyword.trim());
        model.addAttribute("pageSizes", Arrays.asList(10, 20, 50, 100));
        return "qa/session_list";
    }

    @RequestMapping(value = "/session/create", method = RequestMethod.POST)
    public String create(@RequestParam(value = "title", required = false) String title,
                         @RequestParam(value = "csrfToken", required = false) String csrfToken,
                         HttpServletRequest request, RedirectAttributes flash) {
        Long userId = loginId(request);
        HttpSession session = request.getSession(false);
        Object expected = session == null ? null : session.getAttribute(CSRF_KEY);
        if (!(expected instanceof String) || !expected.equals(csrfToken)) {
            throw new BizException(403, "页面已失效，请刷新后重试");
        }
        try {
            chatSessionService.create(userId, title);
            flash.addFlashAttribute("successMessage", "会话已保存");
        } catch (BizException e) {
            if (e.getCode() != 422) { throw e; }
            flash.addFlashAttribute("errorMessage", e.getMessage());
        }
        // POST/Redirect/GET：刷新列表不会再次提交创建。
        return "redirect:/qa/session/list";
    }
}
