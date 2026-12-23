package com.bjfu.senzhi.web;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 认证类接口的最小限流：单机内存固定窗口（60 秒）。
 * 只保护登录、注册、账号检查、找回密码；多实例部署需换成 Redis 计数器。
 */
public class AuthRateLimitFilter implements Filter {

    private static final long WINDOW_MS = 60_000L;
    private static final Map<String, Window> WINDOWS = new ConcurrentHashMap<String, Window>();
    private static volatile long requests = 0;

    @Override
    public void init(FilterConfig filterConfig) { }

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;
        String path = request.getRequestURI().substring(request.getContextPath().length());
        int limit = limitOf(path, request.getMethod());
        if (limit <= 0) {
            chain.doFilter(req, res);
            return;
        }

        String ip = request.getRemoteAddr();
        String key = path + "|" + ip;
        Window window = WINDOWS.get(key);
        if (window == null) {
            window = new Window();
            Window prev = WINDOWS.putIfAbsent(key, window);
            if (prev != null) { window = prev; }
        }
        long now = System.currentTimeMillis();
        int count;
        synchronized (window) {
            if (now - window.start > WINDOW_MS) {
                window.start = now;
                window.count = 0;
            }
            count = ++window.count;
        }
        cleanup(now);

        if (count > limit) {
            response.setHeader("Retry-After", "60");
            response.setStatus(429);
            if ("/login".equals(path)) {
                response.sendRedirect(request.getContextPath() + "/?modal=login&loginError="
                        + URLEncoder.encode("请求过于频繁，请稍后再试", "UTF-8"));
                return;
            }
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":429,\"message\":\"请求过于频繁，请稍后再试\"}");
            return;
        }
        chain.doFilter(req, res);
    }

    private int limitOf(String path, String method) {
        if (("/login".equals(path) || "/api/auth/login".equals(path)) && "POST".equalsIgnoreCase(method)) { return 10; }
        if ("/api/auth/choose-role".equals(path) && "POST".equalsIgnoreCase(method)) { return 20; }
        if ("/auth/register".equals(path) && "POST".equalsIgnoreCase(method)) { return 5; }
        if ("/auth/check-account".equals(path)) { return 30; }
        if ("/forgot".equals(path) && "POST".equalsIgnoreCase(method)) { return 5; }
        return 0;
    }

    private void cleanup(long now) {
        if ((++requests & 511) != 0) { return; }
        for (Map.Entry<String, Window> entry : WINDOWS.entrySet()) {
            Window w = entry.getValue();
            if (now - w.start > WINDOW_MS * 5) { WINDOWS.remove(entry.getKey(), w); }
        }
    }

    @Override
    public void destroy() { }

    private static final class Window {
        long start = System.currentTimeMillis();
        int count;
    }
}
