package com.bjfu.senzhi.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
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
        log.info("业务异常 uri={} msg={}", request.getRequestURI(), e.getMessage());
        return errorView(e.getCode(), e.getMessage());
    }

    /** 上传超限：明确告诉用户上限是 20MB，而不是"系统忙" */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ModelAndView handleUploadTooLarge(MaxUploadSizeExceededException e, HttpServletRequest request) {
        log.info("上传超限 uri={} msg={}", request.getRequestURI(), e.getMessage());
        return errorView(413, "文件不能超过 20MB，请压缩或换一张图片");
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
