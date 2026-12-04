package com.bjfu.senzhi.controller.community;

import com.bjfu.senzhi.dto.Result;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.util.CurrentUser;
import org.springframework.http.ResponseEntity;
import org.springframework.web.servlet.ModelAndView;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.net.URI;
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

    static void verifyBatchCsrf(HttpServletRequest request) {
        actor();
        if (!"XMLHttpRequest".equals(request.getHeader("X-Requested-With")) || !isBatchSameOrigin(request)) {
            throw new BizException(403, "页面已失效，请刷新重试");
        }
    }

    private static boolean isBatchSameOrigin(HttpServletRequest request) {
        String origin = request.getHeader("Origin");
        String source = origin != null ? origin : request.getHeader("Referer");
        if (source == null) return false;
        URI uri;
        try {
            uri = URI.create(source);
        } catch (IllegalArgumentException e) {
            return false;
        }
        if (uri.getHost() == null || uri.getRawUserInfo() != null || uri.getRawFragment() != null
                || (origin != null && (!uri.getRawPath().isEmpty() || uri.getRawQuery() != null))) {
            return false;
        }

        String scheme = request.isSecure() ? "https" : "http";
        String host = unbracket(request.getServerName());
        String localAddress = unbracket(request.getLocalAddr());
        String localName = unbracket(request.getLocalName());
        int port = request.getLocalPort();
        // 以连接器本地地址、名称和端口限定 Host，拒绝任意转发头或外部主机名。
        boolean trustedHost = host.equalsIgnoreCase(localAddress) || host.equalsIgnoreCase(localName)
                || ("localhost".equalsIgnoreCase(host) && ("127.0.0.1".equals(localAddress)
                || "::1".equals(localAddress) || "0:0:0:0:0:0:0:1".equals(localAddress)));
        int sourcePort = uri.getPort() == -1 ? ("https".equals(scheme) ? 443 : 80) : uri.getPort();
        return trustedHost && port > 0 && port == request.getServerPort()
                && scheme.equalsIgnoreCase(uri.getScheme())
                && host.equalsIgnoreCase(unbracket(uri.getHost())) && port == sourcePort;
    }

    private static String unbracket(String host) {
        if (host == null) return "";
        return host.startsWith("[") && host.endsWith("]") ? host.substring(1, host.length() - 1) : host;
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
        String path = request.getRequestURI().split(";", 2)[0];
        if (path.startsWith(request.getContextPath() + "/api/")
                || path.equals(request.getContextPath() + "/community/post/batchDelete")) {
            return ResponseEntity.status(e.getCode()).body(Result.fail(e.getCode(), e.getMessage()));
        }
        ModelAndView view = new ModelAndView("error");
        view.setStatus(org.springframework.http.HttpStatus.valueOf(e.getCode()));
        view.addObject("code", e.getCode());
        view.addObject("message", e.getMessage());
        return view;
    }
}
