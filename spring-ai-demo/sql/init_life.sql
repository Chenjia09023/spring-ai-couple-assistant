-- ============================================================
-- 生活功能：纪念日日历 / 时光相册 / 打卡成就墙
-- 执行：在已建好的 spring_ai_demo 库中执行本脚本
-- ============================================================

USE spring_ai_demo;

-- 1. 纪念日
CREATE TABLE IF NOT EXISTS t_anniversary (
  id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '纪念日ID',
  title         VARCHAR(100)    NOT NULL                COMMENT '名称，如"在一起的日子"',
  event_date    DATE            NOT NULL                COMMENT '第一次发生的日期',
  repeat_yearly TINYINT(1)      NOT NULL DEFAULT 1      COMMENT '是否每年重复：1是 0否',
  note          VARCHAR(500)    DEFAULT NULL            COMMENT '备注',
  created_at    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  KEY idx_event_date (event_date)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '纪念日表';

-- 2. 时光相册（图片存在 uploads/photos，表里只存元信息）
CREATE TABLE IF NOT EXISTS t_memory_photo (
  id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '照片ID',
  title       VARCHAR(100)    DEFAULT NULL            COMMENT '标题',
  photo_date  DATE            NOT NULL                COMMENT '照片日期',
  file_name   VARCHAR(200)    NOT NULL                COMMENT '磁盘文件名（随机生成）',
  content_type VARCHAR(100)   DEFAULT 'image/jpeg'    COMMENT '图片 MIME 类型',
  image_url   VARCHAR(200)    DEFAULT NULL            COMMENT '前端访问地址 /api/photos/image/{id}',
  note        VARCHAR(500)    DEFAULT NULL            COMMENT '备注',
  created_at  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '上传时间',
  PRIMARY KEY (id),
  KEY idx_photo_date (photo_date)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '时光相册表';

-- 3. 成就打卡（100 件小事的清单在后端 AchievementCatalog.java，此处只存打卡结果）
CREATE TABLE IF NOT EXISTS t_achievement_checkin (
  id               BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '打卡ID',
  achievement_code VARCHAR(10)     NOT NULL                COMMENT '清单编号 001~100',
  done_date        DATE            NOT NULL                COMMENT '完成日期',
  note             VARCHAR(500)    DEFAULT NULL            COMMENT '当时的记录',
  created_at       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '打卡时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_achievement_code (achievement_code)         -- 每件小事只打卡一次
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '成就打卡表';

-- 验证
SELECT 'anniversary' AS tbl, COUNT(*) AS rows FROM t_anniversary
UNION ALL SELECT 'photo', COUNT(*) FROM t_memory_photo
UNION ALL SELECT 'checkin', COUNT(*) FROM t_achievement_checkin;
