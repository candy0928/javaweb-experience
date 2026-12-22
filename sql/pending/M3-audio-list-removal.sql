-- 知音个人列表的删除记录。已有任务、结果及附件仍可供关联业务读取。
CREATE TABLE IF NOT EXISTS audio_list_removal (
    owner_id BIGINT NOT NULL,
    record_type VARCHAR(10) NOT NULL,
    record_id BIGINT NOT NULL,
    removed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (owner_id, record_type, record_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
