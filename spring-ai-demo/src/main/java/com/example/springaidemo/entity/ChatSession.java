package com.example.springaidemo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.example.springaidemo.enums.SessionType;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 会话实体，对应数据库 t_chat_session 表。
 *
 * 为什么用 @Data 类而不是 record：
 * MyBatis-Plus 插入数据后，会把数据库生成的自增 id 回填到这个对象上。
 * record 是不可变的，无法回填，所以这里必须用普通 JavaBean。
 */
@Data
@TableName("t_chat_session")
public class ChatSession {

    /** 主键自增：插入后 MyBatis-Plus 会把生成的 id 写回这个字段 */
    @TableId(type = IdType.AUTO)
    private Long id;

    private String title;

    private SessionType type;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
