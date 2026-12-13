package com.bjfu.senzhi.controller;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.dto.UserRow;
import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.service.RoleService;
import com.bjfu.senzhi.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import javax.servlet.http.HttpServletRequest;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 管理员账号列表 —— 用来验证「未登录访问 → 被拦截」这条验收标准。
 *
 * <p>本页演示 MyBatis LIMIT 分页 + 统一 PageQuery/PageResult 的用法，
 * 后面 8 个模块的分页一律照抄这个写法，禁止各写一套。
 * 复选 / 全选 / 批量删除 由成员3 的统一列表组件接入（P3）。</p>
 */
@Controller
@RequestMapping("/admin/user")
public class AdminUserController {

    @Autowired
    private UserService userService;

    @Autowired
    private RoleService roleService;

    @RequestMapping(value = "/list", method = RequestMethod.GET)
    public String list(@RequestParam(value = "pageNum", required = false, defaultValue = "1") int pageNum,
                       @RequestParam(value = "pageSize", required = false, defaultValue = "10") int pageSize,
                       @RequestParam(value = "keyword", required = false) String keyword,
                       @RequestParam(value = "status", required = false) String status,
                       Model model,
                       HttpServletRequest request) {
        requireFunc(request, "USER_ADMIN");
        PageQuery query = new PageQuery(pageNum, pageSize);
        PageResult<UserRow> page = userService.page(query, keyword, status);
        model.addAttribute("keyword", keyword);
        model.addAttribute("status", status);
        model.addAttribute("statusOptions", com.bjfu.senzhi.util.StatusDict.options(com.bjfu.senzhi.util.StatusDict.USER));

        // 供成员3 的公共分页组件拼接链接：保证翻页/切换每页条数时不丢筛选条件
        java.util.Map<String, String> listFilters = new java.util.LinkedHashMap<String, String>();
        if (keyword != null && !keyword.trim().isEmpty()) {
            listFilters.put("keyword", keyword.trim());
        }
        if (status != null && !status.trim().isEmpty()) {
            listFilters.put("status", status.trim());
        }
        model.addAttribute("listFilters", listFilters);
        model.addAttribute("page", page);
        // 每页条数选项放 model，避免在 JSP 里写 EL 列表字面量（部分容器/校验器不支持）
        model.addAttribute("pageSizes", java.util.Arrays.asList(10, 20, 50, 100));
        return "admin/user_list";
    }


    /** 取当前登录人；拿不到就 401 */
    private SysUser operator(HttpServletRequest request) {
        Object value = request.getAttribute("loginUser");
        if (!(value instanceof SysUser)) {
            throw new BizException(401, "请先登录");
        }
        return (SysUser) value;
    }

    /** L2 权限校验：必须拥有指定功能权限码 */
    private SysUser requireFunc(HttpServletRequest request, String permCode) {
        SysUser current = operator(request);
        if (!roleService.hasFunc(current.getId(), permCode)) {
            throw new BizException(403, "没有权限执行该操作（缺少 " + permCode + "）");
        }
        return current;
    }


    /** 非超管不得调整超管账号（角色或状态） */
    private void requireTargetNotSuper(SysUser operator, Long targetId) {
        if (roleService.hasRole(targetId, "SUPER_ADMIN")
                && !roleService.hasRole(operator.getId(), "SUPER_ADMIN")) {
            throw new BizException(403, "只有超级管理员可以操作超级管理员账号");
        }
    }

    /** 角色授权页面：显示用户当前角色 + 全部可选角色 */
    //上面的类路径和这的方法路径拼起来
    @RequestMapping(value = "/role", method = RequestMethod.GET)
    public String rolePage(@RequestParam("id") Long id, Model model, HttpServletRequest request) {
        SysUser current = requireFunc(request, "ROLE_GRANT");
        if (current.getId().equals(id)) {
            throw new BizException(403, "不能修改自己的角色");
        }
        requireTargetNotSuper(current, id);
        com.bjfu.senzhi.entity.SysUser user = userService.getById(id);
        if (user == null) {
            throw new BizException(404, "用户不存在");
        }
        model.addAttribute("target", user);
        boolean superOperator = roleService.hasRole(current.getId(), "SUPER_ADMIN");
        model.addAttribute("roleOptions", roleService.allRoles(superOperator));
        model.addAttribute("superOperator", superOperator);
        model.addAttribute("currentRoles", roleService.rolesOf(id));
        return "admin/user_role";
    }

