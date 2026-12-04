package com.bjfu.senzhi.controller.support;

import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.service.RoleService;
import com.bjfu.senzhi.service.menu.MenuItem;
import com.bjfu.senzhi.service.menu.MenuRegistry;
import com.bjfu.senzhi.util.CurrentUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * 把当前用户的权限码下发到页面，供成员3 的 L2 导航按权限显示菜单。
 *
 * <p>只影响"显示"，<b>不替代接口鉴权</b>：
 * AdminUserController 里仍然显式校验 USER_ADMIN / ROLE_GRANT，
 * 否则手输 URL 就能绕过菜单。</p>
 */
@ControllerAdvice
public class PermissionAdvice {

    /** 页面会用到的权限码，顺序即展示顺序 */
    private static final String[] CODES = {
            "USER_ADMIN", "ROLE_GRANT", "CONTENT_AUDIT", "LOG", "CONFIG",
            "TASK_MANAGE", "ACCEPT", "EXPORT", "VERIFY",
            "EXPERT_DISPATCH", "EXPERT_CLOSE"
    };

    @Autowired
    private RoleService roleService;

    @Autowired
    private MenuRegistry menuRegistry;

    @ModelAttribute("workbenchPermissions")
    public Map<String, Boolean> workbenchPermissions() {
        Map<String, Boolean> permissions = new LinkedHashMap<String, Boolean>();
        SysUser loginUser = CurrentUser.get();
        Set<String> owned = (loginUser == null)
                ? Collections.<String>emptySet()
                : roleService.allFuncs(loginUser.getId());
        boolean all = owned.contains("*");
        // "是否超管" 供页面做越权置灰：非超管不得操作超管账号
        permissions.put("SUPER_ADMIN", all);
        for (String code : CODES) {
            permissions.put(code, all || owned.contains(code));
        }
        return permissions;
    }

    /** 统一菜单：各模块入口由 MenuRegistry 登记，页面不再各自拼导航 */
    @ModelAttribute("workbenchMenus")
    public java.util.List<MenuItem> workbenchMenus() {
        return menuRegistry.menusFor(CurrentUser.get());
    }

    /**
     * 侧边栏分组顺序。
     *
     * <p>用 request 属性而不是 ModelAttribute：ModelAttribute 会把集合拼进
     * 重定向 URL（变成 /home?groupOrder=野外业务&amp;groupOrder=…），污染地址栏。</p>
     */
    @ModelAttribute
    public void groupOrder(javax.servlet.http.HttpServletRequest request) {
        request.setAttribute("groupOrder", menuRegistry.groupOrderFor(CurrentUser.get()));
    }
}
