-- =====================================================================
-- 公告表（任务书 8(1)）：已有环境补建，可重复执行
-- 用法：mysql -uroot -p123456 senzhi < sql/pending/M1-announcement.sql
-- 注意：01-schema.sql 已包含该表，新建库无需执行本脚本。
-- =====================================================================
SET NAMES utf8mb4 COLLATE utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS announcement (
  id           BIGINT       NOT NULL AUTO_INCREMENT,
  title        VARCHAR(120) NOT NULL,
  content      TEXT         NOT NULL,
  status       VARCHAR(20)  NOT NULL DEFAULT 'DRAFT',
  publish_time DATETIME     DEFAULT NULL,
  create_by    BIGINT       DEFAULT NULL,
  create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_by    BIGINT       DEFAULT NULL,
  update_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted      TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_announcement_status (status, deleted, publish_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='全站公告';
