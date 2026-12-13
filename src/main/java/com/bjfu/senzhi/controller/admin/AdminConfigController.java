package com.bjfu.senzhi.controller.admin;

import com.bjfu.senzhi.entity.ApiConfig;
import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.service.ApiConfigService;
import com.bjfu.senzhi.service.RoleService;
import com.bjfu.senzhi.util.CurrentUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import javax.servlet.http.HttpServletRequest;
import java.util.List;

/**
 * 接口配置（任务书 8(1)）。
 *
 * <p>管理外部识别接口的地址、调用模式（模拟/远程）与启用状态。
 * 密钥只允许写入，任何页面与接口都不回传明文。</p>
 */
@Controller
public class AdminConfigController {

    private static final String PERM_CONFIG = "CONFIG";//只有拥有这个权限才能进来
    private static final int PAGE_SIZE = 20;
    //注入的两个服务
    @Autowired
    private ApiConfigService apiConfigService;

    @Autowired
    private RoleService roleService;

    @GetMapping("/admin/config")
    public String list(@RequestParam(value = "keyword", required = false) String keyword,
                       @RequestParam(value = "status", required = false) String status,
                       @RequestParam(value = "pageNum", required = false, defaultValue = "1") int pageNum,
                       Model model) {
        requirePerm();//先校验登录 + 是否拥有 `CONFIG` 权限；
        String kw = blank(keyword);
        String st = blank(status);
        int total = apiConfigService.count(kw, st);
        int totalPages = total == 0 ? 1 : (total + PAGE_SIZE - 1) / PAGE_SIZE;
        int page = pageNum < 1 ? 1 : (pageNum > totalPages ? totalPages : pageNum);
        List<ApiConfig> rows = apiConfigService.page(kw, st, page, PAGE_SIZE);

        model.addAttribute("rows", rows);
        model.addAttribute("total", total);
        model.addAttribute("pageNum", page);
        model.addAttribute("totalPages", totalPages);
        model.addAttribute("keyword", kw);
        model.addAttribute("status", st);
        return "admin/config";
    }

    @GetMapping("/admin/config/edit")
    public String edit(@RequestParam(value = "id", required = false) Long id, Model model) {
        requirePerm();
        ApiConfig config = id == null ? new ApiConfig() : apiConfigService.detail(id);
        model.addAttribute("config", config);
        return "admin/config_form";
    }

    @PostMapping("/admin/config/save")
    public String save(ApiConfig form, RedirectAttributes ra) {
        SysUser me = requirePerm();
        try {
            apiConfigService.save(form, me.getId());
            ra.addFlashAttribute("okMsg", "接口配置已保存");
        } catch (BizException e) {
            ra.addFlashAttribute("errMsg", e.getMessage());
        }
        return "redirect:/admin/config";
    }

    @PostMapping("/admin/config/status")
    public String status(@RequestParam("id") Long id,
                         @RequestParam("status") String status,
                         RedirectAttributes ra) {
        SysUser me = requirePerm();
        try {
            apiConfigService.updateStatus(id, status, me.getId());
            ra.addFlashAttribute("okMsg", "ACTIVE".equals(status) ? "已启用" : "已停用");
        } catch (BizException e) {
            ra.addFlashAttribute("errMsg", e.getMessage());
        }
        return "redirect:/admin/config";
    }

    /** 权限校验：CONFIG 功能位（管理员 / 超管） */
    private SysUser requirePerm() {
        SysUser me = CurrentUser.get();
        if (me == null) {
            throw new BizException(401, "登录已失效，请重新登录");
        }
        if (!roleService.hasFunc(me.getId(), PERM_CONFIG)) {
            throw new BizException(403, "没有权限维护接口配置（缺少 " + PERM_CONFIG + "）");
        }
        return me;
    }

    private String blank(String value) {
        return value == null || value.trim().isEmpty() ? null : value.trim();
    }
}
