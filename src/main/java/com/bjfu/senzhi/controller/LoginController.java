package com.bjfu.senzhi.controller;

import com.bjfu.senzhi.dto.Result;
import com.bjfu.senzhi.dto.RoleOption;
import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.interceptor.LoginInterceptor;
import com.bjfu.senzhi.service.RoleService;
import com.bjfu.senzhi.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.util.Collections;
import java.util.List;

/**
 * 登录 / 退出 / 首页。
 *
 * <p>会话用 HttpSession 维护；退出时 session.invalidate()，
 * 之后直接访问受限地址必须重新鉴权（由 LoginInterceptor 保证）。</p>
 */
@Controller
public class LoginController {

    private static final Logger log = LoggerFactory.getLogger(LoginController.class);

    /** 会话属性：登录时选定的身份（RoleService 按它裁剪权限与菜单）。 */
    private static final String ACTIVE_ROLE_KEY = "loginActiveRole";
    /** 多身份账号的“待选身份”登录态（尚未真正登录）。 */
    private static final String PENDING_USER_KEY = "loginPendingUserId";
    private static final String PENDING_REDIRECT_KEY = "loginPendingRedirect";

    @Autowired
    private UserService userService;

    @Autowired
    private RoleService roleService;

    /** 登录页 */
    /**
     * 登录入口不再有独立页面：统一回到公开首页并在页面上弹出登录框。
     * <p>保留 /login 这个地址是为了兼容拦截器的 {@code ?redirect=} 跳转：
     * 未登录访问受限页时会 302 到 {@code /login?redirect=/xxx}，
     * 这里再转到首页并带上同样的 redirect，登录成功后仍能回到原页面。</p>
     */
    @RequestMapping(value = "/login", method = RequestMethod.GET)
    public String loginPage(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null && session.getAttribute(LoginInterceptor.SESSION_USER) != null) {
            return landingFrom(request);
        }
        String redirect = request.getParameter("redirect");
        StringBuilder target = new StringBuilder("redirect:/?modal=login");
        if (redirect != null && redirect.startsWith("/") && !redirect.startsWith("//")) {
            try {
                target.append("&redirect=").append(java.net.URLEncoder.encode(redirect, "UTF-8"));
            } catch (java.io.UnsupportedEncodingException ignored) {
                // UTF-8 一定存在，这里不会发生
            }
        }
        return target.toString();
    }

    /** 注册入口：没有独立注册页，直接打开弹窗（/auth/register 是提交接口） */
    @RequestMapping(value = "/register", method = RequestMethod.GET)
    public String registerPage() {
        return "redirect:/login?modal=register";
    }

    /** 登录提交（POST，禁止 GET 写入） */
    @RequestMapping(value = "/login", method = RequestMethod.POST)
    public String doLogin(@RequestParam(value = "account", required = false) String account,
                          @RequestParam(value = "password", required = false) String password,
                          @RequestParam(value = "redirect", required = false) String redirect,
                          HttpServletRequest request,
                          Model model) {
        try {
            SysUser user = userService.login(account, password);
            List<RoleOption> roles = roleService.loginRolesOf(user.getId());
            // 多身份账号（如“注册用户 + 超级管理员”）：先在登录页选身份，再建立登录会话
            if (roles.size() > 1) {
                HttpSession old = request.getSession(false);
                if (old != null) {
                    old.invalidate();
                }
                HttpSession pendingSession = request.getSession(true);
                pendingSession.setAttribute(PENDING_USER_KEY, user.getId());
                if (redirect != null && redirect.startsWith("/") && !redirect.startsWith("//")) {
                    pendingSession.setAttribute(PENDING_REDIRECT_KEY, redirect);
                }
                pendingSession.setMaxInactiveInterval(10 * 60);
                return "redirect:/login/choose-role";
            }
            String roleCode = roles.isEmpty() ? null : roles.get(0).getRoleCode();
            return completeLogin(request, roleCode, redirect, user);
        } catch (BizException e) {
            // 独立登录页已删除：失败时回首页并让弹窗显示错误，不能让用户看到 404
            log.info("登录被拒绝：{}", e.getMessage());
            StringBuilder target = new StringBuilder("redirect:/?modal=login&loginError=")
                    .append(urlEncode(e.getMessage() == null ? "登录失败" : e.getMessage()));
            if (account != null && !account.isEmpty()) {
                target.append("&account=").append(urlEncode(account));
            }
            if (redirect != null && redirect.startsWith("/") && !redirect.startsWith("//")) {
                target.append("&redirect=").append(urlEncode(redirect));
            }
            return target.toString();
        }
    }

    /** 多身份账号：选择本次登录身份（页面）。 */
    @RequestMapping(value = "/login/choose-role", method = RequestMethod.GET)
    public String chooseRolePage(HttpServletRequest request, Model model) {
        HttpSession session = request.getSession(false);
        if (session != null && session.getAttribute(LoginInterceptor.SESSION_USER) != null) {
            return landingFrom(request);
        }
        Object pending = session == null ? null : session.getAttribute(PENDING_USER_KEY);
        if (!(pending instanceof Long)) {
            return "redirect:/?modal=login";
        }
        SysUser user = userService.getById((Long) pending);
        if (user == null) {
            session.removeAttribute(PENDING_USER_KEY);
            return "redirect:/?modal=login&loginError=" + urlEncode("账号状态已变化，请重新登录");
        }
        List<RoleOption> roles = roleService.loginRolesOf(user.getId());
        if (roles.size() <= 1) {
            return completeLogin(request, roles.isEmpty() ? null : roles.get(0).getRoleCode(),
                    (String) session.getAttribute(PENDING_REDIRECT_KEY), user);
        }
        model.addAttribute("pendingAccount", user.getAccount());
        model.addAttribute("roles", roles);
        return "login/choose_role";
    }

    /** 多身份账号：提交所选身份，完成登录。 */
    @RequestMapping(value = "/login/choose-role", method = RequestMethod.POST)
    public String chooseRoleSubmit(@RequestParam(value = "roleCode", required = false) String roleCode,
                                   HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        Object pending = session == null ? null : session.getAttribute(PENDING_USER_KEY);
        if (!(pending instanceof Long) || roleCode == null || roleCode.trim().isEmpty()) {
            return "redirect:/?modal=login&loginError=" + urlEncode("登录已过期，请重新登录");
        }
        SysUser user = userService.getById((Long) pending);
        List<RoleOption> roles = user == null ? Collections.<RoleOption>emptyList()
                : roleService.loginRolesOf(user.getId());
        String chosen = roleCode.trim();
        boolean allowed = false;
        for (RoleOption role : roles) {
            if (chosen.equals(role.getRoleCode())) {
                allowed = true;
                break;
            }
        }
        if (!allowed) {
            return "redirect:/?modal=login&loginError=" + urlEncode("请选择有效的登录身份");
        }
        String redirect = session.getAttribute(PENDING_REDIRECT_KEY) instanceof String
                ? (String) session.getAttribute(PENDING_REDIRECT_KEY) : null;
        return completeLogin(request, chosen, redirect, user);
    }

    /** 登录（AJAX 弹窗内）：多身份时不跳页，返回可选择的身份列表。 */
    @RequestMapping(value = "/api/auth/login", method = RequestMethod.POST)
    @ResponseBody
    public Result<java.util.Map<String, Object>> loginApi(
            @RequestParam(value = "account", required = false) String account,
            @RequestParam(value = "password", required = false) String password,
            @RequestParam(value = "redirect", required = false) String redirect,
            HttpServletRequest request) {
        try {
            SysUser user = userService.login(account, password);
            List<RoleOption> roles = roleService.loginRolesOf(user.getId());
            if (roles.size() > 1) {
                HttpSession old = request.getSession(false);
                if (old != null) {
                    old.invalidate();
                }
                HttpSession pending = request.getSession(true);
                pending.setAttribute(PENDING_USER_KEY, user.getId());
                if (redirect != null && redirect.startsWith("/") && !redirect.startsWith("//")) {
                    pending.setAttribute(PENDING_REDIRECT_KEY, redirect);
                }
                pending.setMaxInactiveInterval(10 * 60);
                java.util.Map<String, Object> data = new java.util.LinkedHashMap<String, Object>();
                data.put("chooseRole", true);
                data.put("account", user.getAccount());
                data.put("roles", roles);
                return Result.ok(data);
            }
            String roleCode = roles.isEmpty() ? null : roles.get(0).getRoleCode();
            return Result.ok(redirectData(request, completeLogin(request, roleCode, redirect, user)));
        } catch (BizException e) {
            return Result.fail(e.getCode(), e.getMessage());
        }
    }

    /** 选择登录身份（AJAX 弹窗内）：完成后返回跳转地址。 */
    @RequestMapping(value = "/api/auth/choose-role", method = RequestMethod.POST)
    @ResponseBody
    public Result<java.util.Map<String, Object>> chooseRoleApi(
            @RequestParam(value = "roleCode", required = false) String roleCode,
            HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        Object pending = session == null ? null : session.getAttribute(PENDING_USER_KEY);
        if (!(pending instanceof Long) || roleCode == null || roleCode.trim().isEmpty()) {
            return Result.fail(403, "登录已过期，请重新登录");
        }
        SysUser user = userService.getById((Long) pending);
        List<RoleOption> roles = user == null ? Collections.<RoleOption>emptyList()
                : roleService.loginRolesOf(user.getId());
        String chosen = roleCode.trim();
        boolean allowed = false;
        for (RoleOption role : roles) {
            if (chosen.equals(role.getRoleCode())) {
                allowed = true;
                break;
            }
        }
        if (!allowed) {
            return Result.fail(422, "请选择有效的登录身份");
        }
        String redirect = session.getAttribute(PENDING_REDIRECT_KEY) instanceof String
                ? (String) session.getAttribute(PENDING_REDIRECT_KEY) : null;
        try {
            return Result.ok(redirectData(request, completeLogin(request, chosen, redirect, user)));
        } catch (BizException e) {
            return Result.fail(e.getCode(), e.getMessage());
        }
    }

    /** 把 completeLogin 的 "redirect:/xxx" 转成带 contextPath 的跳转地址。 */
    private java.util.Map<String, Object> redirectData(HttpServletRequest request, String target) {
        String path = target != null && target.startsWith("redirect:")
                ? target.substring("redirect:".length()) : "/";
        java.util.Map<String, Object> data = new java.util.LinkedHashMap<String, Object>();
        data.put("redirect", request.getContextPath() + path);
        return data;
    }

    /** 建立登录会话：换新 Session，写入登录人与本次身份；按身份给落点。 */
    private String completeLogin(HttpServletRequest request, String roleCode, String redirect, SysUser user) {
        HttpSession old = request.getSession(false);
        if (old != null) {
            old.invalidate(); // 防会话固定攻击：登录成功后换新会话
        }
        HttpSession session = request.getSession(true);
        session.setAttribute(LoginInterceptor.SESSION_USER, user);
        if (roleCode != null && !roleCode.isEmpty()) {
            session.setAttribute(ACTIVE_ROLE_KEY, roleCode);
        }
        session.setMaxInactiveInterval(30 * 60);
        // 以超级管理员身份进入，固定进系统概览，不回到登录前页面
        if ("SUPER_ADMIN".equals(roleCode)) {
            return "redirect:/admin/overview";
        }
        if (redirect != null && redirect.startsWith("/") && !redirect.startsWith("//")) {
            return "redirect:" + redirect;
        }
        return landing(user);
    }

    /** 登录后的个人首页 */
    @RequestMapping(value = "/home", method = RequestMethod.GET)
    public String home(HttpServletRequest request, Model model) {
        // 拦截器会塞 request 属性；这里再兜底从 Session 取一次，防止将来路由调整后 NPE
        SysUser loginUser = (SysUser) request.getAttribute("loginUser");
        if (loginUser == null) {
            HttpSession session = request.getSession(false);
            if (session != null) {
                loginUser = (SysUser) session.getAttribute(LoginInterceptor.SESSION_USER);
            }
        }
        if (loginUser == null) {
            return "redirect:/login";
        }
        // 工作台首页已取消：除超管外，登录后直接进入各自业务首页
          return landingFrom(request);
    }

    /** 退出：销毁会话 */
    /** 从当前会话取出登录人并返回其默认首页。 */
    private String landingFrom(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        SysUser user = session == null ? null
                : (SysUser) session.getAttribute(LoginInterceptor.SESSION_USER);
        return landing(user);
    }

    /** 按角色给出登录后的落点：超管保留概览，其余直接进业务首页。 */
    private String landing(SysUser user) {
        if (user == null) {
            return "redirect:/login";
        }
        java.util.Set<String> funcs = roleService.allFuncs(user.getId());
        if (funcs.contains("*") || funcs.contains("SUPER_ADMIN")
                || roleService.hasRole(user.getId(), "SUPER_ADMIN")) {
            return "redirect:/admin/overview";
        }
        if (funcs.contains("USER_ADMIN")) {
            return "redirect:/admin/community/post/list";
        }
        if (funcs.contains("VERIFY") || funcs.contains("EXPERT_REPLY")) {
            return "redirect:/expert/question/list";
        }
        if (funcs.contains("TASK_MANAGE")) {
            return "redirect:/admin/org/list";
        }
        if (funcs.contains("TASK_EXEC")) {
            return "redirect:/field/tasks";
        }
        return "redirect:/notice/list";
    }

    @RequestMapping(value = "/logout", method = RequestMethod.GET)
    public String logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        // 退出后回公开首页（游客视角），不再弹登录页
        return "redirect:/?logout=1";
    }

    /** URL 编码（UTF-8 一定存在，异常在内部吞掉） */
    private static String urlEncode(String value) {
        try {
            return java.net.URLEncoder.encode(value, "UTF-8");
        } catch (java.io.UnsupportedEncodingException ignored) {
            return value;
        }
    }
}
