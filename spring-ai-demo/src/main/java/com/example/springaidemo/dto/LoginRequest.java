package com.example.springaidemo.dto;

/**
 * 登录请求体：{"username":"admin","password":"09023"}
 * record 不可变、代码短，Jackson 能直接反序列化。
 */
public record LoginRequest(String username, String password) {
}
