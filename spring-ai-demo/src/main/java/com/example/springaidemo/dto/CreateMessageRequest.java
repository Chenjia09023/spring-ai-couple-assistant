package com.example.springaidemo.dto;

/** 新增消息请求体：type 不传，由后端根据会话自动回填 */
public record CreateMessageRequest(Long sessionId, String role, String content) {}
