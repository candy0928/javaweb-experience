package com.bjfu.senzhi.controller.species;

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

/** 物种模块请求辅助（登录人/CSRF/ID 解析/统一错误页），模式与 CommunityRequest 一致。 */
final class SpeciesRequest {
    private static final String CSRF_KEY = "m4SpeciesCsrf";

    private SpeciesRequest() {
    }

    /** 登录人 ID；未登录抛 401（写操作与"我的收藏"用） */
    static Long actor() {
        Long id = CurrentUser.id();
        if (id == null || id <= 0) throw new BizException(401, "请先登录");
        return id;
    }

    /** 登录人 ID；游客返回 null（公开页展示"是否收藏/是否可操作"用，不抛异常） */
    static Long viewer() {
        Long id = CurrentUser.id();
        return (id == null || id <= 0) ? null : id;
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
        throw new BizException(422, "无效的物种 ID");
    }

    static Long parseOptionalId(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        return parseId(value);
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
