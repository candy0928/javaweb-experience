package com.bjfu.senzhi.controller.community;

import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.servlet.HandlerExceptionResolver;
import org.springframework.web.servlet.ModelAndView;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@Component
public final class BatchDeleteMethodResolver implements HandlerExceptionResolver, Ordered {
    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }

    @Override
    public ModelAndView resolveException(HttpServletRequest request, HttpServletResponse response,
                                         Object handler, Exception exception) {
        String path = request.getRequestURI().split(";", 2)[0];
        if (!(exception instanceof HttpRequestMethodNotSupportedException)
                || !path.equals(request.getContextPath() + "/community/post/batchDelete")) {
            return null;
        }
        // 映射异常发生在进入 Controller 前，防止公共兜底误返回 500。
        response.setStatus(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
        response.setHeader("Allow", "POST");
        return new ModelAndView();
    }
}
