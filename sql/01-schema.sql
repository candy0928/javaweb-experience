-- =====================================================================
-- 森知平台  建表脚本（完整版：54 张表）
-- 数据库：MySQL 8.0+   字符集：utf8mb4   引擎：InnoDB
-- 说明：
--   1) 覆盖基础资料、识别 / 知音、物种与知识、社区、问答、单位与野外作业、
--      通知 / 公告、RBAC 等全部模块。
--   2) 本文件可重复执行：先 DROP TABLE IF EXISTS 再 CREATE。
--   3) 原 sql/pending 中的 4 张表（post_image、post_revision、
--      species_suggestion、audio_list_removal）已并入本文件，新库无需再执行它们。
--   4) 数据库默认字符集 utf8mb4，排序规则 utf8mb4_general_ci。
-- =====================================================================

SET NAMES utf8mb4;

CREATE DATABASE IF NOT EXISTS senzhi
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_general_ci;
USE senzhi;

DROP TABLE IF EXISTS observation;
DROP TABLE IF EXISTS task_acceptance;
DROP TABLE IF EXISTS point_check;
DROP TABLE IF EXISTS task_flight_log;
DROP TABLE IF EXISTS task_plan_line;
DROP TABLE IF EXISTS task_plan_point;
DROP TABLE IF EXISTS field_task;
DROP TABLE IF EXISTS survey_site;
DROP TABLE IF EXISTS project_area;
DROP TABLE IF EXISTS work_area_version;
DROP TABLE IF EXISTS work_area;
DROP TABLE IF EXISTS survey_project;
DROP TABLE IF EXISTS content_review;
DROP TABLE IF EXISTS report_record;
DROP TABLE IF EXISTS post_like;
DROP TABLE IF EXISTS post_comment;
DROP TABLE IF EXISTS post;
DROP TABLE IF EXISTS expert_question_supplement;
DROP TABLE IF EXISTS expert_reply;
DROP TABLE IF EXISTS expert_question;
DROP TABLE IF EXISTS expert_profile;
DROP TABLE IF EXISTS answer_reference;
DROP TABLE IF EXISTS chat_message;
DROP TABLE IF EXISTS chat_session;
DROP TABLE IF EXISTS verification;
DROP TABLE IF EXISTS identify_result;
DROP TABLE IF EXISTS identify_task;
DROP TABLE IF EXISTS file_relation;
DROP TABLE IF EXISTS file_info;
DROP TABLE IF EXISTS species;
DROP TABLE IF EXISTS taxon_node;
DROP TABLE IF EXISTS sample_observation;
DROP TABLE IF EXISTS species_sample;
DROP TABLE IF EXISTS species_favorite;
DROP TABLE IF EXISTS knowledge_relation;
DROP TABLE IF EXISTS knowledge_entity;
DROP TABLE IF EXISTS individual;
DROP TABLE IF EXISTS operation_log;
DROP TABLE IF EXISTS biz_history;
DROP TABLE IF EXISTS notification;
DROP TABLE IF EXISTS bulletin;
DROP TABLE IF EXISTS api_config;
DROP TABLE IF EXISTS sys_org_member;
DROP TABLE IF EXISTS sys_org;
DROP TABLE IF EXISTS announcement;
DROP TABLE IF EXISTS post_image;
DROP TABLE IF EXISTS post_revision;
DROP TABLE IF EXISTS species_suggestion;
DROP TABLE IF EXISTS audio_list_removal;
DROP TABLE IF EXISTS sys_role_func;
DROP TABLE IF EXISTS sys_func;
DROP TABLE IF EXISTS sys_user_role;
DROP TABLE IF EXISTS sys_role;
DROP TABLE IF EXISTS sys_user;

