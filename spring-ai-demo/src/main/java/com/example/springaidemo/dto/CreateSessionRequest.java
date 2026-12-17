package com.example.springaidemo.dto;

import com.example.springaidemo.enums.SessionType;

/** 新建会话请求体 */
public record CreateSessionRequest(String title, SessionType type) {}
