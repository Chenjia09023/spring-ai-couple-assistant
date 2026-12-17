package com.example.springaidemo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.example.springaidemo.enums.MessageRole;
import com.example.springaidemo.enums.SessionType;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 会话消息实体，对应数据库 t_chat_message 表。
 *
 * 一条消息属于某个会话（sessionId），并区分是谁发的（role：user / assistant）。
 * 用 @Data 类而非 record，是为了让 MyBatis-Plus 能回填自增主键。
 */
@Data
@TableName("t_chat_message")
public class ChatMessage {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属会话 id */
    private Long sessionId;

    /** 业务类型，与所属会话一致 */
    private SessionType type;

    /** 消息方：user / assistant */
    private MessageRole role;

    /** 消息内容 */
    private String content;

    private LocalDateTime createdAt;
}
