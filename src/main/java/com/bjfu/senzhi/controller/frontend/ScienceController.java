package com.bjfu.senzhi.controller.frontend;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * 科普频道（公开页）。
 *
 * <p>当前为占位页：首页与页脚的「科普」入口先落到这里，
 * 正式内容（科普文章列表、分类筛选、详情）由后续迭代补。</p>
 */
@Controller
public class ScienceController {

    @Autowired
    private com.bjfu.senzhi.service.admin.AnnouncementService announcementService;

    /** 前台公告页：只展示已发布公告 */
    @GetMapping("/announcements")
    public String announcements(Model model) {
        model.addAttribute("publicTitle", "公告");
        model.addAttribute("publicActive", "notice");
        model.addAttribute("publicMenus", PublicNavigationAdvice.items());
        model.addAttribute("announcements", announcementService.published(20));
        return "frontend/announcement_page";
    }

    @GetMapping("/science")
    public String index(Model model) {
        model.addAttribute("publicMenus", PublicNavigationAdvice.items());
        return "science/index";
    }
}
