-- ============================================================
-- 应用中心 · 会话表初始化脚本
-- 执行方式：mysql -u root -p < sql/init_session.sql
-- 或在 Navicat / DBeaver 中整体执行
-- ============================================================

-- 1. 建库（若已存在不会报错）
CREATE DATABASE IF NOT EXISTS spring_ai_demo
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_unicode_ci;

USE spring_ai_demo;

-- 2. 建表
CREATE TABLE IF NOT EXISTS t_chat_session (
  id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '会话ID',
  title       VARCHAR(200)    NOT NULL                COMMENT '会话标题',
  type        VARCHAR(20)     NOT NULL                COMMENT '会话类型：CHAT/IMAGE/DOCUMENT/CODE',
  created_at  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  KEY idx_type (type),
  KEY idx_updated_at (updated_at)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = '会话表';

-- 3. 样例数据（可选，方便接口联调）
INSERT INTO t_chat_session (title, type) VALUES
  ('关于 Spring AI 的问答', 'CHAT'),
  ('海报设计灵感',         'IMAGE'),
  ('合同文档摘要',         'DOCUMENT'),
  ('Vue3 组件重构',        'CODE');

-- 4. 验证
SELECT * FROM t_chat_session ORDER BY updated_at DESC;

-- ============================================================
-- 说明：
-- · type 用 VARCHAR(20) 而不是 MySQL ENUM：
--   新增类型时只改 Java 枚举即可，无需执行 ALTER TABLE。
-- · 四种 type 对应前端四个功能（如有出入改 Java 枚举即可）：
--   CHAT=AI聊天, IMAGE=文生图, DOCUMENT=文档解析, CODE=代码助手
-- · 删除用物理删除；若以后要回收站，可加 deleted TINYINT 字段改逻辑删除。
-- ============================================================
