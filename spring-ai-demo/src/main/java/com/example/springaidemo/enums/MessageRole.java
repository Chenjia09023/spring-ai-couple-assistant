package com.example.springaidemo.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;

/** 消息方：用户 or 助手 */
public enum MessageRole {
    USER("user"),
    ASSISTANT("assistant");

    /** @EnumValue 告诉 MyBatis-Plus：数据库里存这个小写的 value，而不是枚举名 USER/ASSISTANT */
    @EnumValue
    private final String value;

    MessageRole(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    /** 兼容前端传大小写，非法值返回 null 由 Service 抛 400 */
    public static MessageRole from(String text) {
        if (text == null) return null;
        for (MessageRole role : values()) {
            if (role.value.equalsIgnoreCase(text) || role.name().equalsIgnoreCase(text)) {
                return role;
            }
        }
        return null;
    }
}
