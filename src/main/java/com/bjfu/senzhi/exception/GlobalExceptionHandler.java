package com.bjfu.senzhi.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.http.HttpStatus;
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
    public ModelAndView handleBiz(BizException e, HttpServletRequest request) {
        log.info("业务异常 uri={} code={} msg={}", request.getRequestURI(), e.getCode(), e.getMessage());
        ModelAndView mv = errorView(e.getCode(), e.getMessage());
        if (e.getCode() >= 400 && e.getCode() < 600) {
            mv.setStatus(HttpStatus.valueOf(e.getCode()));
        }
        return mv;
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
            return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body("{\"code\":413,\"message\":\"" + message + "\"}");
        }
        ModelAndView mv = errorView(413, message);
        mv.setStatus(HttpStatus.PAYLOAD_TOO_LARGE);
        return mv;
    }

    @ExceptionHandler(Exception.class)
    public ModelAndView handleAll(Exception e, HttpServletRequest request) {
        log.error("系统异常 uri=" + request.getRequestURI(), e);
        return errorView(500, "系统忙，请稍后重试");
    }

    private ModelAndView errorView(int code, String message) {
        ModelAndView mv = new ModelAndView("error");
        mv.addObject("code", code);
        mv.addObject("message", message);
        return mv;
    }
}
