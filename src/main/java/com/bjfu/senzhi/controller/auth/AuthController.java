package com.bjfu.senzhi.controller.auth;

import com.bjfu.senzhi.dto.Result;
import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 登录 / 注册弹窗的数据接口。
 *
 * <p>页面用 {@code auth-dialog.js} 以 fetch 方式提交，成功返回新账号信息，
 * 失败返回中文原因（{@link BizException} 由全局异常处理器转成 JSON）。</p>
 */
@Controller
@RequestMapping("/auth")
public class AuthController {

    @Autowired
    private UserService userService;

    /** 注册（弹窗表单 AJAX 提交） */
    @PostMapping("/register")
    @ResponseBody
    public Result<Map<String, Object>> register(
            @RequestParam(value = "account", required = false) String account,
            @RequestParam(value = "realName", required = false) String realName,
            @RequestParam(value = "email", required = false) String email,
            @RequestParam(value = "password", required = false) String password,
            @RequestParam(value = "confirmPassword", required = false) String confirmPassword,
            @RequestParam(value = "securityQuestion", required = false) String securityQuestion,
            @RequestParam(value = "securityAnswer", required = false) String securityAnswer) {

        SysUser user = userService.register(account, realName, email,
                password, confirmPassword, securityQuestion, securityAnswer);

        Map<String, Object> data = new LinkedHashMap<String, Object>();
        data.put("id", user.getId());
        data.put("account", user.getAccount());
        data.put("realName", user.getRealName());
        return Result.ok(data);
    }

    /** 找回密码页 */
    @GetMapping("/forgot")
    public String forgotPage() {
        return "auth/forgot";
    }

    /** 通过密保答案重置密码 */
    @PostMapping("/forgot")
    public String resetPassword(@RequestParam(value = "account", required = false) String account,
                                @RequestParam(value = "answer", required = false) String answer,
                                @RequestParam(value = "newPassword", required = false) String newPassword,
                                @RequestParam(value = "confirmPassword", required = false) String confirmPassword,
                                Model model) {
        try {
            userService.resetPasswordBySecurity(account, answer, newPassword, confirmPassword);
            return "redirect:/login?reset=1";
        } catch (BizException e) {
            model.addAttribute("errMsg", e.getMessage());
            model.addAttribute("account", account);
            return "auth/forgot";
        }
    }

    /** 账号是否可用（注册表单失焦校验） */
    @GetMapping("/check-account")
    @ResponseBody
    public Result<Boolean> checkAccount(@RequestParam("account") String account) {
        if (account == null || !account.trim().matches("^[A-Za-z0-9_]{4,20}$")) {
            return Result.ok(Boolean.FALSE);
        }
        // true = 可用；false = 已被注册
        return Result.ok(!userService.existsByAccount(account.trim()));
    }
}
