-- 社区交流与内容审核评审稿，MySQL 8.0.16+。
-- 组长评审后统一合并。快照字段及评论隐藏映射见评审记录。

CREATE TABLE post (
  id               BIGINT       NOT NULL AUTO_INCREMENT COMMENT '自增主键',
  author_id        BIGINT       NOT NULL COMMENT '作者用户 ID',
  category         VARCHAR(20)  NOT NULL COMMENT '帖子分类',
  title            VARCHAR(200) NOT NULL COMMENT '帖子标题',
  content          TEXT         NOT NULL COMMENT '帖子正文',
  status           VARCHAR(20)  NOT NULL DEFAULT 'DRAFT' COMMENT '帖子状态',
  observation_id   BIGINT       DEFAULT NULL COMMENT '关联观察记录 ID',
  publish_time     DATETIME     DEFAULT NULL COMMENT '最近批准发布的时间',
  review_opinion   VARCHAR(500) DEFAULT NULL COMMENT '最近审核意见',
  demo_key         VARCHAR(64)  DEFAULT NULL COMMENT '课程演示数据的固定标识，待评审',
  create_by        BIGINT       DEFAULT NULL COMMENT '创建人 ID',
  create_time      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by        BIGINT       DEFAULT NULL COMMENT '最后修改人 ID',
  update_time      DATETIME     DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间',
  deleted          TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除标记，0 正常、1 删除',
  PRIMARY KEY (id),
  UNIQUE KEY uk_post_demo_key (demo_key),
  KEY idx_post_status_publish (status, deleted, publish_time, id),
  KEY idx_post_author (author_id, deleted, id),
  CONSTRAINT ck_post_category CHECK (category IN ('OBSERVATION_NOTE', 'SCIENCE', 'ASK_ID')),
  CONSTRAINT ck_post_status CHECK (status IN ('DRAFT', 'REVIEW', 'PUBLISHED', 'REJECTED', 'OFFLINE')),
  CONSTRAINT ck_post_publish_time CHECK (status NOT IN ('PUBLISHED', 'OFFLINE') OR publish_time IS NOT NULL),
  CONSTRAINT ck_post_deleted CHECK (deleted IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='保存社区帖子工作稿及当前审核状态';

CREATE TABLE post_comment (
  id               BIGINT       NOT NULL AUTO_INCREMENT COMMENT '自增主键',
  post_id          BIGINT       NOT NULL COMMENT '所属帖子 ID',
  user_id          BIGINT       NOT NULL COMMENT '评论人用户 ID',
  content          VARCHAR(1000) NOT NULL COMMENT '评论正文',
  status           VARCHAR(20)  NOT NULL DEFAULT 'VISIBLE' COMMENT '评论状态',
  create_by        BIGINT       DEFAULT NULL COMMENT '创建人 ID',
  create_time      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by        BIGINT       DEFAULT NULL COMMENT '最后修改人 ID',
  update_time      DATETIME     DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间',
  deleted          TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除标记，0 正常、1 删除',
  PRIMARY KEY (id),
  KEY idx_comment_post (post_id, deleted, status, id),
  CONSTRAINT ck_post_comment_status CHECK (status IN ('VISIBLE', 'HIDDEN')),
  CONSTRAINT ck_post_comment_deleted CHECK (deleted IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='保存帖子评论及可见状态';

CREATE TABLE post_like (
  id               BIGINT       NOT NULL AUTO_INCREMENT COMMENT '自增主键',
  post_id          BIGINT       NOT NULL COMMENT '帖子 ID',
  user_id          BIGINT       NOT NULL COMMENT '点赞用户 ID',
  create_by        BIGINT       DEFAULT NULL COMMENT '创建人 ID',
  create_time      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by        BIGINT       DEFAULT NULL COMMENT '最后修改人 ID',
  update_time      DATETIME     DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间',
  deleted          TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除标记，0 正常、1 删除',
  PRIMARY KEY (id),
  UNIQUE KEY uk_post_like (post_id, user_id),
  KEY idx_like_post_active (post_id, deleted),
  CONSTRAINT ck_post_like_deleted CHECK (deleted IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='保存帖子点赞关系';

CREATE TABLE report_record (
  id               BIGINT       NOT NULL AUTO_INCREMENT COMMENT '自增主键',
  biz_type         VARCHAR(20)  NOT NULL COMMENT '举报对象类型，POST 或 COMMENT',
  biz_id           BIGINT       NOT NULL COMMENT '举报对象 ID',
  reporter_id      BIGINT       NOT NULL COMMENT '举报人用户 ID',
  reason           VARCHAR(500) NOT NULL COMMENT '举报原因',
  status           VARCHAR(20)  NOT NULL DEFAULT 'PENDING' COMMENT '举报处理状态',
  handler_id       BIGINT       DEFAULT NULL COMMENT '处理人用户 ID',
  handle_opinion   VARCHAR(500) DEFAULT NULL COMMENT '处理意见',
  handle_time      DATETIME     DEFAULT NULL COMMENT '处理时间',
  create_by        BIGINT       DEFAULT NULL COMMENT '创建人 ID',
  create_time      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by        BIGINT       DEFAULT NULL COMMENT '最后修改人 ID',
  update_time      DATETIME     DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间',
  deleted          TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除标记，0 正常、1 删除',
  PRIMARY KEY (id),
  KEY idx_report_status (status, deleted, id),
  KEY idx_report_target (biz_type, biz_id),
  CONSTRAINT ck_report_record_target CHECK (biz_type IN ('POST', 'COMMENT')),
  CONSTRAINT ck_report_record_status CHECK (status IN ('PENDING', 'ACCEPTED', 'REJECTED')),
  CONSTRAINT ck_report_record_handling CHECK ((status = 'PENDING' AND handler_id IS NULL AND handle_opinion IS NULL AND handle_time IS NULL)
    OR (status IN ('ACCEPTED', 'REJECTED') AND handler_id IS NOT NULL
        AND handle_opinion IS NOT NULL AND CHAR_LENGTH(TRIM(handle_opinion)) > 0 AND handle_time IS NOT NULL)),
  CONSTRAINT ck_report_record_deleted CHECK (deleted IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='保存举报及处理结果';

CREATE TABLE content_review (
  id               BIGINT       NOT NULL AUTO_INCREMENT COMMENT '自增主键',
  biz_type         VARCHAR(20)  NOT NULL COMMENT '审核对象类型，POST 或 COMMENT',
  biz_id           BIGINT       NOT NULL COMMENT '审核对象 ID',
  operator_id      BIGINT       NOT NULL COMMENT '审核人用户 ID',
  result           VARCHAR(20)  NOT NULL COMMENT '审核结果',
  opinion          VARCHAR(500) NOT NULL COMMENT '审核意见',
  review_time      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '审核时间',
  create_by        BIGINT       DEFAULT NULL COMMENT '创建人 ID',
  create_time      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by        BIGINT       DEFAULT NULL COMMENT '最后修改人 ID',
  update_time      DATETIME     DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间',
  deleted          TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除标记，0 正常、1 删除',
  PRIMARY KEY (id),
  KEY idx_review_target (biz_type, biz_id, review_time, id),
  CONSTRAINT ck_content_review_target CHECK (biz_type IN ('POST', 'COMMENT')),
  CONSTRAINT ck_content_review_result CHECK (result IN ('PASS', 'REJECT', 'OFFLINE')),
  CONSTRAINT ck_content_review_opinion CHECK (CHAR_LENGTH(TRIM(opinion)) > 0),
  CONSTRAINT ck_content_review_deleted CHECK (deleted IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='保存内容审核和下架操作历史';
