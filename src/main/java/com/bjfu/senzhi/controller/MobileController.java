package com.bjfu.senzhi.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

/**
 * 移动端入口（占位）。
 *
 * <p><b>为什么必须有这个 Controller</b>：JSP 由容器里的 JspServlet 直接处理，
 * 不走 DispatcherServlet，因此也<b>不会经过 Spring 拦截器</b>。
 * 如果移动端页面放在 <code>webapp/mobile/*.jsp</code>，任何人直接敲地址就能打开，
 * 鉴权完全失效。所以规则是：<b>所有页面一律放 WEB-INF/views 下，由 Controller 转发</b>。</p>
 *
 * <p>真正的底部导航、抽屉、四个入口由成员3 在 P5 实现，本页只是占位。</p>
 */
@Controller
public class MobileController {

    @RequestMapping(value = {"/mobile", "/mobile/index"}, method = RequestMethod.GET)
    public String index() {
        return "mobile/index";
    }
}
