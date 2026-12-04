package com.bjfu.senzhi.controller.frontend;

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

    @GetMapping("/science")
    public String index(Model model) {
        model.addAttribute("publicMenus", PublicNavigationAdvice.items());
        return "science/index";
    }
}
