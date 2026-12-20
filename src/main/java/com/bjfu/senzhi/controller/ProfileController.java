package com.bjfu.senzhi.controller;

import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.service.UserService;
import com.bjfu.senzhi.util.CurrentUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import javax.servlet.http.HttpSession;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * 个人中心（本人视角）。
 *
 * <p>改密码规则：校验原密码 → 新密码 6-32 位且含字母与数字 → 不能与原密码相同。
 * 改密码成功后不强制退出（session 里存的是用户对象，不含口令）。</p>
 */
@Controller
public class ProfileController {

    @Autowired
    private UserService userService;

    @Autowired
    private UserService profileUserService;

    @GetMapping("/profile")
    public String profile(Model model) {
        SysUser me = requireLogin();
        model.addAttribute("me", me);
        model.addAttribute("roleNames", profileUserService.roleNamesOf(me.getId()));
        return "profile/index";
    }
    //修改姓名/邮箱/手机
    @PostMapping("/profile/info")
    public String updateInfo(@RequestParam("realName") String realName,
                             @RequestParam(value = "email", required = false) String email,
                             @RequestParam(value = "phone", required = false) String phone,
                             @RequestParam(value = "shell", required = false) String shell,
                             HttpSession session, RedirectAttributes ra) {
        SysUser me = requireLogin();
        try {
        	//校验
            profileUserService.updateProfile(me.getId(), realName, email, phone);
            // 同步会话里的用户对象，右上角姓名立即刷新
            SysUser fresh = userService.getById(me.getId());
            if (fresh != null) {
                session.setAttribute("loginUser", fresh);
            }
            ra.addFlashAttribute("okMsg", "基本信息已保存");
        } catch (BizException e) {
            ra.addFlashAttribute("errMsg", e.getMessage());
        }
        return "redirect:/profile" + ("workbench".equals(shell) ? "?shell=workbench" : "");
    }

    @PostMapping("/profile/password")
    public String changePassword(@RequestParam("oldPassword") String oldPassword,
                                 @RequestParam("newPassword") String newPassword,
                                 @RequestParam("confirmPassword") String confirmPassword,
                                 RedirectAttributes ra) {
        SysUser me = requireLogin();
        if (!newPassword.equals(confirmPassword)) {
            ra.addFlashAttribute("errMsg", "两次输入的新密码不一致");
            return "redirect:/profile";
        }
        try {
            userService.changePassword(me.getId(), oldPassword, newPassword);
            ra.addFlashAttribute("okMsg", "密码已修改，下次登录请使用新密码");
        } catch (BizException e) {
            ra.addFlashAttribute("errMsg", e.getMessage());
        }
        return "redirect:/profile";
    }

    private SysUser requireLogin() {
        SysUser me = CurrentUser.get();
        if (me == null) {
            throw new BizException(401, "登录已失效，请重新登录");
        }
        return me;
    }
}
