package com.bjfu.senzhi.controller.admin;

import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.RoleFuncMapper;
import com.bjfu.senzhi.service.RoleService;
import com.bjfu.senzhi.util.CurrentUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.*;

/** RBAC 五表演示入口：身份 ↔ 权限（sys_role_func / sys_func）。 */
@Controller
public class AdminRoleFuncController {

    @Autowired private RoleFuncMapper mapper;
    @Autowired private RoleService roles;

    private Long actor() {
        Long id = CurrentUser.id();
        if (id == null || id < 1) throw new BizException(401, "请先登录");
        return id;
    }

    private void requireGrant() {
        Long id = actor();
        if (!roles.hasFunc(id, "ROLE_GRANT")) throw new BizException(403, "没有角色授权权限");
    }

    private String csrf(HttpServletRequest r) {
        javax.servlet.http.HttpSession s = r.getSession();
        synchronized (s) {
            Object v = s.getAttribute("m9RoleFuncCsrf");
            if (v == null) { v = UUID.randomUUID().toString(); s.setAttribute("m9RoleFuncCsrf", v); }
            return v.toString();
        }
    }

    private void verify(HttpServletRequest r, String token) {
        Object v = r.getSession().getAttribute("m9RoleFuncCsrf");
        if (v == null || token == null || !v.toString().equals(token)) throw new BizException(403, "页面已失效，请刷新");
    }

    @GetMapping("/admin/role/func/list")
    public String list(HttpServletRequest request, Model model) {
        requireGrant();
        model.addAttribute("roles", mapper.listRolesWithCount());
        model.addAttribute("csrfToken", csrf(request));
        return "admin/role_func_list";
    }

    @GetMapping("/admin/role/{id}/func")
    public String edit(@PathVariable("id") Long roleId, HttpServletRequest request, Model model) {
        requireGrant();
        Map<String, Object> role = null;
        for (Map<String, Object> row : mapper.listRolesWithCount()) {
            if (String.valueOf(roleId).equals(String.valueOf(row.get("id")))) { role = row; break; }
        }
        if (role == null) throw new BizException(404, "身份不存在");
        List<Long> granted = new ArrayList<Long>();
        for (Map<String, Object> row : mapper.listRoleFuncs(roleId)) {
            granted.add(Long.valueOf(String.valueOf(row.get("id"))));
        }
        List<Map<String, Object>> funcs = mapper.listFuncs();
        for (Map<String, Object> f : funcs) {
            f.put("granted", granted.contains(Long.valueOf(String.valueOf(f.get("id")))));
        }
        model.addAttribute("role", role);
        model.addAttribute("funcs", funcs);
        model.addAttribute("csrfToken", csrf(request));
        return "admin/role_func_edit";
    }

    @PostMapping("/admin/role/{id}/func")
    public String save(@PathVariable("id") Long roleId,
                       @RequestParam(value = "funcIds", required = false) List<Long> funcIds,
                       @RequestParam(value = "csrfToken", required = false) String token,
                       HttpServletRequest request) {
        requireGrant();
        verify(request, token);
        Long roleIdFinal = roleId;
        Map<String, Object> target = null;
        for (Map<String, Object> row : mapper.listRolesWithCount()) {
            if (String.valueOf(roleIdFinal).equals(String.valueOf(row.get("id")))) { target = row; break; }
        }
        if (target == null) throw new BizException(404, "身份不存在");
        if ("1".equals(String.valueOf(target.get("isSuper")))) {
            throw new BizException(409, "超级管理员拥有全部权限，不能单独配置");
        }
        mapper.deleteByRole(roleIdFinal);
        if (funcIds != null) {
            Set<Long> unique = new LinkedHashSet<Long>(funcIds);
            for (Long funcId : unique) {
                if (funcId != null && funcId > 0) mapper.insert(roleIdFinal, funcId);
            }
        }
        return "redirect:/admin/role/func/list?ok=1";
    }

    @ExceptionHandler(BizException.class)
    public String error(BizException e, Model model) {
        model.addAttribute("code", e.getCode());
        model.addAttribute("message", e.getMessage());
        return "error";
    }
}
