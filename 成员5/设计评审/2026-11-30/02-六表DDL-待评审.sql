-- 成员5六表DDL评审草案，2026-11-30。未经评审不得合入正式schema，不得执行。
-- 沿用基线列/键，仅显式指定仓库字符集/排序规则。无物理FK，最终待裁定。
-- 无建库/USE/DROP/INSERT/ALTER。逻辑关联、状态、缺口见设计评审和逐项核对。

-- 原基线行 266
CREATE TABLE IF NOT EXISTS chat_session (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  user_id     BIGINT       NOT NULL,
  title       VARCHAR(200) NOT NULL DEFAULT '新会话',
  create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME     DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_cs_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='问答会话';

-- 原基线行 278
CREATE TABLE IF NOT EXISTS chat_message (
  id          BIGINT   NOT NULL AUTO_INCREMENT,
  session_id  BIGINT   NOT NULL,
  msg_type    VARCHAR(10) NOT NULL COMMENT 'USER/BOT',
  content     TEXT     NOT NULL,
  answer_mode VARCHAR(20) DEFAULT NULL COMMENT 'TEMPLATE/KEYWORD/REMOTE_MODEL',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_cm_session (session_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='问答消息';

-- 原基线行 290
CREATE TABLE IF NOT EXISTS answer_reference (
  id             BIGINT   NOT NULL AUTO_INCREMENT,
  message_id     BIGINT   NOT NULL COMMENT '机器人回答消息ID',
  ref_type       VARCHAR(20) NOT NULL COMMENT 'SPECIES/KNOWLEDGE/GUIDE',
  ref_id         BIGINT   NOT NULL COMMENT '被引用的真实条目ID',
  ref_desc       VARCHAR(300) COMMENT '引用说明',
  create_time    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_ar_msg (message_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='问答引用溯源';

-- 原基线行 107
CREATE TABLE IF NOT EXISTS expert_profile (
  id            BIGINT       NOT NULL AUTO_INCREMENT,
  user_id       BIGINT       NOT NULL COMMENT '关联用户',
  direction     VARCHAR(50)  NOT NULL COMMENT '专业方向(动物/植物/鸟类等)',
  intro         TEXT         COMMENT '简介',
  proof_file_id BIGINT       DEFAULT NULL COMMENT '证明材料附件ID',
  cert_status   VARCHAR(20)  NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/APPROVED/REJECTED',
  audit_opinion VARCHAR(500) DEFAULT NULL COMMENT '审核意见',
  audit_by      BIGINT       DEFAULT NULL COMMENT '审核人',
  audit_time    DATETIME     DEFAULT NULL,
  create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time   DATETIME     DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  deleted       TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_expert_user (user_id),
  KEY idx_expert_cert (cert_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='专家资料与认证';

-- 原基线行 591
CREATE TABLE IF NOT EXISTS expert_question (
  id             BIGINT       NOT NULL AUTO_INCREMENT,
  question_no    VARCHAR(40)  NOT NULL COMMENT '问题编号',
  asker_id       BIGINT       NOT NULL,
  expert_id      BIGINT       DEFAULT NULL COMMENT '受理专家',
  direction      VARCHAR(50)  COMMENT '请求方向(动物/植物)',
  title          VARCHAR(200) NOT NULL,
  background     TEXT         COMMENT '问题背景',
  status         VARCHAR(20)  NOT NULL DEFAULT 'UNASSIGNED',
  is_public      TINYINT      NOT NULL DEFAULT 0,
  from_chat_msg_id BIGINT     DEFAULT NULL COMMENT '由智能问答转来',
  create_time    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time    DATETIME     DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  deleted        TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_eq_no (question_no),
  KEY idx_eq_expert (expert_id, status),
  KEY idx_eq_asker (asker_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='专家问题';

-- 原基线行 612
CREATE TABLE IF NOT EXISTS expert_reply (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  question_id BIGINT       NOT NULL,
  author_id   BIGINT       NOT NULL,
  content     TEXT         NOT NULL,
  reply_type  VARCHAR(20)  NOT NULL DEFAULT 'ANSWER' COMMENT 'ANSWER/ASK_SUPPLEMENT',
  create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  deleted     TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_er_question (question_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='专家答复';