    /** 角色授权保存：勾选的 grant，取消勾选的 revoke */
    @RequestMapping(value = "/role", method = RequestMethod.POST)
    public String saveRole(@RequestParam("id") Long id,
                           @RequestParam(value = "roleCodes", required = false) List<String> roleCodes,
                           HttpServletRequest request,
                           RedirectAttributes ra) {
        SysUser current = requireFunc(request, "ROLE_GRANT");
        Long operatorId = current.getId();
        if (operatorId.equals(id)) {
            throw new BizException(403, "不能修改自己的角色");
        }
        requireTargetNotSuper(current, id);
        try {
            Set<String> currentRoles = roleService.rolesOf(id);
            Set<String> target = (roleCodes == null) ? new HashSet<String>() : new HashSet<String>(roleCodes);
            boolean superOperator = roleService.hasRole(operatorId, "SUPER_ADMIN");
            if (!superOperator && target.contains("SUPER_ADMIN")) {
                throw new BizException(403, "只有超级管理员可以授予超级管理员身份");
            }

            int granted = 0;
            int revoked = 0;
            for (String code : target) {
                if (!currentRoles.contains(code)) {
                    roleService.grant(id, code, operatorId);
                    granted++;
                }
            }
            for (String code : currentRoles) {
                if (!target.contains(code)) {
                    roleService.revoke(id, code, operatorId, "管理员在授权页调整角色");
                    revoked++;
                }
            }
            ra.addFlashAttribute("okMsg", "授权完成：新增 " + granted + " 个，撤销 " + revoked + " 个");
        } catch (BizException e) {
            ra.addFlashAttribute("errMsg", e.getMessage());
        }
        return "redirect:/admin/user/list";
    }

    /** 批量启用/禁用（JSON，供账号列表的批量按钮调用） */
    @RequestMapping(value = "/batchStatus", method = RequestMethod.POST)
    @org.springframework.web.bind.annotation.ResponseBody
    public com.bjfu.senzhi.dto.Result<com.bjfu.senzhi.dto.DeleteResult> batchStatus(
            @RequestParam(value = "ids[]", required = false) List<Long> ids,
            @RequestParam("status") String status,
            HttpServletRequest request) {
        SysUser current = requireFunc(request, "USER_ADMIN");
        if (ids == null || ids.isEmpty()) {
            throw new BizException(422, "请选择要操作的账号");
        }
        if (ids.size() > 200) {
            throw new BizException(422, "一次最多操作 200 个账号");
        }
        if (!"ENABLED".equals(status) && !"DISABLED".equals(status)) {
            throw new BizException(422, "状态只能为 ENABLED 或 DISABLED");
        }
        com.bjfu.senzhi.dto.DeleteResult result = com.bjfu.senzhi.dto.DeleteResult.empty();
        for (Long id : ids) {
            try {
                requireTargetNotSuper(current, id);
                if (current.getId().equals(id)) {
                    result.fail(id, "不能禁用自己");
                    continue;
                }
                userService.updateStatus(id, status, current.getId());
                result.ok();
            } catch (BizException e) {
                result.fail(id, e.getMessage());
            }
        }
        return com.bjfu.senzhi.dto.Result.ok(result);
    }

    /**
     * 禁用 / 启用账号（POST 写入，禁止用 GET）。
     * 成功后重定向回列表，用 flash 属性带提示，避免刷新重复提交。
     */
    @RequestMapping(value = "/status", method = RequestMethod.POST)
    public String updateStatus(@RequestParam("id") Long id,
                               @RequestParam("status") String status,
                               HttpServletRequest request,
                               RedirectAttributes ra) {
        SysUser current = requireFunc(request, "USER_ADMIN");
        Long operatorId = current.getId();
        requireTargetNotSuper(current, id);
        try {
            userService.updateStatus(id, status, operatorId);
            ra.addFlashAttribute("okMsg", "DISABLED".equals(status)
                    ? "已禁用账号 " + id + "，该账号下一次请求即失效"
                    : "已启用账号 " + id);
        } catch (BizException e) {
            ra.addFlashAttribute("errMsg", e.getMessage());
        }
        return "redirect:/admin/user/list";
    }
}