-- ---------------------------------------------------------------------
-- 1. 用户
-- ---------------------------------------------------------------------
CREATE TABLE sys_user (
  id                  BIGINT       NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  account             VARCHAR(50)  NOT NULL                COMMENT '登录账号',
  password_hash       VARCHAR(100) NOT NULL                COMMENT '密码摘要=SHA-256(明文+固定盐 senzhi2026)',
  real_name           VARCHAR(50)  NOT NULL                COMMENT '姓名',
  email               VARCHAR(100) DEFAULT NULL            COMMENT '邮箱',
  phone               VARCHAR(20)  DEFAULT NULL            COMMENT '手机号',
  status              VARCHAR(20)  NOT NULL DEFAULT 'ENABLED' COMMENT 'ENABLED/DISABLED/LOCKED',
  security_question   VARCHAR(100) DEFAULT NULL            COMMENT '找回密码问题',
  security_answer_hash VARCHAR(100) DEFAULT NULL           COMMENT '找回密码答案摘要',
  login_fail_cnt      INT          NOT NULL DEFAULT 0      COMMENT '连续登录失败次数',
  last_login_time     DATETIME     DEFAULT NULL            COMMENT '最后登录时间',
  create_by           BIGINT       DEFAULT NULL            COMMENT '创建人',
  create_time         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_by           BIGINT       DEFAULT NULL,
  update_time         DATETIME     DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  deleted             TINYINT      NOT NULL DEFAULT 0      COMMENT '0正常 1逻辑删除',
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_account (account),
  KEY idx_user_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='用户';

-- ---------------------------------------------------------------------
-- 2. 角色
--    六种身份 + 超级管理员标识：
--    GUEST 游客（不建账号）/ USER / EXPERT / FIELD_WORKER / ORG_MANAGER / ADMIN
--    SUPER_ADMIN 用 is_super=1 标识，不单独做第 7 种身份（见问题汇总 C13）
-- ---------------------------------------------------------------------
CREATE TABLE sys_role (
  id          BIGINT      NOT NULL AUTO_INCREMENT,
  role_code   VARCHAR(30) NOT NULL COMMENT 'USER/EXPERT/FIELD_WORKER/ORG_MANAGER/ADMIN/SUPER_ADMIN',
  role_name   VARCHAR(50) NOT NULL COMMENT '角色名称',
  is_super    TINYINT     NOT NULL DEFAULT 0 COMMENT '是否超级管理员标识 1是',
  perm_flags  VARCHAR(500) DEFAULT NULL COMMENT '功能权限码，逗号分隔；* 表示全部',
  remark      VARCHAR(200) DEFAULT NULL,
  create_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_role_code (role_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='角色';

-- ---------------------------------------------------------------------
-- 2.1 权限（功能点）字典 —— RBAC 五表化（2026-12-07，原 M9 脚本）
-- ---------------------------------------------------------------------
CREATE TABLE sys_func (
    id          BIGINT NOT NULL AUTO_INCREMENT,
    func_code   VARCHAR(50)  NOT NULL COMMENT '权限码，如 IDENTIFY',
    func_name   VARCHAR(50)  NOT NULL COMMENT '中文名，如 识图',
    module      VARCHAR(30)  NULL COMMENT '所属模块',
    remark      VARCHAR(200) NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_func_code (func_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='权限（功能点）字典';

-- ---------------------------------------------------------------------
-- 2.2 身份-权限 关联
-- ---------------------------------------------------------------------
CREATE TABLE sys_role_func (
    id         BIGINT NOT NULL AUTO_INCREMENT,
    role_id    BIGINT NOT NULL,
    func_id    BIGINT NOT NULL,
    grant_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_role_func (role_id, func_id),
    KEY idx_rf_func (func_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='身份与权限关联';

-- ---------------------------------------------------------------------
-- 3. 用户角色关系（一人可多角色）
--    撤销 = status 置 REVOKED；重新授权 = UPDATE 回 ACTIVE
--    唯一键 (user_id, role_id) 保证一人一角色只有一条
-- ---------------------------------------------------------------------
CREATE TABLE sys_user_role (
  id          BIGINT      NOT NULL AUTO_INCREMENT,
  user_id     BIGINT      NOT NULL,
  role_id     BIGINT      NOT NULL,
  status      VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE/REVOKED',
  grant_by    BIGINT      DEFAULT NULL COMMENT '授权人（授权必须留痕）',
  grant_time  DATETIME    DEFAULT NULL,
  revoke_by   BIGINT      DEFAULT NULL COMMENT '撤销人',
  revoke_time DATETIME    DEFAULT NULL,
  create_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_role (user_id, role_id),
  KEY idx_ur_role (role_id),
  CONSTRAINT fk_ur_user FOREIGN KEY (user_id) REFERENCES sys_user (id),
  CONSTRAINT fk_ur_role FOREIGN KEY (role_id) REFERENCES sys_role (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='用户角色关系';

-- ---------------------------------------------------------------------
-- 后续表清单（各模块认领后追加，禁止私自建表）
--   成员2: identify_task, identify_result, verification, file_info, file_relation
--   成员4: species, taxon_node, knowledge_entity, knowledge_relation, species_sample, ...
--   成员5: chat_session, chat_message, answer_reference, expert_profile, expert_question, ...
--   成员6: post, post_comment, post_like, report_record, content_review
--   成员7: survey_project, work_area, survey_site
--   成员8: field_task, task_plan_point, task_plan_line, task_flight_log, point_check,
--          task_acceptance, observation
--   成员1: sys_org, sys_org_member, notification, biz_history, operation_log, api_config, bulletin
-- ---------------------------------------------------------------------

-- =====================================================================
-- 4~10. 账号与系统管理相关（成员1 负责）
-- =====================================================================

CREATE TABLE sys_org (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  org_name    VARCHAR(100) NOT NULL COMMENT '单位名称',
  org_code    VARCHAR(50)  DEFAULT NULL COMMENT '单位编号',
  intro       TEXT         COMMENT '简介',
  contact     VARCHAR(50)  DEFAULT NULL,
  status      VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE/INACTIVE',
  create_by   BIGINT       DEFAULT NULL,
  create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME     DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_org_name (org_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='单位';

CREATE TABLE sys_org_member (
  id          BIGINT      NOT NULL AUTO_INCREMENT,
  org_id      BIGINT      NOT NULL,
  user_id     BIGINT      NOT NULL,
  duty        VARCHAR(50) DEFAULT NULL COMMENT '职责/岗位',
  status      VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE/LEFT',
  join_time   DATETIME    DEFAULT NULL,
  create_by   BIGINT      DEFAULT NULL,
  create_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  deleted     TINYINT     NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_org_member (org_id, user_id),
  KEY idx_om_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='单位成员关系';

CREATE TABLE notification (
  id          BIGINT        NOT NULL AUTO_INCREMENT,
  receiver_id BIGINT        NOT NULL COMMENT '接收人',
  biz_type    VARCHAR(30)   NOT NULL COMMENT 'TASK_ASSIGN/SUPPLEMENT/REPLY/REVIEW_RETURN/EXPERT_AUDIT',
  biz_id      BIGINT        NOT NULL COMMENT '业务对象ID',
  title       VARCHAR(200)  NOT NULL,
  content     VARCHAR(1000) NOT NULL,
  read_flag   TINYINT       NOT NULL DEFAULT 0 COMMENT '0未读 1已读',
  deleted     TINYINT       NOT NULL DEFAULT 0 COMMENT '0正常 1已删除（移出默认视图）',
  dedupe_key  VARCHAR(160)  NOT NULL COMMENT '幂等键：默认 bizType#bizId；多轮业务自带轮次',
  create_time DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_notify_key (receiver_id, dedupe_key),
  KEY idx_noti_receiver (receiver_id, read_flag),
  KEY idx_noti_biz (biz_type, biz_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='站内通知';

CREATE TABLE biz_history (
  id            BIGINT       NOT NULL AUTO_INCREMENT,
  obj_type      VARCHAR(30)  NOT NULL COMMENT 'OBSERVATION/POST/FIELD_TASK/EXPERT_QUESTION/...',
  obj_id        BIGINT       NOT NULL,
  old_status    VARCHAR(20)  DEFAULT NULL,
  new_status    VARCHAR(20)  DEFAULT NULL,
  operator_id   BIGINT       NOT NULL COMMENT '实际操作人',
  exec_identity VARCHAR(30)  DEFAULT NULL COMMENT '本次执行身份',
  reason        VARCHAR(500) DEFAULT NULL,
  operate_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_bh_obj (obj_type, obj_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='业务状态历史';

CREATE TABLE operation_log (
  id            BIGINT       NOT NULL AUTO_INCREMENT,
  operator_id   BIGINT       NOT NULL,
  exec_identity VARCHAR(30)  DEFAULT NULL,
  biz_type      VARCHAR(30)  NOT NULL COMMENT 'AUTH/ROLE/TASK/DELETE/EXPORT/UPLOAD/CROSS_ORG',
  action        VARCHAR(100) NOT NULL,
  target_desc   VARCHAR(300) DEFAULT NULL COMMENT '不含敏感坐标',
  result        VARCHAR(20)  NOT NULL COMMENT 'SUCCESS/FAIL',
  fail_reason   VARCHAR(300) DEFAULT NULL,
  ip            VARCHAR(50)  DEFAULT NULL,
  operate_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_ol_operator (operator_id, operate_time),
  KEY idx_ol_type (biz_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='关键操作日志';

CREATE TABLE api_config (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  api_code    VARCHAR(50)  NOT NULL,
  api_name    VARCHAR(100) NOT NULL,
  base_url    VARCHAR(300) DEFAULT NULL,
  model_name  VARCHAR(60)  DEFAULT NULL,
  secret_key  VARCHAR(200) DEFAULT NULL COMMENT '仅后端使用，禁止下发前端',
  call_mode   VARCHAR(20)  NOT NULL DEFAULT 'SIMULATED' COMMENT 'SIMULATED/REMOTE_API',
  status      VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
  remark      VARCHAR(300) DEFAULT NULL,
  create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  deleted     TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_api_code (api_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='外部接口配置';

CREATE TABLE bulletin (
  id           BIGINT       NOT NULL AUTO_INCREMENT,
  title        VARCHAR(200) NOT NULL,
  content      TEXT,
  publisher_id BIGINT       DEFAULT NULL,
  status       VARCHAR(20)  NOT NULL DEFAULT 'PUBLISHED' COMMENT 'DRAFT/PUBLISHED/OFFLINE',
  publish_time DATETIME     DEFAULT NULL,
  create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  deleted      TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_bulletin_status (status, publish_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='公告';


-- =====================================================================
-- 来自 sql/pending/M5-qa-expert.sql（组长已合并）
-- =====================================================================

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
  source_type    VARCHAR(20)  NOT NULL DEFAULT 'MANUAL',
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
-- 五字段结构已获复核；附件统一用 QUESTION 关联（问题与补充材料同类型），不在本表存附件ID串。
CREATE TABLE IF NOT EXISTS expert_question_supplement (
  id          BIGINT   NOT NULL AUTO_INCREMENT,
  question_id BIGINT   NOT NULL,
  author_id   BIGINT   NOT NULL COMMENT '必须等于问题asker_id',
  content     TEXT     NOT NULL COMMENT '补充说明，纯附件补充时可为空字符串',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_eqs_question (question_id, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='专家问题用户补充材料';


-- =====================================================================
-- 来自 sql/pending/M6-community.sql（组长已合并）
-- =====================================================================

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
  CONSTRAINT ck_post_status CHECK (status IN ('DRAFT', 'REVIEW', 'PUBLISHED', 'REVISION_REVIEW', 'REJECTED', 'OFFLINE')),
  CONSTRAINT ck_post_publish_time CHECK (status NOT IN ('PUBLISHED', 'OFFLINE') OR publish_time IS NOT NULL),
  CONSTRAINT ck_post_deleted CHECK (deleted IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='保存社区帖子工作稿及当前审核状态';

CREATE TABLE post_comment (
  id               BIGINT       NOT NULL AUTO_INCREMENT COMMENT '自增主键',
  post_id          BIGINT       NOT NULL COMMENT '所属帖子 ID',
  user_id          BIGINT       NOT NULL COMMENT '评论人用户 ID',
  content          VARCHAR(1000) NOT NULL COMMENT '评论正文',
  status           VARCHAR(20)  NOT NULL DEFAULT 'PUBLISHED' COMMENT '评论状态：PUBLISHED已发布 OFFLINE已隐藏',
  create_by        BIGINT       DEFAULT NULL COMMENT '创建人 ID',
  create_time      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by        BIGINT       DEFAULT NULL COMMENT '最后修改人 ID',
  update_time      DATETIME     DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间',
  deleted          TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除标记，0 正常、1 删除',
  PRIMARY KEY (id),
  KEY idx_comment_post (post_id, deleted, status, id),
  CONSTRAINT ck_post_comment_status CHECK (status IN ('PUBLISHED', 'OFFLINE')),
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


-- =====================================================================
-- 来自 sql/pending/M7-area.sql（组长已合并）
-- =====================================================================

-- =====================================================================
-- M7-area.sql  成员7：调查项目 / 作业区 / 样点（第一轮竖切 DDL）
--
-- 表清单（5 张）：
--   survey_project      调查项目
--   work_area           作业区（区域 AREA / 分区 ZONE，parent_id 自关联）
--   work_area_version   作业区边界版本留痕
--   project_area        项目-区域 关联
--   survey_site         样点
--
-- 约定（全员统一口径）：
--   1. utf8mb4 / InnoDB
--   2. 主键 id BIGINT AUTO_INCREMENT
--   3. deleted TINYINT DEFAULT 0（逻辑删除）
--   4. 不建物理外键，xxx_id 为逻辑外键（见 字段字典.md 约束清单）
--   5. 状态一律字符串枚举，取值以 状态字典.md 为准
--   6. 本文件可重复执行：先 DROP 再 CREATE
--
-- 用法：
--   mysql -uroot -p123456 --default-character-set=utf8mb4 < sql/pending/M7-area.sql
--   注意：DROP 会清掉本模块已有数据，正式环境只跑一次
-- =====================================================================

SET NAMES utf8mb4;

DROP TABLE IF EXISTS work_area_version;
DROP TABLE IF EXISTS project_area;
DROP TABLE IF EXISTS survey_site;
DROP TABLE IF EXISTS work_area;
DROP TABLE IF EXISTS survey_project;

-- ---------------------------------------------------------------------
-- 1. 调查项目
-- ---------------------------------------------------------------------
CREATE TABLE survey_project (
  id            BIGINT       NOT NULL AUTO_INCREMENT              COMMENT '主键',
  project_code  VARCHAR(32)  NOT NULL                             COMMENT '项目编号，如 PRJ-2026-001',
  project_name  VARCHAR(100) NOT NULL                             COMMENT '项目名称',
  org_id        BIGINT       NOT NULL                             COMMENT '承担单位（逻辑外键 sys_org.id）',
  leader_id     BIGINT       NULL                                 COMMENT '项目负责人（逻辑外键 sys_user.id）',
  start_date    DATE         NULL                                 COMMENT '开始日期',
  end_date      DATE         NULL                                 COMMENT '结束日期',
  status        VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE'            COMMENT '⚠️ 状态字典未定义；暂用 ACTIVE/INACTIVE，待组长裁定',
  description   VARCHAR(500) NULL                                 COMMENT '项目简介',
  create_by     BIGINT       NULL                                 COMMENT '创建人（逻辑外键 sys_user.id）',
  create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP   COMMENT '创建时间',
  update_by     BIGINT       NULL                                 COMMENT '更新人',
  update_time   DATETIME     NULL DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted       TINYINT      NOT NULL DEFAULT 0                   COMMENT '0 正常 / 1 逻辑删除',
  PRIMARY KEY (id),
  UNIQUE KEY uk_project_code (project_code),
  KEY idx_project_org (org_id),
  KEY idx_project_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='调查项目';

-- ---------------------------------------------------------------------
-- 2. 作业区（区域 + 分区，自关联）
--    node_type = AREA 时 parent_id 为 NULL；ZONE 时 parent_id 指向父区域
--    boundary_type = CIRCLE 时用 center_lng/center_lat/radius_m 表达，
--                    boundary_geojson 可空；POLYGON/RECTANGLE 用 boundary_geojson
-- ---------------------------------------------------------------------
CREATE TABLE work_area (
  id                BIGINT        NOT NULL AUTO_INCREMENT            COMMENT '主键',
  area_code         VARCHAR(32)   NOT NULL                           COMMENT '区域/分区编码，如 WA-001、WA-001-Z1',
  area_name         VARCHAR(100)  NOT NULL                           COMMENT '区域/分区名称',
  org_id            BIGINT        NOT NULL                           COMMENT '所属单位（逻辑外键 sys_org.id）',
  project_id        BIGINT        NULL                               COMMENT '所属项目（逻辑外键 survey_project.id）',
  parent_id         BIGINT        NULL                               COMMENT '父区域（逻辑外键 work_area.id）；NULL=区域，非NULL=分区',
  node_type         VARCHAR(10)   NOT NULL DEFAULT 'AREA'            COMMENT 'AREA 区域 / ZONE 分区',
  boundary_type     VARCHAR(10)   NOT NULL                           COMMENT 'POLYGON 多边形 / RECTANGLE 矩形 / CIRCLE 圆形',
  boundary_geojson  LONGTEXT      NULL                               COMMENT '边界 GeoJSON；坐标顺序 [经度,纬度]',
  center_lng        DECIMAL(10,6) NULL                               COMMENT '中心点经度（WGS84）',
  center_lat        DECIMAL(10,6) NULL                               COMMENT '中心点纬度（WGS84）',
  radius_m          DECIMAL(10,2) NULL                               COMMENT '半径（米）；boundary_type=CIRCLE 时必填',
  area_size         DECIMAL(14,2) NULL                               COMMENT '面积（平方米），服务端按坐标计算后回写',
  status            VARCHAR(20)   NOT NULL DEFAULT 'ACTIVE'          COMMENT 'ACTIVE 启用 / INACTIVE 停用',
  version_no        INT           NOT NULL DEFAULT 1                 COMMENT '当前边界版本号，每次改边界 +1',
  remark            VARCHAR(500)  NULL                               COMMENT '备注',
  create_by         BIGINT        NULL                               COMMENT '创建人（逻辑外键 sys_user.id）',
  create_time       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by         BIGINT        NULL                               COMMENT '更新人',
  update_time       DATETIME      NULL DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted           TINYINT       NOT NULL DEFAULT 0                 COMMENT '0 正常 / 1 逻辑删除',
  PRIMARY KEY (id),
  UNIQUE KEY uk_area_code (area_code),
  KEY idx_area_org (org_id),
  KEY idx_area_project (project_id),
  KEY idx_area_parent (parent_id),
  KEY idx_area_status (status),
  KEY idx_area_type (node_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='作业区（区域/分区）';

-- ---------------------------------------------------------------------
-- 3. 作业区边界版本（只增不改，用于留痕与回溯）
-- ---------------------------------------------------------------------
CREATE TABLE work_area_version (
  id                BIGINT        NOT NULL AUTO_INCREMENT            COMMENT '主键',
  area_id           BIGINT        NOT NULL                           COMMENT '所属作业区（逻辑外键 work_area.id）',
  version_no        INT           NOT NULL                           COMMENT '版本号，与 work_area.version_no 对应',
  boundary_type     VARCHAR(10)   NOT NULL                           COMMENT 'POLYGON / RECTANGLE / CIRCLE（同 work_area）',
  boundary_geojson  LONGTEXT      NULL                               COMMENT '该版本的边界 GeoJSON',
  center_lng        DECIMAL(10,6) NULL                               COMMENT '该版本中心点经度',
  center_lat        DECIMAL(10,6) NULL                               COMMENT '该版本中心点纬度',
  radius_m          DECIMAL(10,2) NULL                               COMMENT '该版本半径（米）',
  area_size         DECIMAL(14,2) NULL                               COMMENT '该版本面积（平方米）',
  change_reason     VARCHAR(200)  NULL                               COMMENT '变更原因（如：现场复核后修正边界）',
  create_by         BIGINT        NULL                               COMMENT '操作人（逻辑外键 sys_user.id）',
  create_time       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '记录时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_area_version (area_id, version_no),
  KEY idx_ver_area (area_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='作业区边界版本';

-- ---------------------------------------------------------------------
-- 4. 项目-区域 关联（一个项目覆盖多个区域，一个区域可被多个项目复用）
-- ---------------------------------------------------------------------
CREATE TABLE project_area (
  id            BIGINT   NOT NULL AUTO_INCREMENT              COMMENT '主键',
  project_id    BIGINT   NOT NULL                             COMMENT '项目（逻辑外键 survey_project.id）',
  area_id       BIGINT   NOT NULL                             COMMENT '作业区（逻辑外键 work_area.id）',
  create_by     BIGINT   NULL                                 COMMENT '创建人',
  create_time   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP   COMMENT '创建时间',
  deleted       TINYINT  NOT NULL DEFAULT 0                   COMMENT '0 正常 / 1 逻辑删除',
  PRIMARY KEY (id),
  UNIQUE KEY uk_project_area (project_id, area_id),
  KEY idx_pa_project (project_id),
  KEY idx_pa_area (area_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='项目-作业区关联';

-- ---------------------------------------------------------------------
-- 5. 样点（区域内的具体采样/观察位置）
-- ---------------------------------------------------------------------
CREATE TABLE survey_site (
  id               BIGINT        NOT NULL AUTO_INCREMENT            COMMENT '主键',
  site_code        VARCHAR(32)   NOT NULL                           COMMENT '样点编号，如 SS-001',
  site_name        VARCHAR(100)  NOT NULL                           COMMENT '样点名称',
  area_id          BIGINT        NOT NULL                           COMMENT '所属作业区（逻辑外键 work_area.id）',
  org_id           BIGINT        NOT NULL                           COMMENT '所属单位（逻辑外键 sys_org.id）',
  lng              DECIMAL(10,6) NOT NULL                           COMMENT '经度（WGS84，6 位小数）',
  lat              DECIMAL(10,6) NOT NULL                           COMMENT '纬度（WGS84，6 位小数）',
  location_source  VARCHAR(20)   NOT NULL DEFAULT 'MANUAL'          COMMENT 'GPS / MAP_PICK / MANUAL / SIMULATED',
  elevation        DECIMAL(8,2)  NULL                               COMMENT '海拔（米）',
  habitat          VARCHAR(100)  NULL                               COMMENT '生境描述',
  remark           VARCHAR(500)  NULL                               COMMENT '备注',
  create_by        BIGINT        NULL                               COMMENT '创建人',
  create_time      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by        BIGINT        NULL                               COMMENT '更新人',
  update_time      DATETIME      NULL DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted          TINYINT       NOT NULL DEFAULT 0                 COMMENT '0 正常 / 1 逻辑删除',
  PRIMARY KEY (id),
  UNIQUE KEY uk_site_code (site_code),
  KEY idx_site_area (area_id),
  KEY idx_site_org (org_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='样点';

-- =====================================================================
-- 自检：建完后应看到 5 张表
--   SHOW TABLES LIKE '%area%';
--   SHOW TABLES LIKE 'survey%';
-- =====================================================================


-- =====================================================================
-- 来自 sql/pending/M8-field.sql（组长已合并）
-- =====================================================================

-- 成员8 7张表评审稿；仅新增，不修改公共表。无物理外键。MySQL 8 / utf8mb4。

CREATE TABLE IF NOT EXISTS field_task (
  id BIGINT NOT NULL AUTO_INCREMENT,
  revision_of BIGINT NULL COMMENT '原成果任务ID；另建修订任务保留原证据',
  task_no VARCHAR(50) NOT NULL,
  name VARCHAR(120) NOT NULL,
  project_id BIGINT NOT NULL,
  org_id BIGINT NULL,
  work_area_id BIGINT NULL,
  survey_site_id BIGINT NULL,
  species_id BIGINT NULL,
  create_by BIGINT NOT NULL,
  leader_id BIGINT NOT NULL,
  executor_id BIGINT NULL,
  exec_type VARCHAR(40) NOT NULL,
  priority VARCHAR(40) NOT NULL,
  objective VARCHAR(1000) NOT NULL,
  requirements VARCHAR(2000) NOT NULL,
  start_time DATETIME NULL,
  end_time DATETIME NULL,
  status VARCHAR(40) NOT NULL DEFAULT 'DRAFT',
  plan_version INT NOT NULL DEFAULT 1,
  boundary_json LONGTEXT NULL,
  plan_snapshot LONGTEXT NULL,
  summary VARCHAR(4000) NULL,
  max_accuracy DOUBLE NOT NULL,
  min_audio INT NOT NULL,
  version INT NOT NULL DEFAULT 0,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_m8_task_no (task_no),
  KEY idx_m8_task_scope (org_id,deleted,status),
  KEY idx_m8_executor (executor_id,deleted,status),
  KEY idx_m8_area (work_area_id,deleted,start_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS task_plan_point (
  id BIGINT NOT NULL AUTO_INCREMENT,
  task_id BIGINT NULL,
  plan_version INT NOT NULL DEFAULT 1,
  name VARCHAR(120) NOT NULL,
  point_type VARCHAR(40) NOT NULL,
  sort_no INT NOT NULL,
  longitude DECIMAL(12,6) NOT NULL,
  latitude DECIMAL(12,6) NOT NULL,
  required_flag INT NOT NULL,
  arrival_radius DOUBLE NOT NULL,
  min_photos INT NOT NULL,
  instructions VARCHAR(1000) NOT NULL,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_m8_point (task_id,plan_version,sort_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS task_plan_line (
  id BIGINT NOT NULL AUTO_INCREMENT,
  task_id BIGINT NULL,
  plan_version INT NOT NULL DEFAULT 1,
  name VARCHAR(120) NOT NULL,
  coordinates_json LONGTEXT NOT NULL,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_m8_line (task_id,plan_version)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS task_flight_log (
  id BIGINT NOT NULL AUTO_INCREMENT,
  task_id BIGINT NULL,
  plan_version INT NOT NULL DEFAULT 1,
  user_id BIGINT NOT NULL,
  flight_no VARCHAR(50) NOT NULL,
  start_time DATETIME NULL,
  end_time DATETIME NULL,
  status VARCHAR(40) NOT NULL,
  notes VARCHAR(2000) NOT NULL,
  exception_reason VARCHAR(1000) NULL,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_m8_flight (task_id,plan_version,flight_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS point_check (
  id BIGINT NOT NULL AUTO_INCREMENT,
  task_id BIGINT NULL,
  point_id BIGINT NULL,
  plan_version INT NOT NULL DEFAULT 1,
  user_id BIGINT NOT NULL,
  longitude DECIMAL(12,6) NOT NULL,
  latitude DECIMAL(12,6) NOT NULL,
  coordinate_system VARCHAR(40) NOT NULL,
  location_source VARCHAR(40) NOT NULL,
  accuracy DOUBLE NOT NULL,
  located_at DATETIME NOT NULL,
  distance_meters DOUBLE NOT NULL,
  result VARCHAR(40) NOT NULL,
  reason VARCHAR(1000) NULL,
  approved_by BIGINT NULL,
  approval_reason VARCHAR(1000) NULL,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_m8_check (task_id,plan_version,point_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS task_acceptance (
  id BIGINT NOT NULL AUTO_INCREMENT,
  task_id BIGINT NULL,
  plan_version INT NOT NULL DEFAULT 1,
  user_id BIGINT NOT NULL,
  result VARCHAR(40) NOT NULL,
  opinion VARCHAR(2000) NOT NULL,
  evidence_json LONGTEXT NOT NULL,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_m8_accept (task_id,plan_version,create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS observation (
  id BIGINT NOT NULL AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  org_id BIGINT NULL,
  task_id BIGINT NULL,
  work_area_id BIGINT NULL,
  survey_site_id BIGINT NULL,
  point_id BIGINT NULL,
  flight_id BIGINT NULL,
  plan_version INT NOT NULL DEFAULT 1,
  species_id BIGINT NULL,
  individual_id BIGINT NULL COMMENT '关联个体库individual.id；历史记录/待鉴定/群体计数可为空',
  tentative_name VARCHAR(120) NOT NULL,
  observed_at DATETIME NOT NULL,
  quantity INT NOT NULL,
  habitat VARCHAR(300) NOT NULL,
  description VARCHAR(4000) NOT NULL,
  longitude DECIMAL(12,6) NOT NULL,
  latitude DECIMAL(12,6) NOT NULL,
  coordinate_system VARCHAR(40) NOT NULL,
  location_source VARCHAR(40) NOT NULL,
  source_type VARCHAR(40) NOT NULL,
  source_id BIGINT NULL,
  public_scope VARCHAR(40) NOT NULL,
  status VARCHAR(40) NOT NULL DEFAULT 'DRAFT',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_m8_obs_task (task_id,plan_version,deleted,status),
  KEY idx_m8_obs_user (user_id,deleted),
  KEY idx_m8_obs_species (species_id,deleted,status),
  KEY idx_m8_obs_individual (individual_id,deleted),
  UNIQUE KEY uk_m8_obs_source (source_type,source_id,user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- =====================================================================
-- 来自 sql/pending/M2-identify.sql（成员2 识图与文件，组长已合并）
-- =====================================================================

-- 成员2第二轮：图片最大20MB(20971520字节)、identify_task逻辑删除及观察source_id=identify_result.id已确认。
-- 其余未定接口见成员2文档；仅供组长评审，本轮未执行。
-- 可重复运行只创建缺失表，不清空数据；IF NOT EXISTS不升级已存在结构，结构不符时须人工评审迁移。
-- 不建库、不建物理外键、不修改其他成员表。individual不在本轮范围。
SET NAMES utf8mb4;

-- 文件元数据（本轮真实上传入库）
CREATE TABLE IF NOT EXISTS file_info (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  original_name VARCHAR(200) NOT NULL COMMENT '原始文件名，仅展示，不用于拼接存储路径',
  server_name VARCHAR(200) NOT NULL COMMENT 'UUID与实际格式后缀',
  server_path VARCHAR(300) NOT NULL COMMENT '相对于仓库外存储根目录的路径',
  file_type VARCHAR(100) NOT NULL COMMENT '服务端解析的MIME，不信任客户端',
  file_size BIGINT NOT NULL COMMENT '实际读取字节数；本轮图片最大20971520字节',
  media_type VARCHAR(10) NOT NULL DEFAULT 'IMAGE' COMMENT 'IMAGE/AUDIO/DOC；本轮仅IMAGE',
  uploader_id BIGINT NOT NULL COMMENT '上传者sys_user.id，取有效登录态',
  org_id BIGINT NULL DEFAULT NULL COMMENT '单位逻辑引用；本轮个人上传为空',
  access_scope VARCHAR(20) NOT NULL DEFAULT 'PRIVATE' COMMENT 'PUBLIC/AUTH/PRIVATE；本轮仅本人访问',
  sha256 CHAR(64) NOT NULL COMMENT '内容SHA256小写十六进制；非唯一，允许不同用户上传相同内容',
  image_width INT NULL DEFAULT NULL COMMENT '图片实际宽度，像素',
  image_height INT NULL DEFAULT NULL COMMENT '图片实际高度，像素',
  create_by BIGINT NULL DEFAULT NULL COMMENT '服务端记录创建人',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '数据库创建时间',
  update_by BIGINT NULL DEFAULT NULL COMMENT '服务端记录更新人',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '数据库更新时间',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '0正常1逻辑删除；删除行为待确认',
  PRIMARY KEY (id),
  UNIQUE KEY uk_m2_file_path (server_path),
  KEY idx_m2_file_owner (uploader_id, deleted, create_time, id),
  KEY idx_m2_file_hash (sha256)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='文件元数据（本轮真实上传入库）';

-- 文件业务关联（待跨模块确认biz_type）
CREATE TABLE IF NOT EXISTS file_relation (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  file_id BIGINT NOT NULL COMMENT '逻辑引用file_info.id',
  biz_type VARCHAR(30) NOT NULL COMMENT '业务类型：IDENTIFY_TASK/QUESTION/EXPERT_PROOF/POST/OBSERVATION；问题与补充材料统一用 QUESTION',
  biz_id BIGINT NOT NULL COMMENT '对应业务对象ID',
  create_by BIGINT NULL DEFAULT NULL COMMENT '服务端记录创建人',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '数据库创建时间',
  update_by BIGINT NULL DEFAULT NULL COMMENT '服务端记录更新人',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '数据库更新时间',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '0正常1逻辑删除；删除行为待确认',
  PRIMARY KEY (id),
  UNIQUE KEY uk_m2_file_biz (file_id, biz_type, biz_id),
  KEY idx_m2_relation_biz (biz_type, biz_id, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='文件业务关联（biz_type 统一口径见列注释）';

-- 图片与音频共用识别任务（本轮不创建识别任务）
-- 删除：仅本人且不存在任何identify_result时UPDATE deleted=1；有结果拒绝：已有识别结果，不能删除。
-- 禁止物理删除；结果写入和未来删除均需锁定同一任务行，避免并发穿透。
CREATE TABLE IF NOT EXISTS identify_task (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  task_no VARCHAR(40) NOT NULL COMMENT '服务端业务编号，不复用',
  submitter_id BIGINT NOT NULL COMMENT '提交者sys_user.id',
  task_type VARCHAR(30) NOT NULL COMMENT 'ANIMAL_ID/PLANT_ID/INDIVIDUAL_MATCH/UAV_COUNT/SOUND_ID',
  media_type VARCHAR(10) NOT NULL COMMENT 'IMAGE/AUDIO，与任务类型匹配',
  file_id BIGINT NOT NULL COMMENT '主输入file_info.id',
  call_mode VARCHAR(20) NOT NULL DEFAULT 'SIMULATED' COMMENT 'SIMULATED/REMOTE_API',
  status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/PROCESSING/SUCCESS/FAILED',
  request_time DATETIME NULL DEFAULT NULL COMMENT '服务器生成调用开始时间',
  finish_time DATETIME NULL DEFAULT NULL COMMENT '服务器生成结束时间',
  error_reason VARCHAR(500) NULL DEFAULT NULL COMMENT '脱敏失败说明',
  retry_count INT NOT NULL DEFAULT 0 COMMENT '失败重试次数，不得为负',
  org_id BIGINT NULL DEFAULT NULL COMMENT '单位逻辑引用',
  create_by BIGINT NULL DEFAULT NULL COMMENT '服务端记录创建人',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '数据库创建时间',
  update_by BIGINT NULL DEFAULT NULL COMMENT '服务端记录更新人',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '数据库更新时间',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '0正常1逻辑删除；仅本人且无任何识别结果可删除；禁止物理删除',
  PRIMARY KEY (id),
  UNIQUE KEY uk_m2_task_no (task_no),
  KEY idx_m2_task_owner (submitter_id, deleted, create_time, id),
  KEY idx_m2_task_state (status, deleted),
  KEY idx_m2_task_file (file_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='图片与音频共用识别任务（本轮不创建识别任务）';

-- 识别候选结果（只增不覆盖）
CREATE TABLE IF NOT EXISTS identify_result (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键；观察IDENTIFY来源source_id引用本ID',
  task_id BIGINT NOT NULL COMMENT '逻辑引用identify_task.id',
  rank_no INT NOT NULL DEFAULT 1 COMMENT '候选排名，从1开始；重试/批次唯一策略待确认',
  species_id BIGINT NULL DEFAULT NULL COMMENT '成员4物种逻辑引用，不伪造物种ID',
  individual_code VARCHAR(50) NULL DEFAULT NULL COMMENT '个体编号；individual不在本轮交付',
  score DECIMAL(5,4) NULL DEFAULT NULL COMMENT '置信度0至1',
  target_count INT NULL DEFAULT NULL COMMENT '无人机目标数，非负',
  boxes_json TEXT NULL DEFAULT NULL COMMENT 'JSON框坐标，坐标语义待算法接口确认',
  result_source VARCHAR(20) NOT NULL DEFAULT 'SIMULATED' COMMENT 'SIMULATED/MODEL/EXPERT；模拟结果显著标注',
  description VARCHAR(500) NULL DEFAULT NULL COMMENT '结论说明',
  create_by BIGINT NULL DEFAULT NULL COMMENT '服务端记录创建人',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '数据库创建时间',
  update_by BIGINT NULL DEFAULT NULL COMMENT '服务端记录更新人',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '数据库更新时间',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '0正常1逻辑删除；删除行为待确认',
  PRIMARY KEY (id),
  KEY idx_m2_result_task (task_id, rank_no, deleted),
  KEY idx_m2_result_species (species_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='识别候选结果（只增不覆盖）';

-- 专家已完成复核记录，不作为复核申请队列
CREATE TABLE IF NOT EXISTS verification (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  object_type VARCHAR(20) NOT NULL COMMENT 'OBSERVATION/IDENTIFY_TASK；跨模块对象语义待确认',
  object_id BIGINT NOT NULL COMMENT '被复核对象ID',
  expert_id BIGINT NOT NULL COMMENT '拟指专家sys_user.id，待与成员5确认',
  conclusion VARCHAR(20) NOT NULL COMMENT 'CONFIRMED/NEED_SUPPLEMENT/UNCERTAIN',
  opinion VARCHAR(1000) NULL DEFAULT NULL COMMENT '复核意见；需补充材料时业务必填',
  species_id BIGINT NULL DEFAULT NULL COMMENT '确认物种逻辑引用',
  before_snapshot TEXT NULL DEFAULT NULL COMMENT '复核前信息快照，不覆盖机器结果',
  verify_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '服务器生成复核时间',
  create_by BIGINT NULL DEFAULT NULL COMMENT '服务端记录创建人',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '数据库创建时间',
  update_by BIGINT NULL DEFAULT NULL COMMENT '服务端记录更新人',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '数据库更新时间',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '0正常1逻辑删除；删除行为待确认',
  PRIMARY KEY (id),
  KEY idx_m2_verify_object (object_type, object_id, deleted),
  KEY idx_m2_verify_expert (expert_id, verify_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='专家已完成复核记录，不作为复核申请队列';

-- =====================================================================
-- 来自 sql/pending/M4-species.sql（成员4，组长已合并）
-- 说明：maintainer_id 为组长按基线补回的维护专家字段
-- =====================================================================

-- =====================================================================
-- 【成员4 物种知识模块】M4-species.sql（第一轮）
-- 内容：分类树 taxon_node + 物种档案 species 两张表 DDL
-- 约定（遵循 sql/pending/README.md 与全组基线）：
--   1) 不改 ../01-schema.sql，由组长评审后统一合并
--   2) 不建库、不建物理外键；species_id / taxon_node_id 均为逻辑引用
--   3) 可重复执行：IF NOT EXISTS 只创建缺失表，不清空已有数据；
--      结构不符时须人工评审迁移，不做自动升级
--   4) 显式 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci
--      （避免与库默认 0900 规则混排，见 2026-12-01 组长合并说明）
-- 被引用方（本表是全组 species_id 真值来源）：
--   identify_result.species_id / observation.species_id /
--   field_task.species_id / verification.species_id -> species.id
-- 配套数据脚本：M4-species-data.sql（分类树 + 10 条物种：动物 5 + 植物 5）
-- 字段字典 / 约束 / 删除策略：成员4/2026-12-02/字段字典.md
-- =====================================================================

-- 1. 生物分类树节点（界-门-纲-目-科-属-种 七级；"种"级叶节点挂 species.id）
--    防成环：不建物理外键，新增/移动节点时 Service 层向上遍历 parent_id，
--    命中自身则拒绝；删除时存在子节点或关联物种则拒绝（见字段字典删除策略）
CREATE TABLE IF NOT EXISTS taxon_node (
  id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  parent_id   BIGINT       NULL DEFAULT NULL COMMENT '父节点ID(taxon_node.id)；NULL=根节点(界)',
  name_cn     VARCHAR(100) NOT NULL COMMENT '中文分类名',
  name_latin  VARCHAR(150) NULL DEFAULT NULL COMMENT '拉丁名',
  rank_level  VARCHAR(20)  NOT NULL COMMENT '分类等级：KINGDOM/PHYLUM/CLASS/ORDER/FAMILY/GENUS/SPECIES',
  root_type   VARCHAR(10)  NOT NULL COMMENT '所属大树：ANIMAL/PLANT',
  source      VARCHAR(200) NULL DEFAULT NULL COMMENT '分类体系来源(如《中国植物志》)',
  sort_no     INT          NOT NULL DEFAULT 0 COMMENT '同级排序号，小在前',
  species_id  BIGINT       NULL DEFAULT NULL COMMENT '种级叶节点挂接的物种ID(species.id)；非叶节点为NULL',
  create_by   BIGINT       NULL DEFAULT NULL COMMENT '创建人(sys_user.id)',
  create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by   BIGINT       NULL DEFAULT NULL COMMENT '更新人(sys_user.id)',
  update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted     TINYINT      NOT NULL DEFAULT 0 COMMENT '0正常 1逻辑删除',
  PRIMARY KEY (id),
  KEY idx_m4_taxon_parent (parent_id, deleted),
  KEY idx_m4_taxon_name (name_cn),
  KEY idx_m4_taxon_root (root_type, rank_level),
  KEY idx_m4_taxon_species (species_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='生物分类树节点(界-门-纲-目-科-属-种)';

-- 2. 物种档案（12 个业务字段 + 5 个通用审计字段，审计字段为全组约定必带）
--    identify_result / observation / field_task / verification 的
--    species_id 逻辑引用本表 id；有历史关联的物种只允许逻辑删除或下架(OFFLINE)
CREATE TABLE IF NOT EXISTS species (
  id               BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键；识别结果/观察/任务/复核等 species_id 的引用目标',
  taxon_node_id    BIGINT       NULL DEFAULT NULL COMMENT '分类树种级叶节点ID(taxon_node.id)，逻辑引用',
  name_cn          VARCHAR(100) NOT NULL COMMENT '中文名',
  name_latin       VARCHAR(150) NULL DEFAULT NULL COMMENT '拉丁学名',
  category         VARCHAR(10)  NOT NULL COMMENT '物种类别：ANIMAL/PLANT/OTHER(状态字典§2)',
  class_path       VARCHAR(300) NULL DEFAULT NULL COMMENT '完整分类路径快照：界>门>纲>目>科>属>种，用>分隔',
  habitat          VARCHAR(500) NULL DEFAULT NULL COMMENT '生境',
  morphology       TEXT         NULL COMMENT '形态特征',
  intro            TEXT         NULL COMMENT '简介',
  protection_level VARCHAR(50)  NULL DEFAULT NULL COMMENT '保护等级；仅有明确来源时录入(国家一级/国家二级/三有名录)，否则为空',
  source           VARCHAR(300) NULL DEFAULT NULL COMMENT '资料来源',
  cover_image      VARCHAR(200) NULL DEFAULT NULL COMMENT '封面配图路径（静态资源，仅存路径不存文件）',
  maintainer_id    BIGINT       NULL DEFAULT NULL COMMENT '维护专家(sys_user.id，逻辑引用)；NULL 表示暂无指定维护人',
  audit_status     VARCHAR(20)  NOT NULL DEFAULT 'APPROVED' COMMENT '审核状态：PENDING/APPROVED/REJECTED/OFFLINE(状态字典§2)',
  create_by        BIGINT       NULL DEFAULT NULL COMMENT '创建人(sys_user.id)',
  create_time      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by        BIGINT       NULL DEFAULT NULL COMMENT '更新人(sys_user.id)',
  update_time      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted          TINYINT      NOT NULL DEFAULT 0 COMMENT '0正常 1逻辑删除',
  PRIMARY KEY (id),
  KEY idx_m4_species_taxon (taxon_node_id),
  KEY idx_m4_species_name (name_cn),
  KEY idx_m4_species_latin (name_latin),
  KEY idx_m4_species_cat (category, audit_status, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='物种档案';

-- =====================================================================
-- 来自 sql/pending/M4-knowledge.sql（成员4 第二批：知识/收藏/样本）
-- =====================================================================

-- =====================================================================
-- 【成员4 物种知识模块】M4-knowledge.sql（第二批：知识实体/关系/收藏/样本/样本观察）
-- 内容：knowledge_entity、knowledge_relation、species_favorite、
--       species_sample、sample_observation 五张表 DDL
-- 约定（遵循 sql/pending/README.md 与全组基线）：
--   1) 不改 ../01-schema.sql，由组长评审后统一合并
--   2) 不建库、不建物理外键；所有 *_id 均为逻辑引用（见各列注释）
--   3) 可重复执行：IF NOT EXISTS 只创建缺失表，不清空已有数据
--   4) 显式 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci
-- 组长裁定②两点落实：
--   a) knowledge_entity 同时提供 species_id / taxon_node_id 两个挂接列，
--      "都允许"，业务规则为至多填一项（见字段字典约束清单）
--   b) species_sample.species_id 逻辑引用 species.id（真值 1-30），
--      样本文件走 file_info（成员2 表，逻辑引用），file_id 唯一防重复计数
-- 配套数据脚本：M4-knowledge-data.sql（15 实体 + 20 三元组 + 收藏种子）
-- 字段字典 / 约束 / 删除策略：成员4/2026-12-02/字段字典.md
-- =====================================================================

-- 1. 知识实体（生境/食物/行为/地区等非分类实体；可挂接物种或分类节点）
CREATE TABLE IF NOT EXISTS knowledge_entity (
  id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  entity_type   VARCHAR(30)  NOT NULL COMMENT '实体类型：HABITAT/FOOD/BEHAVIOR/REGION/OTHER',
  name          VARCHAR(100) NOT NULL COMMENT '实体名称',
  intro         TEXT         NULL COMMENT '实体简介',
  species_id    BIGINT       NULL DEFAULT NULL COMMENT '挂接物种(species.id逻辑引用)；与taxon_node_id至多填一项',
  taxon_node_id BIGINT       NULL DEFAULT NULL COMMENT '挂接分类节点(taxon_node.id逻辑引用)；与species_id至多填一项',
  source        VARCHAR(200)  NULL DEFAULT NULL COMMENT '资料来源',
  create_by     BIGINT       NULL DEFAULT NULL COMMENT '创建人(sys_user.id)',
  create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by     BIGINT       NULL DEFAULT NULL COMMENT '更新人(sys_user.id)',
  update_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted       TINYINT      NOT NULL DEFAULT 0 COMMENT '0正常 1逻辑删除',
  PRIMARY KEY (id),
  KEY idx_m4_ke_type (entity_type, deleted),
  KEY idx_m4_ke_name (name),
  KEY idx_m4_ke_species (species_id),
  KEY idx_m4_ke_taxon (taxon_node_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='知识实体(生境/食物/行为/地区等)';

-- 2. 知识关系三元组（主体-关系-客体，两侧均可回溯到真实 ID）
--    主体/客体类型三选一：SPECIES(species.id) / ENTITY(knowledge_entity.id) / OBSERVATION(observation.id,成员8)
CREATE TABLE IF NOT EXISTS knowledge_relation (
  id             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  subject_type   VARCHAR(20)  NOT NULL COMMENT '主体类型：SPECIES/ENTITY/OBSERVATION',
  subject_ref_id BIGINT       NOT NULL COMMENT '主体对象真实ID(按subject_type解释)',
  relation_type  VARCHAR(30)  NOT NULL COMMENT '关系类型：栖息于/取食/分布于/行为/关联观察等(取值见字段字典)',
  object_type    VARCHAR(20)  NOT NULL COMMENT '客体类型：SPECIES/ENTITY/OBSERVATION',
  object_ref_id  BIGINT       NOT NULL COMMENT '客体对象真实ID(按object_type解释)',
  relation_desc  VARCHAR(300) NULL DEFAULT NULL COMMENT '关系补充说明',
  source         VARCHAR(200) NULL DEFAULT NULL COMMENT '资料来源',
  audit_status   VARCHAR(20)  NOT NULL DEFAULT 'APPROVED' COMMENT 'PENDING/APPROVED/REJECTED',
  create_by      BIGINT       NULL DEFAULT NULL COMMENT '创建人(sys_user.id)',
  create_time    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by      BIGINT       NULL DEFAULT NULL COMMENT '更新人(sys_user.id)',
  update_time    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted        TINYINT      NOT NULL DEFAULT 0 COMMENT '0正常 1逻辑删除',
  PRIMARY KEY (id),
  KEY idx_m4_kr_subject (subject_type, subject_ref_id, deleted),
  KEY idx_m4_kr_object (object_type, object_ref_id, deleted),
  KEY idx_m4_kr_type (relation_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='知识关系三元组(主体-关系-客体)';

-- 3. 物种收藏（重复收藏返回已收藏；取消收藏置 deleted=1，重新收藏时恢复 deleted=0）
CREATE TABLE IF NOT EXISTS species_favorite (
  id          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
  user_id     BIGINT   NOT NULL COMMENT '收藏人(sys_user.id逻辑引用)',
  species_id  BIGINT   NOT NULL COMMENT '物种(species.id逻辑引用，真值1-30)',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '收藏时间',
  deleted     TINYINT  NOT NULL DEFAULT 0 COMMENT '0有效 1已取消；重新收藏走恢复而非新插',
  PRIMARY KEY (id),
  UNIQUE KEY uk_m4_fav_user_species (user_id, species_id),
  KEY idx_m4_fav_species (species_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='物种收藏';

-- 4. 物种样本（一份媒体一条样本，file_id 唯一，防止重复计数）
--    删除策略：有鉴定/观察/任务关联的样本禁止物理删除，只允许逻辑删除
CREATE TABLE IF NOT EXISTS species_sample (
  id             BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  file_id        BIGINT      NOT NULL COMMENT '媒体文件(file_info.id逻辑引用，成员2)；一份媒体仅一条样本',
  species_id     BIGINT      NULL DEFAULT NULL COMMENT '关联物种(species.id逻辑引用，真值1-30)；NULL=待鉴定',
  media_type     VARCHAR(10) NOT NULL COMMENT '样本介质：IMAGE/AUDIO/VIDEO(状态字典§2)',
  sample_status  VARCHAR(20) NOT NULL DEFAULT 'UNIDENTIFIED' COMMENT 'UNIDENTIFIED/IDENTIFIED(状态字典§2)',
  source_type    VARCHAR(20) NOT NULL DEFAULT 'MANUAL' COMMENT '样本来源：IDENTIFY/OBSERVATION/MANUAL/UAV',
  observation_id BIGINT      NULL DEFAULT NULL COMMENT '来源观察记录(observation.id逻辑引用，成员8)',
  task_id        BIGINT      NULL DEFAULT NULL COMMENT '来源野外任务(field_task.id逻辑引用，成员8)',
  work_area_id   BIGINT      NULL DEFAULT NULL COMMENT '采集作业区(work_area.id逻辑引用，成员7)',
  org_id         BIGINT      NULL DEFAULT NULL COMMENT '所属单位(sys_org.id逻辑引用)',
  collect_time   DATETIME    NULL DEFAULT NULL COMMENT '采集时间',
  audit_status   VARCHAR(20) NOT NULL DEFAULT 'APPROVED' COMMENT 'PENDING/APPROVED/REJECTED(状态字典§2)',
  creator_id     BIGINT      NOT NULL COMMENT '创建人(sys_user.id)',
  create_by      BIGINT      NULL DEFAULT NULL COMMENT '创建人(sys_user.id)',
  create_time    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by      BIGINT      NULL DEFAULT NULL COMMENT '更新人(sys_user.id)',
  update_time    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted        TINYINT     NOT NULL DEFAULT 0 COMMENT '0正常 1逻辑删除；有历史关联禁止物理删除',
  PRIMARY KEY (id),
  UNIQUE KEY uk_m4_sample_file (file_id),
  KEY idx_m4_ss_species (species_id, media_type, deleted),
  KEY idx_m4_ss_obs (observation_id),
  KEY idx_m4_ss_task (task_id),
  KEY idx_m4_ss_area (work_area_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='物种样本(一份媒体一条样本)';

-- 5. 样本观察（对同一样本的多次观察/复听标注留痕）
--    语义：一条 sample_observation = 某人某时刻对某样本的一次观察记录；
--    可选关联 observation(成员8) 表示该标注来自哪条观察记录，独立复听标注可为 NULL。
--    用途：音频样本多次复听标注、图像样本多次复核意见留痕（与 verification 分开：
--    verification 是专家对观察/识别任务的正式复核，本表是样本维度的过程记录）
CREATE TABLE IF NOT EXISTS sample_observation (
  id             BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
  sample_id      BIGINT        NOT NULL COMMENT '样本(species_sample.id逻辑引用)',
  observation_id BIGINT        NULL DEFAULT NULL COMMENT '关联观察记录(observation.id逻辑引用，成员8)；独立标注可为NULL',
  user_id        BIGINT        NOT NULL COMMENT '观察人(sys_user.id)',
  observed_at    DATETIME      NOT NULL COMMENT '观察时间',
  content        VARCHAR(1000) NOT NULL COMMENT '观察内容/标注说明',
  create_by      BIGINT        NULL DEFAULT NULL COMMENT '创建人(sys_user.id)',
  create_time    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by      BIGINT        NULL DEFAULT NULL COMMENT '更新人(sys_user.id)',
  update_time    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted        TINYINT       NOT NULL DEFAULT 0 COMMENT '0正常 1逻辑删除',
  PRIMARY KEY (id),
  KEY idx_m4_so_sample (sample_id, observed_at),
  KEY idx_m4_so_user (user_id),
  KEY idx_m4_so_obs (observation_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='样本观察记录(同一样本多次观察留痕)';

-- =====================================================================
-- 来自 sql/pending/M2-individual.sql（成员2 个体库，组长已合并）
-- =====================================================================

-- 成员2 individual 个体库 DDL 审查草案，交付批次2026-12-03。
-- 本轮只生成文件，未执行DDL/DML。正式schema不改，由组长评审后安排迁移。
-- 基于origin/main ce3c4eb核对；无物理外键，不创建/修改observation。
-- 单位内管理：org_id NOT NULL，不接受NULL/0代替真实单位；个人无单位个体暂不支持。
-- UNIQUE(org_id,individual_code)不含deleted，逻辑删除后编号仍保留。
-- IF NOT EXISTS只防止重复建表，不自动升级或修复已存在表。

CREATE TABLE IF NOT EXISTS individual (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '个体主键',
  individual_code VARCHAR(50) NOT NULL COMMENT '单位内个体编号；与org_id组合唯一，逻辑删除后保留编号',
  individual_name VARCHAR(100) NULL DEFAULT NULL COMMENT '个体名称或展示别名，可空',
  species_id BIGINT NOT NULL COMMENT '物种逻辑引用species.id，由成员4维护真值',
  org_id BIGINT NOT NULL COMMENT '所属单位逻辑引用sys_org.id，不允许NULL或虚构单位',
  area_id BIGINT NULL DEFAULT NULL COMMENT '所在区域逻辑引用work_area.id；未知区域为空，同单位校验由Service执行',
  feature_description VARCHAR(1000) NULL DEFAULT NULL COMMENT '人工记录的个体辨识特征，不表示真实AI特征模型',
  remark VARCHAR(500) NULL DEFAULT NULL COMMENT '个体档案补充说明',
  create_by BIGINT NULL DEFAULT NULL COMMENT '创建人逻辑引用sys_user.id，由登录态取得',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '数据库生成创建时间',
  update_by BIGINT NULL DEFAULT NULL COMMENT '更新人逻辑引用sys_user.id，由登录态取得',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '数据库生成更新时间',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '0正常1逻辑删除；不提供物理删除，保留历史编号',
  PRIMARY KEY (id),
  UNIQUE KEY uk_m2_individual_org_code (org_id, individual_code),
  KEY idx_m2_individual_species (species_id, deleted),
  KEY idx_m2_individual_area (area_id, deleted),
  KEY idx_m2_individual_org_list (org_id, deleted, create_time, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='成员2单位内动物个体库（设计草案）';

-- =====================================================================
-- 公告（任务书 8(1)：系统管理员维护公告）
-- 2026-12-05 新增：面向全站的公告板，与"站内通知 notification"区分：
--   notification 是发给某个用户的消息；announcement 是管理员发布的公共公告。
-- =====================================================================
CREATE TABLE announcement (
  id           BIGINT       NOT NULL AUTO_INCREMENT,
  title        VARCHAR(120) NOT NULL,
  content      TEXT         NOT NULL,
  status       VARCHAR(20)  NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT/PUBLISHED/OFFLINE',
  publish_time DATETIME     DEFAULT NULL,
  create_by    BIGINT       DEFAULT NULL,
  create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_by    BIGINT       DEFAULT NULL,
  update_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted      TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_announcement_status (status, deleted, publish_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='全站公告';

-- =====================================================================
-- 以下 4 张表原在 sql/pending，2026-12-23 并入本文件（完整建表）
-- =====================================================================
-- 知音个人列表的删除记录（已有任务、结果及附件仍可供关联业务读取）
CREATE TABLE audio_list_removal (
    owner_id BIGINT NOT NULL,
    record_type VARCHAR(10) NOT NULL,
    record_id BIGINT NOT NULL,
    removed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (owner_id, record_type, record_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- 社区帖子图片（任务书 6(1)「填写标题、正文并上传图片」）
CREATE TABLE post_image (
    id          BIGINT NOT NULL AUTO_INCREMENT,
    post_id     BIGINT NOT NULL,
    file_id     BIGINT NOT NULL,
    uploader_id BIGINT NULL,
    sort_no     INT    NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_pi_post (post_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='帖子图片';

-- 已发布帖子的修订流程
CREATE TABLE post_revision (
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

-- 物种知识建议（专家提交 / 管理员审核）
CREATE TABLE species_suggestion (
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

