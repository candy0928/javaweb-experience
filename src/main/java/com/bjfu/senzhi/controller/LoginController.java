package com.bjfu.senzhi.controller;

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

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

/**
 * 登录 / 退出 / 首页。
 *
 * <p>会话用 HttpSession 维护；退出时 session.invalidate()，
 * 之后直接访问受限地址必须重新鉴权（由 LoginInterceptor 保证）。</p>
 */
@Controller
public class LoginController {

    private static final Logger log = LoggerFactory.getLogger(LoginController.class);

    @Autowired
    private UserService userService;

    @Autowired
    private RoleService roleService;

    /** 登录页 */
    /**
     * 登录入口不再有独立页面：统一回到公开首页并在页面上弹出登录框。
     *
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
            HttpSession old = request.getSession(false);
            if (old != null) {
                old.invalidate(); // 防会话固定攻击：登录成功后换新会话
            }
            HttpSession session = request.getSession(true);
            session.setAttribute(LoginInterceptor.SESSION_USER, user);
            session.setMaxInactiveInterval(30 * 60); // 30 分钟

            // 超管登录后固定进系统概览，不回到登录前页面
            if (roleService.hasRole(user.getId(), "SUPER_ADMIN")) {
                return "redirect:/admin/overview";
            }
            if (redirect != null && redirect.startsWith("/") && !redirect.startsWith("//")) {
                return "redirect:" + redirect;
            }
            return landingFrom(request);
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
