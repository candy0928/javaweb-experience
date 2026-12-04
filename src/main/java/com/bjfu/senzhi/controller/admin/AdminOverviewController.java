package com.bjfu.senzhi.controller.admin;

import com.bjfu.senzhi.service.OverviewService;
import com.bjfu.senzhi.service.RoleService;
import com.bjfu.senzhi.util.CurrentUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.Map;

/**
 * 超级管理员概览（任务书 4(2)）。
 *
 * <p>统计卡片 + 两类图表（样本 Top5 柱状、任务状态环形）+ 近 7 天趋势 +
 * 作业区分布图 + 待办明细。所有数字来自 OverviewService，页面不写死。</p>
 *
 * <p>只有 SUPER_ADMIN 能进；其他管理员访问 403。</p>
 */
@Controller
public class AdminOverviewController {

    private static final String PERM_SUPER = "SUPER_ADMIN";

    @Autowired
    private OverviewService overviewService;

    @Autowired
    private RoleService roles;

    @GetMapping("/admin/overview")
    public String overview(Model model) {
        Long me = CurrentUser.id();
        if (me == null) {
            throw new com.bjfu.senzhi.exception.BizException(401, "请先登录");
        }
        if (!roles.hasRole(me, PERM_SUPER)) {
            throw new com.bjfu.senzhi.exception.BizException(403, "只有超级管理员可以查看全系统概览");
        }
        Map<String, Object> data = overviewService.overview();
        model.addAttribute("ov", data);
        model.addAttribute("todos", data.get("todos"));
        return "admin/overview";
    }
}
