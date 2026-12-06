-- 2026-12-07：已发布帖子的修订流程（任务书 6(1)「修改已公开内容后应重新审核，未审核修改不得直接替换公开版本」）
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

-- 帖子状态新增「修订待审」
ALTER TABLE post DROP CHECK ck_post_status;
ALTER TABLE post ADD CONSTRAINT ck_post_status
    CHECK (status IN ('DRAFT','REVIEW','PUBLISHED','REVISION_REVIEW','REJECTED','OFFLINE'));
