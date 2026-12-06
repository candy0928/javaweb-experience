-- 2026-12-07：社区帖子图片（任务书 6(1)「填写标题、正文并上传图片」）
CREATE TABLE IF NOT EXISTS post_image (
    id          BIGINT NOT NULL AUTO_INCREMENT,
    post_id     BIGINT NOT NULL,
    file_id     BIGINT NOT NULL,
    uploader_id BIGINT NULL,
    sort_no     INT    NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_pi_post (post_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='帖子图片';
