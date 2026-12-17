package com.example.springaidemo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户实体，对应数据库 t_user 表。
 * 只放登录鉴权需要的最小字段，业务数据不做用户隔离（全局门禁模式）。
 */
@Data
@TableName("t_user")
public class User {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 登录账号，唯一 */
    private String username;

    /** BCrypt 密码哈希，绝不存明文 */
    private String passwordHash;

    /** 昵称，登录成功后返回给前端显示 */
    private String nickname;

    private LocalDateTime createdAt;
}
