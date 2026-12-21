package com.bjfu.senzhi.controller;

import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.mapper.PublicQaMapper;
import com.bjfu.senzhi.service.menu.MenuItem;
import com.bjfu.senzhi.service.menu.MenuRegistry;
import com.bjfu.senzhi.util.CurrentUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMethod;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 移动 H5 入口：复用统一布局，业务页复用响应式页面。
 *
 * <p><b>为什么必须有这个 Controller</b>：JSP 由容器里的 JspServlet 直接处理，
 * 不走 DispatcherServlet，因此也<b>不会经过 Spring 拦截器</b>。
 * 所以规则是：<b>所有页面一律放 WEB-INF/views 下，由 Controller 转发</b>。</p>
 *
 * <p>2026-12-20 完善：新增 /mobile/directory（分类目录）与 /mobile/mine（我的），
 * 入口按登录态区分（游客先看预览页）、按角色显示工作台菜单，抽屉内可直接登录/退出。</p>
 */
@Controller
public class MobileController {

    @Autowired
    private MenuRegistry menuRegistry;

    @Autowired
    private PublicQaMapper publicQaMapper;

    @RequestMapping(value = {"/mobile", "/mobile/index"}, method = RequestMethod.GET)
    public String index(Model model) {
        SysUser me = CurrentUser.get();
        fill(model, "home", "home", "森知", "/WEB-INF/views/mobile/index_content.jsp", me);
        return "mobile/index";
    }

    @RequestMapping(value = "/mobile/directory", method = RequestMethod.GET)
    public String directory(Model model) {
        SysUser me = CurrentUser.get();
        fill(model, "directory", "home", "分类目录", "/WEB-INF/views/mobile/directory_content.jsp", me);
        return "mobile/index";
    }

    @RequestMapping(value = "/mobile/mine", method = RequestMethod.GET)
    public String mine(Model model) {
        SysUser me = CurrentUser.get();
        fill(model, "mine", "mine", "我的", "/WEB-INF/views/mobile/mine_content.jsp", me);
        return "mobile/index";
    }

    /** 手机端已公开问答列表（游客可看；数据与桌面“专家问答”公开区一致） */
    @RequestMapping(value = "/mobile/qa", method = RequestMethod.GET)
    public String publicQa(Model model) {
        SysUser me = CurrentUser.get();
        fill(model, "qa", "none", "已公开问答", "/WEB-INF/views/mobile/qa_content.jsp", me);
        model.addAttribute("publicQuestions", publicQaMapper.selectPublic(30));
        return "mobile/index";
    }

    /** 手机端公开问答详情（只读，不含附件与个人会话） */
    @RequestMapping(value = "/mobile/qa/{id}", method = RequestMethod.GET)
    public String publicQaDetail(@PathVariable("id") Long id, Model model) {
        SysUser me = CurrentUser.get();
        fill(model, "qa", "none", "问答详情", "/WEB-INF/views/mobile/qa_detail_content.jsp", me);
        model.addAttribute("question", publicQaMapper.selectPublicById(id));
        return "mobile/index";
    }

    /**
     * @param section 页面分区（除 home 外，头部显示返回箭头与标题）
     * @param active  底部导航高亮项
     */
    private void fill(Model model, String section, String active, String title,
                      String content, SysUser me) {
        boolean loggedIn = me != null;
        model.addAttribute("mobileProduction", true);
        model.addAttribute("mobileTitle", title);
        model.addAttribute("mobileSection", section);
        model.addAttribute("mobileActive", active);
        model.addAttribute("mobileHomePath", "/mobile");
        model.addAttribute("mobileAtlasPath", "/species/list");
        model.addAttribute("mobileContent", content);
        model.addAttribute("mobileDirectory", "/WEB-INF/views/mobile/directory_content.jsp");
        // 白名单路径不经过 LoginInterceptor，需手动把当前登录人放进模型供 JSP 判断
        model.addAttribute("loginUser", me);
        model.addAttribute("mobileMenus", menus(loggedIn));
        model.addAttribute("mobileTabs", tabs(loggedIn));
        // 角色工作台入口（复用 MenuRegistry 的权限过滤与分组），游客不给
        List<MenuItem> workbench = loggedIn ? menuRegistry.menusFor(me) : new ArrayList<MenuItem>();
        model.addAttribute("mobileWorkbenchMenus", workbench);
    }

    /** 移动端主导航：按登录态给出真实页或游客预览页 */
    private List<Map<String, Object>> menus(boolean loggedIn) {
        List<Map<String, Object>> list = new ArrayList<Map<String, Object>>();
        list.add(entry("identify", "识图", loggedIn ? "/identify/file/list" : "/preview/identify"));
        list.add(entry("audio", "知音", loggedIn ? "/audio/task/new" : "/preview/audio"));
        list.add(entry("atlas", "物种图鉴", "/species/list"));
        list.add(entry("qa", "知道", loggedIn ? "/qa/session/list" : "/preview/qa"));
        list.add(entry("community", "自然社区", "/community/posts"));
        list.add(entry("expertQ", "专家问答", loggedIn ? "/expert/question/list" : "/preview/expertQ"));
        list.add(entry("field", "野外作业", loggedIn ? "/field/tasks" : "/preview/field"));
        list.add(entry("directory", "分类目录", "/mobile/directory"));
        list.add(entry("science", "科普频道", "/science"));
        list.add(entry("announcements", "平台公告", "/announcements"));
        list.add(entry("observations", "公众观察", "/observations"));
        list.add(entry("publicQa", "已公开问答", "/mobile/qa"));
        list.add(entry("mine", "我的", "/mobile/mine"));
        return list;
    }

    private List<Map<String, Object>> tabs(boolean loggedIn) {
        return Arrays.asList(
                entry("home", "首页", "/mobile"),
                entry("community", "社区", "/community/posts"),
                entry("mine", "我的", "/mobile/mine"));
    }

    private Map<String, Object> entry(String key, String label, String path) {
        Map<String, Object> entry = new LinkedHashMap<String, Object>();
        entry.put("key", key);
        entry.put("label", label);
        entry.put("path", path);
        entry.put("allowed", true);
        return entry;
    }
}
