package com.example.springaidemo.dto;

import com.example.springaidemo.enums.SessionType;

/** 修改会话请求体 */
public record UpdateSessionRequest(String title, SessionType type) {}
