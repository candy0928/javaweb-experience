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

public class ShellModeFilter implements Filter {
	//session里面的key
    private static final String ATTR = "publicShell";
    //session里面存的标记，没存过就是null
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
            //从URL查询串读取shell参数 比如访问/identify/task/new?shell=public，所以shell=public
            String shell = request.getParameter("shell");
            //拿会话，没有会话就新创建一个
            HttpSession session = request.getSession();
            if ("public".equals(shell)) {
                session.setAttribute(ATTR, Boolean.TRUE);
            } else if ("workbench".equals(shell)) {
            	//删掉标签，防止用户出不来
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
