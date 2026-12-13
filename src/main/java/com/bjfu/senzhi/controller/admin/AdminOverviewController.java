package com.bjfu.senzhi.controller.admin;

import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.service.OverviewService;
import com.bjfu.senzhi.service.RoleService;
import com.bjfu.senzhi.util.CurrentUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 超级管理员概览（任务书 4(3)）。
 *
 * <p>统计卡片 + 三类图表 + 作业区分布 + 待办明细；支持按
 * 日期区间、单位、作业区、动物/植物筛选，筛选条件全部通过 URL 参数传递，
 * 因此返回概览时条件自然保留。</p>
 *
 * <p>只有 SUPER_ADMIN 可进。</p>
 */
@Controller
public class AdminOverviewController {

    private static final String PERM_SUPER = "SUPER_ADMIN";

    @Autowired
    private OverviewService overviewService;//依赖注入 所有的统计查询都交给该服务

    @Autowired
    private RoleService roles;

    @GetMapping("/admin/overview")
    //从url拿参数
    public String overview(@RequestParam(value = "from", required = false) String from,
                           @RequestParam(value = "to", required = false) String to,
                           @RequestParam(value = "orgId", required = false) Long orgId,
                           @RequestParam(value = "areaId", required = false) Long areaId,
                           @RequestParam(value = "category", required = false) String category,
                           Model model) {
        SysUser me = CurrentUser.get();
        if (me == null) {
            throw new BizException(401, "请先登录");
        }
        if (!roles.hasRole(me.getId(), PERM_SUPER)) {
            throw new BizException(403, "只有超级管理员可以查看全系统概览");
        }

        Map<String, Object> filter = new LinkedHashMap<String, Object>();
        filter.put("from", blank(from));
        filter.put("to", blank(to));
        filter.put("orgId", orgId);
        filter.put("areaId", areaId);
        filter.put("category", blank(category));
        
        Map<String, Object> data = overviewService.overview(filter);
        //model方法参数，放到request域里面，给jsp用，jsp用`${filter}`可以读到
        model.addAttribute("ov", data);
        model.addAttribute("todos", data.get("todos"));
        model.addAttribute("areasJson", toJson(data.get("areas")));
        model.addAttribute("filter", filter);
        model.addAttribute("options", overviewService.filterOptions(orgId));
        model.addAttribute("filterActive", filter.get("from") != null || filter.get("to") != null
                || orgId != null || areaId != null || filter.get("category") != null);
        // 显示统计时间（任务书：显示统计时间）
        model.addAttribute("statTime", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        return "admin/overview";
    }

    /** 概览下钻：某物种（或当前筛选）的样本明细，条件与概览一致 */
    @GetMapping("/admin/overview/sample")
    public String sample(@RequestParam(value = "speciesId", required = false) Long speciesId,
                         @RequestParam(value = "from", required = false) String from,
                         @RequestParam(value = "to", required = false) String to,
                         @RequestParam(value = "orgId", required = false) Long orgId,
                         @RequestParam(value = "areaId", required = false) Long areaId,
                         @RequestParam(value = "category", required = false) String category,
                         @RequestParam(value = "mediaType", required = false) String mediaType,
                         @RequestParam(value = "pageNum", required = false, defaultValue = "1") int pageNum,
                         Model model) {
        SysUser me = CurrentUser.get();
        if (me == null) {
            throw new BizException(401, "请先登录");
        }
        if (!roles.hasRole(me.getId(), PERM_SUPER)) {
            throw new BizException(403, "只有超级管理员可以查看样本明细");
        }
        Map<String, Object> filter = new LinkedHashMap<String, Object>();
        filter.put("speciesId", speciesId);
        filter.put("from", blank(from));
        filter.put("to", blank(to));
        filter.put("orgId", orgId);
        filter.put("areaId", areaId);
        filter.put("category", blank(category));
        filter.put("mediaType", blank(mediaType));

        Map<String, Object> result = overviewService.sampleDetail(filter, pageNum, 20);
        model.addAttribute("rows", result.get("rows"));
        model.addAttribute("total", result.get("total"));
        model.addAttribute("pageNum", result.get("pageNum"));
        model.addAttribute("totalPages", result.get("totalPages"));
        model.addAttribute("counts", result.get("counts"));
        model.addAttribute("filter", filter);
        model.addAttribute("statTime", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        return "admin/overview_sample";
    }

    private String blank(String value) {
        return value == null || value.trim().isEmpty() ? null : value.trim();
    }

    /**
     * 地图数据转 JSON：作业区边界与统计值全部来自数据库。
     * 转义 "&lt;/" 防止数据里出现 &lt;/script&gt; 提前闭合脚本标签。
     */
    private String toJson(Object value) {
        try {
            String json = new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(value);
            return json.replace("</", "<\\/");
        } catch (Exception e) {
            return "[]";
        }
    }
}
