package com.bjfu.senzhi.exception;

/**
 * 业务异常：用于「可预期的失败」（账号密码不匹配、无权限、状态冲突等）。
 * 与 RuntimeException 区分，避免把业务失败当成系统故障打整页堆栈。
 */
public class BizException extends RuntimeException {

    private static final long serialVersionUID = 1L;
    private final int code;

    public BizException(String message) {
        this(500, message);
    }

    public BizException(int code, String message) {
        super(message);
        this.code = code;
    }

    public int getCode() {
        return code;
    }
}
