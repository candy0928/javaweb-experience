package com.bjfu.senzhi.dto;

import java.io.Serializable;

/**
 * 统一响应体：{ "code": 0, "message": "ok", "data": ... }
 *
 * <p>页面层（JSP）不依赖它；接口层（@ResponseBody）统一返回本对象。
 * 与 docs/05-接口契约 完全一致，禁止各模块自定义字段名。</p>
 */
public class Result<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 0=成功；401/403/404/409/422/500 见接口契约 */
    private int code;
    private String message;
    private T data;

    public Result() {
    }

    public Result(int code, String message, T data) {
        this.code = code;
        this.message = message;
        this.data = data;
    }

    public static <T> Result<T> ok(T data) {
        return new Result<T>(0, "ok", data);
    }

    public static <T> Result<T> ok() {
        return new Result<T>(0, "ok", null);
    }

    public static <T> Result<T> fail(int code, String message) {
        return new Result<T>(code, message, null);
    }

    public int getCode() {
        return code;
    }

    public void setCode(int code) {
        this.code = code;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public T getData() {
        return data;
    }

    public void setData(T data) {
        this.data = data;
    }
}
