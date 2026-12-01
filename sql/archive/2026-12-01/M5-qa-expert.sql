-- 成员5第一轮竖切：请由调用方显式选择独立开发/测试库；无USE/建库/清空。
-- 本文件只建成员5七表，不升级已有旧结构；无物理FK，逻辑关联见字段字典。
-- 成员5七表DDL，2026-12-01；结构来自PR #1组长最终复核通过版本。
-- 正式schema仅由组长统一追加；本片段仅由调用方选择独立开发/测试库执行。
-- 不建物理FK。本版七表53字段已获组长设计复核通过；不重新设计数据库。
-- R1：从基线DDL移除expert_profile.deleted（依据C16）；expert_reply亦移除原deleted。
-- expert_profile/expert_reply/chat_message/answer_reference/expert_question_supplement：本表不含 deleted，删除策略见 批量删除规范.md 5.2；只增表另见5.1/5.3。
-- IF NOT EXISTS不升级已存在的表；本文件不是旧六表库的迁移脚本。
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
  ref_type       VARCHAR(20) NOT NULL COMMENT 'SPECIES/KNOWLEDGE',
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
  cert_status   VARCHAR(20)  NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/APPROVED/REJECTED/REVOKED',
  audit_opinion VARCHAR(500) DEFAULT NULL COMMENT '审核意见',
  audit_by      BIGINT       DEFAULT NULL COMMENT '审核人',
  audit_time    DATETIME     DEFAULT NULL,
  create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time   DATETIME     DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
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
  from_chat_msg_id BIGINT     DEFAULT NULL COMMENT '由本人有效会话的BOT消息转来',
  create_time    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time    DATETIME     DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  deleted        TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_eq_no (question_no),
  KEY idx_eq_expert (expert_id, status),
  KEY idx_eq_asker (asker_id),
  KEY idx_eq_status (status, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='专家问题';

-- 原基线行 612
CREATE TABLE IF NOT EXISTS expert_reply (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  question_id BIGINT       NOT NULL,
  author_id   BIGINT       NOT NULL,
  content     TEXT         NOT NULL,
  reply_type  VARCHAR(20)  NOT NULL DEFAULT 'ANSWER' COMMENT 'ANSWER/ASK_SUPPLEMENT',
  create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_er_question (question_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='专家答复';

-- 新增，不在基线内：expert_question_supplement（C08），只增不改、无deleted。
-- 本表不含 deleted，删除策略见 批量删除规范.md 5.2（并见5.1/5.3）。
-- 五字段结构已获复核；附件拟用QUESTION_SUPPLEMENT，仍需成员2确认，不在本表存附件ID串。
CREATE TABLE IF NOT EXISTS expert_question_supplement (
  id          BIGINT   NOT NULL AUTO_INCREMENT,
  question_id BIGINT   NOT NULL,
  author_id   BIGINT   NOT NULL COMMENT '必须等于问题asker_id',
  content     TEXT     NOT NULL COMMENT '补充说明，纯附件补充时可为空字符串',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_eqs_question (question_id, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='专家问题用户补充材料';
