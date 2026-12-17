-- ============================================================
-- 应用中心 · 会话消息记录表
-- 执行：在已建好的 spring_ai_demo 库中执行本脚本
-- ============================================================

USE spring_ai_demo;

CREATE TABLE IF NOT EXISTS t_chat_message (
  id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '消息ID',
  session_id  BIGINT UNSIGNED NOT NULL                COMMENT '所属会话ID（关联 t_chat_session.id）',
  type        VARCHAR(20)     NOT NULL                COMMENT '业务类型，与所属会话一致：CHAT/GAME/ACTIVITY/KNOWLEDGE',
  role        VARCHAR(10)     NOT NULL                COMMENT '消息方：user / assistant',
  content     TEXT            NOT NULL                COMMENT '消息内容',
  created_at  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  KEY idx_session_created (session_id, created_at),
  KEY idx_type (type)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = '会话消息记录表';

-- 验证
SELECT id, session_id, type, role, LEFT(content, 30) AS content_preview
FROM t_chat_message
ORDER BY session_id, created_at;

-- ============================================================
-- 说明：
-- · type 冗余存储在消息表，查询时无需 JOIN 会话表；
--   写入时由后端校验其与会话的 type 一致，客户端不能随意指定。
-- · role 只用两个值：user / assistant，后端用枚举强校验。
-- · idx_session_created 是核心索引：加载某个会话的历史消息时
--   按 session_id 过滤、created_at 排序，走这个索引。
-- ============================================================
