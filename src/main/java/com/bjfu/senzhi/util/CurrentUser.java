package com.bjfu.senzhi.util;

import com.bjfu.senzhi.entity.SysUser;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

/**
 * 从当前请求里取登录人（Service 层用，避免把 request 一路传下来）。
 *
 * <p>取不到（例如在非 Web 线程、单元测试里调用）时返回 null，
 * 调用方必须做空值兜底，<b>绝不能信任前端传来的 operatorId</b>。</p>
 */
public final class CurrentUser {

    private CurrentUser() {
    }

    public static SysUser get() {
        RequestAttributes attrs = RequestContextHolder.getRequestAttributes();
        if (!(attrs instanceof ServletRequestAttributes)) {
            return null;
        }
        HttpServletRequest request = ((ServletRequestAttributes) attrs).getRequest();
        Object fromRequest = request.getAttribute("loginUser");
        if (fromRequest instanceof SysUser) {
            return (SysUser) fromRequest;
        }
        HttpSession session = request.getSession(false);
        Object fromSession = (session == null) ? null : session.getAttribute("loginUser");
        return (fromSession instanceof SysUser) ? (SysUser) fromSession : null;
    }

    public static Long id() {
        SysUser user = get();
        return (user == null) ? null : user.getId();
    }

    public static String clientIp() {
        RequestAttributes attrs = RequestContextHolder.getRequestAttributes();
        if (!(attrs instanceof ServletRequestAttributes)) {
            return null;
        }
        return ((ServletRequestAttributes) attrs).getRequest().getRemoteAddr();
    }
}
