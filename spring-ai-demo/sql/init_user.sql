-- ============================================================
-- 应用中心 · 用户表初始化脚本
-- 执行方式：mysql -u root -p < sql/init_user.sql
-- 或在 Navicat / DBeaver 中整体执行
-- ============================================================

CREATE DATABASE IF NOT EXISTS spring_ai_demo
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_unicode_ci;

USE spring_ai_demo;

-- 用户表：只存登录所需的最小字段。
-- password_hash 存 BCrypt 哈希，绝不存明文。
-- 初始账号由后端启动时自动写入（见 config/UserInitializer.java），
-- 因为 BCrypt 哈希要在 Java 里用 PasswordEncoder 生成，手写不出来。
CREATE TABLE IF NOT EXISTS t_user (
  id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  username      VARCHAR(50)     NOT NULL                COMMENT '用户名（登录账号，唯一）',
  password_hash VARCHAR(100)    NOT NULL                COMMENT 'BCrypt 密码哈希',
  nickname      VARCHAR(50)     DEFAULT NULL            COMMENT '昵称（界面显示用）',
  created_at    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_username (username)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = '用户表';

-- 验证
SELECT id, username, nickname, created_at FROM t_user;

-- ============================================================
-- 说明：
-- · 首次启动后端，若表为空会自动插入一个默认账号（默认 admin / 09023）。
--   生产环境务必通过环境变量 AUTH_USERNAME / AUTH_PASSWORD 改掉。
-- · 想手动加用户，可在 Java 里用 BCryptPasswordEncoder.encode("你的密码")
--   生成哈希后 INSERT，别把明文写进 SQL。
-- ============================================================
