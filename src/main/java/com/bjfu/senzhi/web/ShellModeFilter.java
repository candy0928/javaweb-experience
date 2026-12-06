package com.bjfu.senzhi.web;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.io.IOException;

/**
 * 浏览壳模式开关（2026-12-06）。
 *
 * <p>识图与知音从顶部导航进入时带 {@code ?shell=public}，本过滤器把模式记进会话，
 * 使上传/提交后的 302 跳转仍停留在无工作台侧栏的页面；点击工作台侧栏链接带
 * {@code ?shell=workbench} 时清除，恢复正常工作台布局。</p>
 */
public class ShellModeFilter implements Filter {

    private static final String ATTR = "publicShell";

    /** 识别流程页：识图/知音的新建页与结果页 */
    private static final java.util.regex.Pattern FLOW = java.util.regex.Pattern.compile(
            ".*/(identify|audio)/task/(new|\\d+)$");

    @Override
    public void init(FilterConfig config) {
    }

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        if (req instanceof HttpServletRequest) {
            HttpServletRequest request = (HttpServletRequest) req;
            String shell = request.getParameter("shell");
            HttpSession session = request.getSession();
            if ("public".equals(shell)) {
                session.setAttribute(ATTR, Boolean.TRUE);
            } else if ("workbench".equals(shell)) {
                session.removeAttribute(ATTR);
            }
            Object flag = session.getAttribute(ATTR);
            // 只有"识别流程本身"（新建/结果）用无侧栏的主页面壳；
            // 识别历史、我的文件等属于工作台，进入时仍显示左侧栏。
            String uri = request.getRequestURI();
            boolean flowPage = uri != null && FLOW.matcher(uri).find();
            request.setAttribute("shellPublic", Boolean.TRUE.equals(flag) && flowPage);
        }
        chain.doFilter(req, res);
    }

    @Override
    public void destroy() {
    }
}
