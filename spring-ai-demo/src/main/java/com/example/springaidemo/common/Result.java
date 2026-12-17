package com.example.springaidemo.common;

import java.time.Instant;

/**
 * 统一响应包装：所有 /api/* 接口都返回这个结构。
 *
 * <pre>
 * 成功：{ "code": 0,      "message": "ok",      "data": ..., "timestamp": ... }
 * 失败：{ "code": 404,    "message": "会话不存在: 5", "data": null, "timestamp": ... }
 * </pre>
 *
 * 用 record 是因为它不可变、代码短，Jackson 能直接序列化。
 */
public record Result<T>(int code, String message, T data, long timestamp) {

    public static <T> Result<T> ok(T data) {
        return new Result<>(0, "ok", data, Instant.now().toEpochMilli());
    }

    public static <T> Result<T> fail(int code, String message) {
        return new Result<>(code, message, null, Instant.now().toEpochMilli());
    }
}
