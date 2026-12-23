package com.bjfu.senzhi.interceptor;

import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.PrintWriter;
import java.net.URLEncoder;

/**
 * 登录拦截器（L1 登录态校验）。
 *
 * <p>关键行为：
 * <ol>
 *   <li>未登录访问受限地址 → 页面请求 302 跳登录页；AJAX/接口请求返回 401 JSON；</li>
 *   <li>每次请求重新查库校验 status，实现「禁用账号下一次请求即失效」；</li>
 *   <li>不用前端跳转代替鉴权，直接访问地址也会被拦（任务书硬要求）。</li>
 * </ol></p>
 */
public class LoginInterceptor implements HandlerInterceptor {

    public static final String SESSION_USER = "loginUser";

    private static final Logger log = LoggerFactory.getLogger(LoginInterceptor.class);
    //注入用户服务，用来去数据库实时查用户最新状态。
    @Autowired
    private UserService userService;

    /**
     * 登录拦截器入口
     * 执行时机：DispatcherServlet找到handler之后、真正调用Controller方法之前
     * 返回值:true=放行继续；false=请求就此终止，不再进入Controller
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {

    	//取当前会话，没有就返回null，不需要新建
        HttpSession session = request.getSession(false);
        //SESSION_USER是常量loginUser，登录成功时存进去SysUser
        Object cached = (session == null) ? null : session.getAttribute(SESSION_USER);
        //判空和类型校验
        if (cached instanceof SysUser) {
            SysUser current = (SysUser) cached;
            // 每次请求回库校验：账号被禁用 / 删除后立即失效（任务书 2 节）
            SysUser fresh = userService.getById(current.getId());
            if (fresh != null && "ENABLED".equals(fresh.getStatus())) {
                //这样用户改了昵称、角色后，会话里面的信息也能及时同步。
            	session.setAttribute(SESSION_USER, fresh);
                request.setAttribute("loginUser", fresh);
                return true;
            }
            log.info("会话失效：账号状态变更 userId={}", current.getId());
            //销毁会话，清除掉其中的所有属性，防止残留数据被后续代码误用
            session.invalidate();
        }

        if (isAjaxOrApi(request)) {
            writeJson401(response);
        } else {
            String ctx = request.getContextPath();
            String target = request.getRequestURI().substring(ctx.length());
            String query = request.getQueryString();
            if (query != null && !query.isEmpty()) {
                target = target + "?" + query;   // 保留筛选/分页参数，登录后回到原样
            }
            response.sendRedirect(ctx + "/login?redirect=" + URLEncoder.encode(target, "UTF-8"));
        }
        return false;
    }

    @Override
    public void postHandle(HttpServletRequest request, HttpServletResponse response,
                           Object handler, ModelAndView modelAndView) {
        // 骨架阶段无需处理
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        // 骨架阶段无需处理
    }

    private boolean isAjaxOrApi(HttpServletRequest request) {
        if ("XMLHttpRequest".equalsIgnoreCase(request.getHeader("X-Requested-With"))) {
            return true;
        }
        String uri = request.getRequestURI();
        return uri != null && uri.contains("/api/");
    }

    private void writeJson401(HttpServletResponse response) throws Exception {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");
        PrintWriter out = response.getWriter();
        out.write("{\"code\":401,\"message\":\"A0201 未登录或会话已失效\",\"data\":null}");
        out.flush();
    }
}
