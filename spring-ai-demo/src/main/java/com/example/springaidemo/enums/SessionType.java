package com.example.springaidemo.enums;

/**
 * 会话类型：对应应用中心的功能。
 * 如需调整类型，只改这里即可（数据库字段是 VARCHAR，无需改表结构）。
 */
public enum SessionType {
    CHAT("AI聊天"),
    GAME("求生欲大考验"),
    ACTIVITY("约会方案助手"),
    KNOWLEDGE("资料问答");

    private final String label;

    SessionType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
