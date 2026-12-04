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
    public String home(Model model) {
        model.addAttribute("publicMenus", PublicNavigationAdvice.items());

        try {
            List<Map<String, Object>> cards = new ArrayList<Map<String, Object>>();
            for (Species species : speciesService.findTop(6)) {
                Map<String, Object> card = new LinkedHashMap<String, Object>();
                card.put("key", "species-" + species.getId());
                card.put("label", species.getNameCn());
                card.put("path", "/species/" + species.getId());
                card.put("kind", species.getCategoryLabel());
                card.put("summary", species.getNameLatin());
                cards.add(card);
            }
            model.addAttribute("publicSpeciesCards", cards);
        } catch (RuntimeException failure) {
            log.warn("首页物种服务暂不可用", failure);
            model.addAttribute("homeDataError", true);
        }

        try {
            List<Map<String, Object>> cards = new ArrayList<Map<String, Object>>();
            for (PublicPost post : postService.pagePublished(null, null, new PageQuery(1, 5)).getList()) {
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
}
