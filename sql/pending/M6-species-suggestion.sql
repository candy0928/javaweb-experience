-- 物种知识建议（专家提交 / 管理员审核），2026-12-06
CREATE TABLE IF NOT EXISTS species_suggestion (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    species_id      BIGINT       NOT NULL COMMENT '物种ID',
    expert_id       BIGINT       NOT NULL COMMENT '提交专家',
    field_code      VARCHAR(32)  NOT NULL COMMENT '建议修改的字段',
    suggested_value TEXT         NOT NULL COMMENT '建议内容',
    reason          VARCHAR(500) NOT NULL COMMENT '依据说明',
    status          VARCHAR(20)  NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/APPROVED/REJECTED',
    reviewer_id     BIGINT       NULL COMMENT '审核人',
    review_note     VARCHAR(500) NULL COMMENT '审核意见',
    create_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    review_time     DATETIME     NULL,
    PRIMARY KEY (id),
    KEY idx_ss_species (species_id),
    KEY idx_ss_expert (expert_id),
    KEY idx_ss_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='物种知识建议';
