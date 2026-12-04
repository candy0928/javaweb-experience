package com.bjfu.senzhi.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.ui.Model;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import com.bjfu.senzhi.controller.frontend.PublicNavigationAdvice;

/**
 * 移动H5入口：复用M1/M2布局，导航指向正式业务页面。
 *
 * <p><b>为什么必须有这个 Controller</b>：JSP 由容器里的 JspServlet 直接处理，
 * 不走 DispatcherServlet，因此也<b>不会经过 Spring 拦截器</b>。
 * 如果移动端页面放在 <code>webapp/mobile/*.jsp</code>，任何人直接敲地址就能打开，
 * 鉴权完全失效。所以规则是：<b>所有页面一律放 WEB-INF/views 下，由 Controller 转发</b>。</p>
 *
 * <p>提供底部导航、抽屉与四个入口；独立App容器不在此Controller范围内。</p>
 */
@Controller
public class MobileController {

    @RequestMapping(value = {"/mobile", "/mobile/index"}, method = RequestMethod.GET)
    public String index(Model model) {
        model.addAttribute("mobileProduction", true);
        model.addAttribute("mobileTitle", "森知");
        model.addAttribute("mobileSection", "home");
        model.addAttribute("mobileActive", "home");
        model.addAttribute("mobileHomePath", "/mobile");
        model.addAttribute("mobileAtlasPath", "/species/list");
        model.addAttribute("mobileContent", "/WEB-INF/views/mobile/index_content.jsp");
        model.addAttribute("mobileDirectory", "/WEB-INF/views/mobile/directory_content.jsp");
        model.addAttribute("mobileTabs", Arrays.asList(entry("home", "首页", "/mobile"), entry("identify", "识图", "/identify/file/list"), entry("community", "社区", "/community/posts"), entry("mine", "我的", "/home")));
        List<Map<String,Object>> menus = new ArrayList<Map<String,Object>>();
        for (Map<String,String> menu : PublicNavigationAdvice.items()) menus.add(entry(menu.get("key"), menu.get("label"), menu.get("path")));
        model.addAttribute("mobileMenus", menus);
        return "mobile/index";
    }
    private Map<String,Object> entry(String key, String label, String path) {
        Map<String,Object> entry = new LinkedHashMap<String,Object>(); entry.put("key",key); entry.put("label",label); entry.put("path",path); entry.put("allowed",true); return entry;
    }
}
