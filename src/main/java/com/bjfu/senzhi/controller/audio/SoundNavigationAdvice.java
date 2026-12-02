package com.bjfu.senzhi.controller.audio;

import com.bjfu.senzhi.controller.LoginController;
import com.bjfu.senzhi.controller.frontend.LayoutPreviewController;
import com.bjfu.senzhi.service.RoleService;
import com.bjfu.senzhi.util.CurrentUser;
import javax.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** 只为已有工作台和移动预览提供知音入口，不修改公共权限类或伪造角色。 */
@ControllerAdvice(assignableTypes = {LoginController.class, LayoutPreviewController.class})
public class SoundNavigationAdvice {
    private final RoleService roles;
    @Autowired public SoundNavigationAdvice(RoleService roles) { this.roles = roles; }
    @ModelAttribute
    public void exposeEntry(HttpServletRequest request) {
        // request属性可供JSP读取，也不会被Spring追加到登录/退出的redirect链接。
        request.setAttribute("soundEntryAllowed", CurrentUser.id() != null && roles.hasFunc(CurrentUser.id(), "IDENTIFY"));
    }
}
