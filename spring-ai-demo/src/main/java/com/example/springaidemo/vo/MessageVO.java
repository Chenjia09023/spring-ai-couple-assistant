package com.example.springaidemo.vo;

import com.example.springaidemo.entity.ChatMessage;
import lombok.Data;

/** 消息视图对象：只暴露前端需要的字段，隔离数据库实体 */
@Data
public class MessageVO {

    /** 消息方：user / assistant */
    private String role;

    /** 消息内容 */
    private String content;

    public MessageVO(ChatMessage message) {
        this.role = message.getRole().getValue();
        this.content = message.getContent();
    }
}
