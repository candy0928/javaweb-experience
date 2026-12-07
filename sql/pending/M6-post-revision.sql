-- 2026-12-07：已发布帖子的修订流程（可重复执行）
CREATE TABLE IF NOT EXISTS post_revision (
    id             BIGINT NOT NULL AUTO_INCREMENT,
    post_id        BIGINT NOT NULL,
    title          VARCHAR(200) NOT NULL,
    content        MEDIUMTEXT NOT NULL,
    image_ids      VARCHAR(200) NULL,
    status         VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    review_opinion VARCHAR(500) NULL,
    reviewer_id    BIGINT NULL,
    create_time    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    review_time    DATETIME NULL,
    PRIMARY KEY (id),
    KEY idx_pr_post (post_id),
    KEY idx_pr_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='帖子修订（已发布内容的待审修改）';

-- 帖子状态新增「修订待审」（已有则先删再建，允许重复执行）
SET @has_ck := (SELECT COUNT(*) FROM information_schema.CHECK_CONSTRAINTS
                WHERE CONSTRAINT_SCHEMA = DATABASE() AND CONSTRAINT_NAME = 'ck_post_status');
SET @ddl := IF(@has_ck > 0, 'ALTER TABLE post DROP CHECK ck_post_status', 'DO 0');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

ALTER TABLE post ADD CONSTRAINT ck_post_status
    CHECK (status IN ('DRAFT','REVIEW','PUBLISHED','REVISION_REVIEW','REJECTED','OFFLINE'));
