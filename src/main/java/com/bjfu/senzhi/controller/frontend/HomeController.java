package com.bjfu.senzhi.controller.frontend;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PublicPost;
import com.bjfu.senzhi.entity.Species;
import com.bjfu.senzhi.service.PostService;
import com.bjfu.senzhi.service.SpeciesService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import javax.servlet.http.HttpServletRequest;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 公开首页（游客第一屏）。
 *
 * <p>与成员3 的布局预览共用同一套视图（{@code frontend/public_preview}），
 * 区别是这里挂在根路径 {@code /} 与 {@code /index} 上，供游客直接访问。</p>
 *
 * <p>数据：推荐物种 6 条、最新社区 5 条；任一服务异常时降级为"暂不可用"，
 * 不因后端故障导致首页 500。</p>
 */
@Controller
public class HomeController {

    private static final Logger log = LoggerFactory.getLogger(HomeController.class);

    @Autowired
    private SpeciesService speciesService;

    @Autowired
    private PostService postService;

    @GetMapping({"/", "/index"})
    public String home(HttpServletRequest request, Model model) {
        // 手机访问根地址直接进入移动端 H5；桌面浏览器仍看公开首页。
        // 手机上想强制看桌面版：在地址后加 ?desktop=1
        if (!"1".equals(request.getParameter("desktop")) && isMobileUA(request.getHeader("User-Agent"))) {
            return "redirect:/mobile";
        }
        model.addAttribute("publicMenus", PublicNavigationAdvice.items());

        try {
            // 首页图鉴区固定 4 个：2 种植物 + 2 种动物，便于一眼看到动物/植物两类
            List<Map<String, Object>> cards = new ArrayList<Map<String, Object>>();
            appendSpeciesCards(cards, "PLANT", 2);
            appendSpeciesCards(cards, "ANIMAL", 2);
            model.addAttribute("publicSpeciesCards", cards);
        } catch (RuntimeException failure) {
            log.warn("首页物种服务暂不可用", failure);
            model.addAttribute("homeDataError", true);
        }

        try {
            List<Map<String, Object>> cards = new ArrayList<Map<String, Object>>();
            int shown = 0;
            for (PublicPost post : postService.pagePublished(null, null, new PageQuery(1, 10)).getList()) {
                if (shown++ >= 3) {
                    break;   // 首页只展示 3 条示例
                }
                Map<String, Object> card = new LinkedHashMap<String, Object>();
                card.put("key", "post-" + post.getId());
                card.put("label", post.getTitle());
                card.put("path", "/community/posts/" + post.getId());
                card.put("summary", post.getCategoryLabel() + " · "
                        + (post.getAuthorName() == null ? "社区用户" : post.getAuthorName()));
                cards.add(card);
            }
            model.addAttribute("publicCommunityCards", cards);
        } catch (RuntimeException failure) {
            log.warn("首页社区服务暂不可用", failure);
            model.addAttribute("homeDataError", true);
        }

        return "frontend/public_preview";
    }


    /** 是否是手机（不含平板/桌面）。用于根地址在手机上进入移动端 H5。 */
    private static boolean isMobileUA(String ua) {
        if (ua == null) {
            return false;
        }
        String s = ua.toLowerCase(java.util.Locale.ROOT);
        if (s.contains("ipad")) {
            return false;
        }
        return s.contains("mobile") || s.contains("android") || s.contains("iphone")
                || s.contains("ipod") || s.contains("windows phone") || s.contains("harmonyos")
                || s.contains("hmos") || s.contains("opera mini") || s.contains("iemobile");
    }

    /** 按分类补若干张物种卡（不足时自动少展示，不抛错） */
    private void appendSpeciesCards(List<Map<String, Object>> cards, String category, int limit) {
        // PageQuery 只接受 10/20/50/100，这里取一页后截断到 limit
        List<Species> list = speciesService.page(null, category, null, new PageQuery(1, 20)).getList();
        if (list.size() > limit) {
            list = list.subList(0, limit);
        }
        for (Species species : list) {
            Map<String, Object> card = new LinkedHashMap<String, Object>();
            card.put("key", "species-" + species.getId());
            card.put("label", species.getNameCn());
            card.put("path", "/species/" + species.getId());
            card.put("kind", species.getCategoryLabel());
            card.put("summary", species.getNameLatin());
            cards.add(card);
        }
    }
}
