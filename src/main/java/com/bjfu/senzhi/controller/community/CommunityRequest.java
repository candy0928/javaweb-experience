package com.bjfu.senzhi.controller.community;

import com.bjfu.senzhi.dto.Result;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.util.CurrentUser;
import org.springframework.http.ResponseEntity;
import org.springframework.web.servlet.ModelAndView;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.UUID;

final class CommunityRequest {
    private static final String CSRF_KEY = "m6PostCsrf";

    private CommunityRequest() {
    }

    static Long actor() {
        Long id = CurrentUser.id();
        if (id == null || id <= 0) throw new BizException(401, "请先登录");
        return id;
    }

    static String csrf(HttpServletRequest request) {
        HttpSession session = request.getSession();
        synchronized (session) {
            String token = (String) session.getAttribute(CSRF_KEY);
            if (token == null) {
                token = UUID.randomUUID().toString();
                session.setAttribute(CSRF_KEY, token);
            }
            return token;
        }
    }

    static void verifyCsrf(HttpServletRequest request) {
        actor();
        HttpSession session = request.getSession(false);
        Object expected = session == null ? null : session.getAttribute(CSRF_KEY);
        String supplied = request.getHeader("X-CSRF-Token");
        if (supplied == null) supplied = request.getParameter("csrfToken");
        if (!(expected instanceof String) || supplied == null || supplied.length() != 36
                || !MessageDigest.isEqual(((String) expected).getBytes(StandardCharsets.UTF_8),
                supplied.getBytes(StandardCharsets.UTF_8))) {
            throw new BizException(403, "页面已失效，请刷新重试");
        }
    }

    static Long parseId(String value) {
        try {
            Long id = Long.valueOf(value);
            if (id > 0) return id;
        } catch (NumberFormatException e) {
            // 统一处理路径和表单中的非法 ID。
        }
        throw new BizException(422, "无效的帖子 ID");
    }

    static Object error(BizException e, HttpServletRequest request) {
        if (request.getRequestURI().startsWith(request.getContextPath() + "/api/")) {
            return ResponseEntity.status(e.getCode()).body(Result.fail(e.getCode(), e.getMessage()));
        }
        ModelAndView view = new ModelAndView("error");
        view.setStatus(org.springframework.http.HttpStatus.valueOf(e.getCode()));
        view.addObject("code", e.getCode());
        view.addObject("message", e.getMessage());
        return view;
    }
}
