package com.bjfu.senzhi.controller.frontend;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import com.bjfu.senzhi.exception.BizException;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/** 成员3布局预览。保留现有登录拦截，不注册正式业务接口、不依赖其他模块Service。 */
@Controller
@RequestMapping("/frontend/preview")
public class LayoutPreviewController {
    @RequestMapping(value = "/public", method = RequestMethod.GET)
    public String publicLayout(Model model) {
        model.addAttribute("publicMenus", Arrays.asList(
                menu("explore", "探索自然", "#explore"),
                menu("atlas", "物种图鉴", "#atlas"),
                menu("community", "自然社区", "#community"),
                menu("about", "关于森知", "#about")));
        return "frontend/public_preview";
    }

    @RequestMapping(value = "/atlas", method = RequestMethod.GET)
    public String atlasLayout(Model model) {
        // 只提供可访问的预览入口，不伪造任何业务角色或功能权限。
        model.addAttribute("workbenchMenus", Arrays.asList(
                menu("public-preview", "公开前台预览", "/frontend/preview/public"),
                menu("atlas-preview", "三栏图鉴预览", "/frontend/preview/atlas")));
        return "frontend/atlas_preview";
    }

    @RequestMapping(value = "/mobile", method = RequestMethod.GET)
    public String mobileLayout(@RequestParam(value = "section", defaultValue = "home") String section,
                               Model model) {
        configureMobile(section, model);
        return "frontend/mobile_preview";
    }

    @RequestMapping(value = "/drawer", method = RequestMethod.GET)
    public String drawerLayout(Model model) {
        configureMobile("home", model);
        model.addAttribute("mobileAutoDrawer", "taxonomy");
        return "frontend/mobile_preview";
    }

    private void configureMobile(String section, Model model) {
        // 白名单选择固定JSP，不把URL参数拼入include路径。
        Map<String, String> titles = new LinkedHashMap<String, String>();
        titles.put("home", "森知");
        titles.put("identify", "识别自然");
        titles.put("community", "自然社区");
        titles.put("mine", "我的");
        titles.put("atlas", "物种图鉴");
        if (!titles.containsKey(section)) {
            throw new BizException(422, "未知的移动端预览页面");
        }
        model.addAttribute("mobileSection", section);
        model.addAttribute("mobileTitle", titles.get(section));
        model.addAttribute("mobileActive", "atlas".equals(section) ? "home" : section);
        model.addAttribute("mobileContent", "/WEB-INF/views/frontend/mobile_" + section + ".jsp");
        model.addAttribute("mobileDirectory", "/WEB-INF/views/frontend/atlas_directory.jsp");
        model.addAttribute("mobileTabs", Arrays.asList(
                menu("home", "首页", "/frontend/preview/mobile"),
                menu("identify", "识图", "/frontend/preview/mobile?section=identify"),
                menu("community", "社区", "/frontend/preview/mobile?section=community"),
                menu("mine", "我的", "/frontend/preview/mobile?section=mine")));
        model.addAttribute("mobileMenus", Arrays.asList(
                menu("mobile-atlas", "物种图鉴预览", "/frontend/preview/mobile?section=atlas"),
                menu("mobile-identify", "识图与知音预览", "/frontend/preview/mobile?section=identify"),
                menu("desktop-home", "桌面工作台", "/home"),
                menu("desktop-public", "公开前台预览", "/frontend/preview/public")));
    }

    private Map<String, Object> menu(String key, String label, String path) {
        Map<String, Object> entry = new LinkedHashMap<String, Object>();
        entry.put("key", key);
        entry.put("label", label);
        entry.put("path", path);
        entry.put("allowed", Boolean.TRUE);
        return entry;
    }
}
