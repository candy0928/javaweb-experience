package com.bjfu.senzhi.exception;

/**
 * 业务异常：用于「可预期的失败」（账号密码不匹配、无权限、状态冲突等）。
 * 与 RuntimeException 区分，避免把业务失败当成系统故障打整页堆栈。
 */
public class BizException extends RuntimeException {
	//序列化版本号
    private static final long serialVersionUID = 1L;
    private final int code;

    public BizException(String message) {
        this(500, message);
    }
//完整构造器：传入自定义错误码 + 提示信息；`super(message)` 调用父类 `RuntimeException`，把异常消息存进去。
    public BizException(int code, String message) {
        super(message);
        this.code = code;
    }
//getter，后面全局异常处理器可以拿到这个 `code`，返回给前端。
    public int getCode() {
        return code;
    }
}
