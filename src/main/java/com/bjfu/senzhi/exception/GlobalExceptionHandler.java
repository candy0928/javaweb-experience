package com.bjfu.senzhi.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.ModelAndView;

import javax.servlet.http.HttpServletRequest;

/**
 * 全局异常处理：页面请求统一渲染 error.jsp，不把堆栈吐给用户。
 * 接口层（/api/**）后续由成员1 扩展为统一 JSON 错误体，见 docs/05。
 */
@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BizException.class)
    public Object handleBiz(BizException e, HttpServletRequest request) {
        log.info("业务异常 uri={} code={} msg={}", request.getRequestURI(), e.getCode(), e.getMessage());
        int code = (e.getCode() >= 400 && e.getCode() < 600) ? e.getCode() : 400;
        if (isApiRequest(request)) {
            // 接口 / fetch 提交：统一 JSON，保留真实状态码
            return json(HttpStatus.valueOf(code), e.getMessage());
        }
        ModelAndView mv = errorView(e.getCode(), e.getMessage());
        mv.setStatus(HttpStatus.valueOf(code));
        return mv;
    }

    /** 简单转义：JSON 错误体里的双引号与反斜杠 */
    private String jsonSafe(String text) {
        if (text == null) {
            return "操作未完成";
        }
        return text.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    /**
     * 上传超限：页面返回 413 页面，接口返回 413 JSON。
     * 必须真正设置 HTTP 状态码，否则前端/前端拦截器拿到的仍是 200。
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public Object handleUploadTooLarge(MaxUploadSizeExceededException e, HttpServletRequest request) {
        String uri = request.getRequestURI();
        log.info("上传超限 uri={} msg={}", uri, e.getMessage());
        String message = "文件不能超过 20MB，请压缩或换一张图片";
        if (uri != null && uri.contains("/api/")) {
            return json(HttpStatus.PAYLOAD_TOO_LARGE, message);
        }
        ModelAndView mv = errorView(413, message);
        mv.setStatus(HttpStatus.PAYLOAD_TOO_LARGE);
        return mv;
    }

    /**
     * 请求参数格式错误（如 pageNum=abc、缺少必填参数、JSON 解析失败）→ 400。
     * 这类是调用方错误，不能报"系统忙"500，也不能返回 200。
     */
    @ExceptionHandler({MethodArgumentTypeMismatchException.class,
            TypeMismatchException.class,
            MissingServletRequestParameterException.class,
            HttpMessageNotReadableException.class})
    public Object handleBadRequest(Exception e, HttpServletRequest request) {
        log.info("请求参数错误 uri={} type={} msg={}",
                request.getRequestURI(), e.getClass().getSimpleName(), e.getMessage());
        String message = "请求参数格式不正确，请检查输入";
        if (isApiRequest(request)) {
            return json(HttpStatus.BAD_REQUEST, message);
        }
        ModelAndView mv = errorView(400, message);
        mv.setStatus(HttpStatus.BAD_REQUEST);
        return mv;
    }

    @ExceptionHandler(Exception.class)
    public Object handleAll(Exception e, HttpServletRequest request) {
        log.error("系统异常 uri=" + request.getRequestURI(), e);
        String message = "系统忙，请稍后重试";
        if (isApiRequest(request)) {
            return json(HttpStatus.INTERNAL_SERVER_ERROR, message);
        }
        ModelAndView mv = errorView(500, message);
        mv.setStatus(HttpStatus.INTERNAL_SERVER_ERROR);
        return mv;
    }

    /** 接口请求返回 JSON，页面请求返回错误页 */
    /** 统一 JSON 错误体：必须带 UTF-8，否则中文变成问号 */
    private ResponseEntity<String> json(HttpStatus status, String message) {
        String body = "{\"code\":" + status.value()
                + ",\"message\":\"" + jsonSafe(message) + "\"}";
        return ResponseEntity.status(status)
                .contentType(MediaType.valueOf("application/json;charset=UTF-8"))
                .body(body);
    }

    private boolean isApiRequest(HttpServletRequest request) {
        String uri = request.getRequestURI();
        if (uri != null && (uri.contains("/api/") || uri.endsWith("/api"))) {
            return true;
        }
        // 弹窗/列表组件用 fetch 提交时带这个头，同样应返回 JSON 而不是错误页
        return "XMLHttpRequest".equalsIgnoreCase(request.getHeader("X-Requested-With"));
    }

    private ModelAndView errorView(int code, String message) {
        ModelAndView mv = new ModelAndView("error");
        mv.addObject("code", code);
        mv.addObject("message", message);
        return mv;
    }
}
