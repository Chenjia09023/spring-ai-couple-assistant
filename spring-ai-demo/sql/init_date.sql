-- ============================================================
-- 约会助手 · 三张表初始化脚本
-- 执行：在 spring_ai_demo 库中执行本脚本
-- 说明：地点表、项目表的数据由你自行维护；备忘录表由工具写入
-- ============================================================

USE spring_ai_demo;

-- 1. 约会地点表（数据自己维护）
CREATE TABLE IF NOT EXISTS t_date_place (
  id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '地点ID',
  name        VARCHAR(100)    NOT NULL COMMENT '地点名称',
  city        VARCHAR(50)     DEFAULT NULL COMMENT '所在城市',
  address     VARCHAR(200)    DEFAULT NULL COMMENT '详细地址',
  category    VARCHAR(50)     DEFAULT NULL COMMENT '类别：餐厅/影院/公园/咖啡馆...',
  atmosphere  VARCHAR(100)    DEFAULT NULL COMMENT '氛围标签：浪漫/安静/热闹...',
  avg_cost    INT             DEFAULT NULL COMMENT '人均消费（元）',
  description TEXT            DEFAULT NULL COMMENT '地点介绍',
  created_at  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_category (category)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '约会地点表';

-- 2. 约会项目表（数据自己维护）
CREATE TABLE IF NOT EXISTS t_date_activity (
  id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '项目ID',
  name        VARCHAR(100)    NOT NULL COMMENT '项目名称',
  category    VARCHAR(50)     DEFAULT NULL COMMENT '类别：看电影/散步/手工/运动...',
  duration    VARCHAR(50)     DEFAULT NULL COMMENT '预计时长：约2小时...',
  indoor      TINYINT         DEFAULT NULL COMMENT '是否室内：1室内 0室外',
  description TEXT            DEFAULT NULL COMMENT '项目介绍',
  created_at  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_category (category)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '约会项目表';

-- 3. 约会备忘录表（由"生成约会备忘录工具"写入）
CREATE TABLE IF NOT EXISTS t_date_memo (
  id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '备忘录ID',
  chat_id     VARCHAR(100)    DEFAULT NULL COMMENT '来源会话id（哪次对话定下的）',
  place       VARCHAR(200)    DEFAULT NULL COMMENT '最终选定的约会地点',
  activity    VARCHAR(200)    DEFAULT NULL COMMENT '最终选定的约会项目',
  appointment_time VARCHAR(100) DEFAULT NULL COMMENT '约定的时间',
  notes       TEXT            DEFAULT NULL COMMENT '其他约定/备注',
  created_at  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '记录时间',
  PRIMARY KEY (id),
  KEY idx_chat_id (chat_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '约会备忘录表';
