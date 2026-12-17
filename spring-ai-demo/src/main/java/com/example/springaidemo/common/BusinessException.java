package com.example.springaidemo.common;

/**
 * 业务异常：能预期的失败（文件不合法、AI 处理失败等）。
 * GlobalExceptionHandler 会把它转成统一的 Result 响应，不会漏出堆栈。
 */
public class BusinessException extends RuntimeException {

    private final int code;

    public BusinessException(String message) {
        this(400, message);
    }

    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }

    public int getCode() {
        return code;
    }
}
