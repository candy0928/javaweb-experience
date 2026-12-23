-- =====================================================================
-- 森知平台 一键初始化脚本（重置 + 建表 + 初始数据）
-- 用法：mysql -uroot -p123456 < sql/init-all.sql
-- 说明：会先 DROP DATABASE senzhi（清空现有库），再建 54 张表并写入演示数据；
--       各演示账号口令统一为 123456。
-- =====================================================================

-- =====================================================================
-- 00-reset.sql  —— 一键清库重来（演示前救命用）
-- 作用：删除整个 senzhi 库。之后重新执行 01-schema.sql、02-init-data.sql
-- 用法：mysql -uroot -p123456 < sql/00-reset.sql
--
-- 注意：建库时显式指定 COLLATE=utf8mb4_general_ci。
--       MySQL 8 默认是 utf8mb4_0900_ai_ci，若库默认与建表语句不一致，
--       跨模块比较字段会报 Illegal mix of collations（2026-12-01 已踩）。
-- =====================================================================
DROP DATABASE IF EXISTS senzhi;
CREATE DATABASE senzhi
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_general_ci;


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



-- =====================================================================
-- 02-init-data.sql  —— 骨架初始化数据（可重复执行）
-- 口令统一 123456，摘要 = SHA-256("123456" + "senzhi2026")
-- 用法：mysql -uroot -p123456 < sql/02-init-data.sql
-- =====================================================================
SET NAMES utf8mb4;
USE senzhi;

DELETE FROM sys_role_func;
DELETE FROM sys_func;
DELETE FROM sys_user_role;
DELETE FROM sys_role;
DELETE FROM sys_user;
ALTER TABLE sys_role AUTO_INCREMENT = 1;
ALTER TABLE sys_user AUTO_INCREMENT = 1;
ALTER TABLE sys_user_role AUTO_INCREMENT = 1;

-- ---------- 角色 ----------
INSERT INTO sys_role (id, role_code, role_name, is_super, perm_flags, remark) VALUES
(1, 'USER',         '注册用户',  0, 'IDENTIFY,FAVORITE,OBSERVE,POST,ASK,CHAT', '自行注册'),
(2, 'EXPERT',       '专家',      0, 'VERIFY,EXPERT_REPLY,SPECIES_SUGGEST',     '申请后管理员审核'),
(3, 'FIELD_WORKER', '作业人员',  0, 'TASK_EXEC,OBSERVE_FIELD',                 '单位管理者建立成员关系'),
(4, 'ORG_MANAGER',  '单位管理者', 0, 'ORG_MEMBER,PROJECT,AREA,TASK_MANAGE,ACCEPT,EXPORT', '仅本单位数据'),
(5, 'ADMIN',        '系统管理员', 0, 'USER_ADMIN,ROLE_GRANT,ORG_MEMBER,CONTENT_AUDIT,SPECIES_MANAGE,CONTENT_PUBLISH,LOG,CONFIG,EXPERT_DISPATCH,EXPERT_CLOSE',    '初始化脚本创建'),
(6, 'SUPER_ADMIN',  '超级管理员', 1, '*',                                       'is_super=1，禁止公开注册获得');

-- ---------- 用户（口令均为 123456） ----------
INSERT INTO sys_user (id, account, password_hash, real_name, email, status,
                      security_question, security_answer_hash, create_by) VALUES
(1, 'superadmin',
 '68a654c030a48120c6065dce9d9a3ed207a397edc42bda775a5ca336ae1e2b2d',
 '超级管理员', 'superadmin@bjfu.edu.cn', 'ENABLED',
 '你的学校简称', '65d1124bf2dedbe3539f2dd9dff8c0b47665574b9c8d907fad815f01e4fc5454', NULL),
(2, 'admin01',
 '68a654c030a48120c6065dce9d9a3ed207a397edc42bda775a5ca336ae1e2b2d',
 '内容管理员', 'admin01@bjfu.edu.cn', 'ENABLED',
 '你的学校简称', '65d1124bf2dedbe3539f2dd9dff8c0b47665574b9c8d907fad815f01e4fc5454', 1),
(3, 'user01',
 '68a654c030a48120c6065dce9d9a3ed207a397edc42bda775a5ca336ae1e2b2d',
 '林小知', 'user01@bjfu.edu.cn', 'ENABLED',
 '你的学校简称', '65d1124bf2dedbe3539f2dd9dff8c0b47665574b9c8d907fad815f01e4fc5454', NULL);

-- ---------- 用户角色 ----------
-- RBAC 权限字典（原 M9 脚本，已并入初始化）
INSERT INTO sys_func(func_code, func_name, module) VALUES
('IDENTIFY','识图','识别'),
('FAVORITE','收藏','知识'),
('OBSERVE','观察记录','观察'),
('POST','社区发帖','社区'),
('ASK','提问','问答'),
('CHAT','智能问答','问答'),
('VERIFY','物种复核','专家'),
('EXPERT_REPLY','专家答复','专家'),
('SPECIES_SUGGEST','物种知识建议','专家'),
('EXPERT_DISPATCH','专家问题分派','专家'),
('EXPERT_CLOSE','专家问题关闭','专家'),
('TASK_EXEC','现场任务执行','野外'),
('OBSERVE_FIELD','野外观察采集','野外'),
('ORG_MEMBER','单位成员管理','单位'),
('PROJECT','项目管理','单位'),
('AREA','作业区管理','单位'),
('TASK_MANAGE','任务分派','野外'),
('ACCEPT','任务验收','野外'),
('EXPORT','成果统计与导出','野外'),
('USER_ADMIN','账号管理','系统'),
('ROLE_GRANT','角色授权','系统'),
('CONTENT_AUDIT','内容审核','社区'),
('SPECIES_MANAGE','物种资料管理','知识'),
('CONTENT_PUBLISH','内容发布','知识'),
('LOG','操作日志','系统'),
('CONFIG','接口配置','系统');

-- 身份-权限：从角色 perm_flags 拆分（超管 is_super=1 不落行，靠代码全量放行）
INSERT INTO sys_role_func(role_id, func_id)
SELECT DISTINCT r.id, f.id
FROM sys_role r
JOIN sys_func f ON FIND_IN_SET(f.func_code, REPLACE(r.perm_flags, ' ', '')) > 0
WHERE r.is_super = 0;
-- 超管同样落行，便于「身份与权限」页展示和配置（代码仍默认全量放行）
INSERT INTO sys_role_func(role_id, func_id)
SELECT r.id, f.id FROM sys_role r JOIN sys_func f WHERE r.role_code = 'SUPER_ADMIN';

INSERT INTO sys_user_role (user_id, role_id, status, grant_by, grant_time) VALUES
(1, 6, 'ACTIVE', 1, NOW()),
(2, 5, 'ACTIVE', 1, NOW()),
(3, 1, 'ACTIVE', NULL, NOW());

-- ---------- 校验 ----------
SELECT 'roles' AS item, COUNT(*) AS cnt FROM sys_role
UNION ALL SELECT 'users', COUNT(*) FROM sys_user
UNION ALL SELECT 'user_roles', COUNT(*) FROM sys_user_role;

SET NAMES utf8mb4 COLLATE utf8mb4_general_ci;

-- =====================================================================
-- ---------- 单位（成员1 提供；成员7/8 的任务与区域用 org_id=1/2 引用）----------
DELETE FROM sys_org;
ALTER TABLE sys_org AUTO_INCREMENT = 1;
INSERT INTO sys_org (id, org_name, org_code, intro, contact, status, create_by) VALUES
(1, '北京林业大学林学院', 'ORG-BJFU-LX', '甲单位：教学科研单位，负责物种鉴定与知识审核', '010-62338100', 'ACTIVE', 1),
(2, '松山国家级自然保护区管理处', 'ORG-SS-PA', '乙单位：保护区管理单位，负责任务发布与数据采集', '010-69112000', 'ACTIVE', 1);

-- 成员5 问答会话种子（2 条会话）
-- 来源：sql/pending/M5-qa-expert-data.sql
-- =====================================================================
-- 成员5最小竖切初始化数据；调用方显式选择独立测试库，无USE/建库/清空。
-- 前置：组长公共初始化已在该测试库完成，存在有效user01/admin01账号。
-- 只写成员5表，不读写sys_user_role/notification/biz_history，不创建公共表。
-- 本轮种子为最小会话验收；不伪造专家资格、知识引用或专家答复。
-- 950500001/950500002为本脚本保留演示ID；重复执行不覆盖既有行。
SET NAMES utf8mb4 COLLATE utf8mb4_general_ci;
SET @m5_demo_user_id = (SELECT id FROM sys_user WHERE account='user01' AND deleted=0 AND status='ENABLED');
SET @m5_demo_admin_id = (SELECT id FROM sys_user WHERE account='admin01' AND deleted=0 AND status='ENABLED');
START TRANSACTION;
INSERT INTO chat_session (id,user_id,title)
SELECT 950500001,@m5_demo_user_id,'成员5：我的首个问答会话'
WHERE NOT EXISTS (SELECT 1 FROM chat_session WHERE id=950500001);
INSERT INTO chat_session (id,user_id,title)
SELECT 950500002,@m5_demo_admin_id,'成员5：其他用户的隔离会话'
WHERE NOT EXISTS (SELECT 1 FROM chat_session WHERE id=950500002);
COMMIT;
-- 关联检查和种子验收由同目录交付说明/测试记录给出；不存在跨模块引用时不造ref_id。


-- =====================================================================
-- 成员6 社区种子（10 帖 / 5 评论 / 6 点赞 / 3 举报 / 9 审核）
-- 来源：sql/pending/M6-community-data.sql
-- =====================================================================
-- 待组长合并。仅供初始化部署和隔离课程演示库，禁止作为业务删数据入口。
-- 完整系统重新初始化前，仅在明确允许清空数据的开发或演示环境执行 sql/00-reset.sql。
-- 00-reset.sql 会删除整个固定名称的 senzhi 数据库。执行前确认目标实例，禁止用于须保留真实业务数据的环境。
-- 重置后依次执行 sql/01-schema.sql、sql/02-init-data.sql；社区 SQL 尚未合入公共脚本时，
-- 在同一目标库再依次执行 sql/pending/M6-community.sql、sql/pending/M6-community-data.sql，避免重复导入。
-- CROSS_MODULE_REVIEW_REQUIRED 表示保护性跳过。即使客户端返回 0，也须看到 COMMITTED 才算重置成功。
-- 必须在应用停写的窗口，用新的 mysql 批处理连接执行整个文件。
-- 使用 UTF-8 客户端（--default-character-set=utf8mb4）、--skip-reconnect，关闭 --force。
-- SQL 出错即终止并断开，未提交的 InnoDB 事务由服务器回滚。
-- 临时表在连接关闭后释放。只有输出 COMMITTED 才表示本次重置成功。

SET NAMES utf8mb4 COLLATE utf8mb4_general_ci;
SET SESSION autocommit = 0;
SET @m6_ok = 0;
SET @m6_lock_name = SHA2(CONCAT('M6-community:', DATABASE()), 256);
SET @m6_lock = GET_LOCK(@m6_lock_name, 0);

START TRANSACTION;

SET @seed_super = (SELECT id FROM sys_user WHERE account = 'superadmin' AND deleted = 0 AND status = 'ENABLED');
SET @seed_admin = (SELECT id FROM sys_user WHERE account = 'admin01' AND deleted = 0 AND status = 'ENABLED');
SET @seed_user = (SELECT id FROM sys_user WHERE account = 'user01' AND deleted = 0 AND status = 'ENABLED');
SET @seed_ready = (@seed_super IS NOT NULL AND @seed_admin IS NOT NULL AND @seed_user IS NOT NULL);

-- 同一份种子定义用于识别原记录和重新插入，seed_no 只用于检测重复匹配。
CREATE TEMPORARY TABLE m6_seed_post ENGINE=InnoDB AS
SELECT ROW_NUMBER() OVER () AS seed_no, seed.*
FROM (
  SELECT 'member6-community-demo-01' AS demo_key, @seed_user AS author_id, 'OBSERVATION_NOTE' AS category, '校园林缘观察记录示例' AS title, '课程演示：记录地点类型、天气与观察方法。' AS content, 'PUBLISHED' AS status, '2026-01-02 10:00:00' AS publish_time, NULL AS review_opinion
  UNION ALL SELECT 'member6-community-demo-02', @seed_admin, 'SCIENCE', '如何记录树叶特征', '课程演示：先观察叶序，再记录叶缘和叶脉。', 'PUBLISHED', '2026-01-02 10:00:00', NULL
  UNION ALL SELECT 'member6-community-demo-03', @seed_user, 'ASK_ID', '林缘植物求鉴定示例', '课程演示：求鉴定时描述株高、叶形和生境。', 'PUBLISHED', '2026-01-03 10:00:00', NULL
  UNION ALL SELECT 'member6-community-demo-04', @seed_user, 'SCIENCE', '野外拍照与生境信息', '课程演示：记录生境时避免公开敏感点位。', 'PUBLISHED', '2026-01-03 10:00:00', NULL
  UNION ALL SELECT 'member6-community-demo-05', @seed_super, 'OBSERVATION_NOTE', '雨后样线记录模板', '课程演示：区分现场记录与后续补记。', 'PUBLISHED', '2026-01-04 10:00:00', NULL
  UNION ALL SELECT 'member6-community-demo-06', @seed_user, 'ASK_ID', '待审的枝叶鉴定问题', '课程演示：待审核的鉴定问题，未关联任何观察记录。', 'REVIEW', NULL, NULL
  UNION ALL SELECT 'member6-community-demo-07', @seed_user, 'SCIENCE', '待审的样方入门说明', '课程演示：待审核的科普分享。', 'REVIEW', NULL, NULL
  UNION ALL SELECT 'member6-community-demo-08', @seed_user, 'OBSERVATION_NOTE', '已驳回的观察笔记示例', '课程演示：模拟记录缺少可核对的观察条件。', 'REJECTED', NULL, '请补充观察条件'
  UNION ALL SELECT 'member6-community-demo-09', @seed_user, 'SCIENCE', '已下架的科普示例', '课程演示：模拟曾发布后下架的科普内容。', 'OFFLINE', '2026-01-03 10:00:00', '资料需要更正'
  UNION ALL SELECT 'member6-community-demo-10', @seed_user, 'ASK_ID', '未提交的求鉴定草稿', '课程演示：草稿仅供作者完善。', 'DRAFT', NULL, NULL
) AS seed;

CREATE TEMPORARY TABLE m6_seed_post_comment ENGINE=InnoDB AS
SELECT ROW_NUMBER() OVER () AS seed_no, seed.*
FROM (
  SELECT 'member6-community-demo-01' AS demo_key, @seed_super AS user_id, '记录格式便于复核。' AS content, 'PUBLISHED' AS status, '2026-01-11 10:00:00' AS create_time
  UNION ALL SELECT 'member6-community-demo-02', @seed_user, '能否加一份叶形记录表？', 'PUBLISHED', '2026-01-12 10:00:00'
  UNION ALL SELECT 'member6-community-demo-03', @seed_admin, '请补充叶片背面特征。', 'PUBLISHED', '2026-01-13 10:00:00'
  UNION ALL SELECT 'member6-community-demo-04', @seed_user, '课程演示用的隐藏评论。', 'OFFLINE', '2026-01-14 10:00:00'
  UNION ALL SELECT 'member6-community-demo-09', @seed_super, '课程演示：下架前已有的评论。', 'PUBLISHED', '2026-01-15 10:00:00'
) AS seed;

CREATE TEMPORARY TABLE m6_seed_post_like ENGINE=InnoDB AS
SELECT ROW_NUMBER() OVER () AS seed_no, seed.*
FROM (
  SELECT 'member6-community-demo-01' AS demo_key, @seed_admin AS user_id, 0 AS deleted
  UNION ALL SELECT 'member6-community-demo-01', @seed_super, 0
  UNION ALL SELECT 'member6-community-demo-02', @seed_user, 0
  UNION ALL SELECT 'member6-community-demo-03', @seed_super, 1
  UNION ALL SELECT 'member6-community-demo-04', @seed_admin, 0
  UNION ALL SELECT 'member6-community-demo-05', @seed_user, 0
) AS seed;

CREATE TEMPORARY TABLE m6_seed_report_record ENGINE=InnoDB AS
SELECT ROW_NUMBER() OVER () AS seed_no, seed.*
FROM (
  SELECT 'POST' AS biz_type, 'member6-community-demo-03' AS demo_key, NULL AS comment_time, @seed_super AS reporter_id, '课程演示：请复核鉴定信息。' AS reason, 'PENDING' AS status, NULL AS handler_id, NULL AS handle_opinion, '2026-01-16 10:00:00' AS create_time, NULL AS handle_time
  UNION ALL SELECT 'COMMENT', 'member6-community-demo-04', '2026-01-14 10:00:00', @seed_admin, '课程演示：评论内容需要处理。', 'ACCEPTED', @seed_super, '已确认并隐藏评论', '2026-01-17 10:00:00', '2026-01-20 10:00:00'
  UNION ALL SELECT 'POST', 'member6-community-demo-02', NULL, @seed_user, '课程演示：反馈文字疑似有误。', 'REJECTED', @seed_admin, '核对后未发现该问题', '2026-01-18 10:00:00', '2026-01-21 10:00:00'
) AS seed;

CREATE TEMPORARY TABLE m6_seed_content_review ENGINE=InnoDB AS
SELECT ROW_NUMBER() OVER () AS seed_no, seed.*
FROM (
  SELECT 'POST' AS biz_type, 'member6-community-demo-01' AS demo_key, NULL AS comment_time, @seed_admin AS operator_id, 'PASS' AS result, '准予发布' AS opinion, '2026-01-02 10:00:00' AS review_time
  UNION ALL SELECT 'POST', 'member6-community-demo-02', NULL, @seed_super, 'PASS', '准予发布', '2026-01-02 10:00:00'
  UNION ALL SELECT 'POST', 'member6-community-demo-03', NULL, @seed_admin, 'PASS', '准予发布', '2026-01-03 10:00:00'
  UNION ALL SELECT 'POST', 'member6-community-demo-04', NULL, @seed_admin, 'PASS', '准予发布', '2026-01-03 10:00:00'
  UNION ALL SELECT 'POST', 'member6-community-demo-05', NULL, @seed_admin, 'PASS', '准予发布', '2026-01-04 10:00:00'
  UNION ALL SELECT 'POST', 'member6-community-demo-08', NULL, @seed_admin, 'REJECT', '请补充观察条件', '2026-01-05 10:00:00'
  UNION ALL SELECT 'POST', 'member6-community-demo-09', NULL, @seed_admin, 'PASS', '准予发布', '2026-01-03 10:00:00'
  UNION ALL SELECT 'POST', 'member6-community-demo-09', NULL, @seed_admin, 'OFFLINE', '资料需要更正', '2026-01-19 10:00:00'
  UNION ALL SELECT 'COMMENT', 'member6-community-demo-04', '2026-01-14 10:00:00', @seed_super, 'OFFLINE', '隐藏演示评论（待确认映射）', '2026-01-20 10:00:00'
) AS seed;

-- 按 demo_key 唯一索引的比较规则发现占用者，再用完整且区分字节的内容识别种子。
CREATE TEMPORARY TABLE m6_old_post ENGINE=InnoDB AS
SELECT x.id, s.demo_key, CASE WHEN
  CAST(x.demo_key AS BINARY) <=> CAST(s.demo_key AS BINARY) AND x.author_id = s.author_id AND x.create_by = s.author_id
  AND CAST(x.category AS BINARY) <=> CAST(s.category AS BINARY) AND CAST(x.title AS BINARY) <=> CAST(s.title AS BINARY) AND CAST(x.content AS BINARY) <=> CAST(s.content AS BINARY)
  AND CAST(x.status AS BINARY) <=> CAST(s.status AS BINARY) AND CAST(x.review_opinion AS BINARY) <=> CAST(s.review_opinion AS BINARY)
  AND (x.publish_time <=> CAST(s.publish_time AS DATETIME))
  AND x.observation_id IS NULL AND x.create_time = '2026-01-01 10:00:00'
  AND x.deleted = 0 AND x.update_by IS NULL AND x.update_time IS NULL
  THEN s.seed_no END AS seed_no
FROM post AS x
JOIN m6_seed_post AS s ON x.demo_key = s.demo_key;

-- 即使子记录已软删，也纳入关联检查。任何不完全匹配的记录都会阻止重置。
CREATE TEMPORARY TABLE m6_old_post_comment ENGINE=InnoDB AS
SELECT x.id, p.demo_key, x.create_time, s.seed_no
FROM post_comment AS x
JOIN m6_old_post AS p ON p.id = x.post_id
LEFT JOIN m6_seed_post_comment AS s ON s.demo_key = p.demo_key AND x.user_id = s.user_id
  AND x.create_time = CAST(s.create_time AS DATETIME)
  AND (CAST(x.content AS BINARY) <=> CAST(s.content AS BINARY)) AND (CAST(x.status AS BINARY) <=> CAST(s.status AS BINARY))
  AND x.deleted = 0 AND x.create_by = s.user_id AND x.update_by IS NULL AND x.update_time IS NULL;

CREATE TEMPORARY TABLE m6_old_post_like ENGINE=InnoDB AS
SELECT x.id, s.seed_no
FROM post_like AS x
JOIN m6_old_post AS p ON p.id = x.post_id
LEFT JOIN m6_seed_post_like AS s ON s.demo_key = p.demo_key AND x.user_id = s.user_id
  AND x.create_time = '2026-01-10 10:00:00' AND x.deleted = s.deleted
  AND x.create_by = s.user_id AND x.update_by IS NULL AND x.update_time IS NULL;

CREATE TEMPORARY TABLE m6_old_target ENGINE=InnoDB AS
SELECT 'POST' AS biz_type, id, demo_key, CAST(NULL AS DATETIME) AS comment_time
FROM m6_old_post
UNION ALL
SELECT 'COMMENT', id, demo_key, create_time FROM m6_old_post_comment;

CREATE TEMPORARY TABLE m6_old_report_record ENGINE=InnoDB AS
SELECT x.id, s.seed_no
FROM report_record AS x
JOIN m6_old_target AS t ON t.biz_type = x.biz_type AND t.id = x.biz_id
LEFT JOIN m6_seed_report_record AS s ON s.demo_key = t.demo_key
  AND (CAST(s.comment_time AS DATETIME) <=> t.comment_time)
  AND (CAST(x.biz_type AS BINARY) <=> CAST(s.biz_type AS BINARY)) AND x.reporter_id = s.reporter_id
  AND x.create_time = CAST(s.create_time AS DATETIME) AND x.create_by = s.reporter_id
  AND (CAST(x.reason AS BINARY) <=> CAST(s.reason AS BINARY)) AND (CAST(x.status AS BINARY) <=> CAST(s.status AS BINARY))
  AND (x.handler_id <=> s.handler_id) AND (CAST(x.handle_opinion AS BINARY) <=> CAST(s.handle_opinion AS BINARY))
  AND (x.handle_time <=> CAST(s.handle_time AS DATETIME))
  AND x.deleted = 0 AND x.update_by IS NULL AND x.update_time IS NULL;

CREATE TEMPORARY TABLE m6_old_content_review ENGINE=InnoDB AS
SELECT x.id, s.seed_no
FROM content_review AS x
JOIN m6_old_target AS t ON t.biz_type = x.biz_type AND t.id = x.biz_id
LEFT JOIN m6_seed_content_review AS s ON s.demo_key = t.demo_key
  AND (CAST(s.comment_time AS DATETIME) <=> t.comment_time)
  AND (CAST(x.biz_type AS BINARY) <=> CAST(s.biz_type AS BINARY)) AND x.operator_id = s.operator_id
  AND x.review_time = CAST(s.review_time AS DATETIME) AND x.create_by = s.operator_id
  AND x.create_time = CAST(s.review_time AS DATETIME)
  AND (CAST(x.result AS BINARY) <=> CAST(s.result AS BINARY)) AND (CAST(x.opinion AS BINARY) <=> CAST(s.opinion AS BINARY))
  AND x.deleted = 0 AND x.update_by IS NULL AND x.update_time IS NULL;

-- 每条旧记录必须唯一对应一种种子。额外记录、修改过的记录和重复签名均视为冲突。
SELECT COUNT(*), COUNT(DISTINCT seed_no)
INTO @m6_old_post, @m6_matched_post
FROM m6_old_post;

SELECT COUNT(*), COUNT(DISTINCT seed_no)
INTO @m6_old_post_comment, @m6_matched_post_comment
FROM m6_old_post_comment;

SELECT COUNT(*), COUNT(DISTINCT seed_no)
INTO @m6_old_post_like, @m6_matched_post_like
FROM m6_old_post_like;

SELECT COUNT(*), COUNT(DISTINCT seed_no)
INTO @m6_old_report_record, @m6_matched_report_record
FROM m6_old_report_record;

SELECT COUNT(*), COUNT(DISTINCT seed_no)
INTO @m6_old_content_review, @m6_matched_content_review
FROM m6_old_content_review;

-- 已登记的外部外键与触发器可能改变删除影响范围，发现时整批阻止。
SELECT COUNT(*) INTO @m6_foreign_keys
FROM information_schema.KEY_COLUMN_USAGE
WHERE REFERENCED_TABLE_SCHEMA = DATABASE()
  AND REFERENCED_TABLE_NAME IN ('post', 'post_comment', 'post_like', 'report_record', 'content_review');

SELECT COUNT(*) INTO @m6_triggers
FROM information_schema.TRIGGERS
WHERE EVENT_OBJECT_SCHEMA = DATABASE()
  AND EVENT_OBJECT_TABLE IN ('post', 'post_comment', 'post_like', 'report_record', 'content_review');

-- 公共跨模块表存在且已有演示帖时，先由其 owner 核实引用，再交付该环境的重置方案。
SELECT COUNT(*) INTO @m6_cross_module_tables
FROM information_schema.TABLES
WHERE TABLE_SCHEMA = DATABASE()
  AND TABLE_NAME IN ('file_relation', 'biz_history', 'notification', 'operation_log');

SELECT COUNT(*) INTO @m6_innodb_tables
FROM information_schema.TABLES
WHERE TABLE_SCHEMA = DATABASE() AND ENGINE = 'InnoDB'
  AND TABLE_NAME IN ('post', 'post_comment', 'post_like', 'report_record', 'content_review');

SET @m6_preflight = CASE
  WHEN COALESCE(@m6_lock, 0) <> 1 THEN 'RESET_LOCK_UNAVAILABLE'
  WHEN COALESCE(@seed_ready, 0) <> 1 THEN 'DEMO_ACCOUNTS_NOT_READY'
  WHEN @m6_innodb_tables <> 5 THEN 'INNODB_REQUIRED'
  WHEN FIND_IN_SET('STRICT_TRANS_TABLES', @@SESSION.sql_mode) = 0
    AND FIND_IN_SET('STRICT_ALL_TABLES', @@SESSION.sql_mode) = 0 THEN 'STRICT_SQL_MODE_REQUIRED'
  WHEN @m6_foreign_keys <> 0 OR @m6_triggers <> 0 THEN 'FK_OR_TRIGGER_REVIEW_REQUIRED'
  WHEN @m6_old_post > 0 AND @m6_cross_module_tables <> 0 THEN 'CROSS_MODULE_REVIEW_REQUIRED'
  WHEN @m6_old_post <> @m6_matched_post
    OR @m6_old_post_comment <> @m6_matched_post_comment
    OR @m6_old_post_like <> @m6_matched_post_like
    OR @m6_old_report_record <> @m6_matched_report_record
    OR @m6_old_content_review <> @m6_matched_content_review THEN 'UNRECOGNIZED_OR_AMBIGUOUS_DATA'
  ELSE 'READY'
END;
SET @m6_ok = (@m6_preflight = 'READY');
SELECT @m6_preflight AS community_seed_preflight;

-- 先删依赖方，再删被引用方。实际变更行数偏离预检时停止后续写入。
DELETE x FROM content_review AS x
JOIN m6_old_content_review AS prior_row ON prior_row.id = x.id AND prior_row.seed_no IS NOT NULL
WHERE @m6_ok = 1;
SET @m6_ok = (@m6_ok = 1 AND ROW_COUNT() = @m6_old_content_review);

DELETE x FROM report_record AS x
JOIN m6_old_report_record AS prior_row ON prior_row.id = x.id AND prior_row.seed_no IS NOT NULL
WHERE @m6_ok = 1;
SET @m6_ok = (@m6_ok = 1 AND ROW_COUNT() = @m6_old_report_record);

DELETE x FROM post_like AS x
JOIN m6_old_post_like AS prior_row ON prior_row.id = x.id AND prior_row.seed_no IS NOT NULL
WHERE @m6_ok = 1;
SET @m6_ok = (@m6_ok = 1 AND ROW_COUNT() = @m6_old_post_like);

DELETE x FROM post_comment AS x
JOIN m6_old_post_comment AS prior_row ON prior_row.id = x.id AND prior_row.seed_no IS NOT NULL
WHERE @m6_ok = 1;
SET @m6_ok = (@m6_ok = 1 AND ROW_COUNT() = @m6_old_post_comment);

DELETE x FROM post AS x
JOIN m6_old_post AS prior_row ON prior_row.id = x.id AND prior_row.seed_no IS NOT NULL
WHERE @m6_ok = 1;
SET @m6_ok = (@m6_ok = 1 AND ROW_COUNT() = @m6_old_post);

-- 使用本次实际插入的 ID 建立关系，禁止复用旧 ID。
INSERT INTO post (demo_key, author_id, category, title, content, status, observation_id,
                  publish_time, review_opinion, create_by, create_time)
SELECT demo_key, author_id, category, title, content, status, NULL,
       publish_time, review_opinion, author_id, '2026-01-01 10:00:00'
FROM m6_seed_post
WHERE @m6_ok = 1;
SET @m6_ok = (@m6_ok = 1 AND ROW_COUNT() = 10);

INSERT INTO post_comment (post_id, user_id, content, status, create_by, create_time)
SELECT p.id, s.user_id, s.content, s.status, s.user_id, s.create_time
FROM m6_seed_post_comment AS s
JOIN post AS p ON p.demo_key = s.demo_key
WHERE @m6_ok = 1;
SET @m6_ok = (@m6_ok = 1 AND ROW_COUNT() = 5);

INSERT INTO post_like (post_id, user_id, deleted, create_by, create_time)
SELECT p.id, s.user_id, s.deleted, s.user_id, '2026-01-10 10:00:00'
FROM m6_seed_post_like AS s
JOIN post AS p ON p.demo_key = s.demo_key
WHERE @m6_ok = 1;
SET @m6_ok = (@m6_ok = 1 AND ROW_COUNT() = 6);

CREATE TEMPORARY TABLE m6_new_target ENGINE=InnoDB AS
SELECT 'POST' AS biz_type, p.id, s.demo_key, CAST(NULL AS DATETIME) AS comment_time
FROM m6_seed_post AS s JOIN post AS p ON p.demo_key = s.demo_key
WHERE @m6_ok = 1
UNION ALL
SELECT 'COMMENT', c.id, s.demo_key, c.create_time
FROM m6_seed_post_comment AS s JOIN post AS p ON p.demo_key = s.demo_key
JOIN post_comment AS c ON c.post_id = p.id AND c.user_id = s.user_id
  AND c.create_time = CAST(s.create_time AS DATETIME)
WHERE @m6_ok = 1;

INSERT INTO report_record (biz_type, biz_id, reporter_id, reason, status, handler_id, handle_opinion,
                           handle_time, create_by, create_time)
SELECT s.biz_type, t.id, s.reporter_id, s.reason, s.status, s.handler_id,
       s.handle_opinion, s.handle_time, s.reporter_id, s.create_time
FROM m6_seed_report_record AS s
JOIN m6_new_target AS t ON t.biz_type = s.biz_type AND t.demo_key = s.demo_key
  AND (t.comment_time <=> CAST(s.comment_time AS DATETIME))
WHERE @m6_ok = 1;
SET @m6_ok = (@m6_ok = 1 AND ROW_COUNT() = 3);

INSERT INTO content_review (biz_type, biz_id, operator_id, result, opinion, review_time, create_by, create_time)
SELECT s.biz_type, t.id, s.operator_id, s.result, s.opinion, s.review_time, s.operator_id, s.review_time
FROM m6_seed_content_review AS s
JOIN m6_new_target AS t ON t.biz_type = s.biz_type AND t.demo_key = s.demo_key
  AND (t.comment_time <=> CAST(s.comment_time AS DATETIME))
WHERE @m6_ok = 1;
SET @m6_ok = (@m6_ok = 1 AND ROW_COUNT() = 9);

-- 仅当预检和全部行数检查通过才提交。其他情况按显式回滚收尾。
SET @m6_finish_sql = IF(@m6_ok = 1, 'COMMIT', 'DO 0');
PREPARE m6_finish FROM @m6_finish_sql;
EXECUTE m6_finish;
DEALLOCATE PREPARE m6_finish;
ROLLBACK;
SELECT IF(@m6_ok = 1, 'COMMITTED', IF(@m6_preflight = 'READY', 'ROW_COUNT_MISMATCH', @m6_preflight))
  AS community_seed_result;
DO RELEASE_LOCK(@m6_lock_name);

-- 修复：成员6 脚本设置了 autocommit=0，这里恢复，避免后续脚本被回滚
SET SESSION autocommit = 1;
COMMIT;


-- =====================================================================
-- 成员7 项目与作业区种子（2 项目 / 5 作业区 / 2 样点）
-- 来源：sql/pending/M7-area-data.sql
-- =====================================================================
-- =====================================================================
-- M7-area-data.sql  成员7：初始化数据（可重复执行）
--
-- 内容：
--   2 个项目、3 个有边界的作业区（多边形/矩形/圆各 1）
--   其中 1 个区域含 2 个分区
--   4 条区域版本记录、3 条项目-区域关联、2 个样点
--
-- 坐标：WGS84 十进制度、6 位小数、北京周边构造坐标（非真实保护区边界）
-- 单位：org_id = 1 / 2 为逻辑外键，指向 sys_org.id（表属成员1）
--
-- 用法：
--   mysql -uroot -p123456 --default-character-set=utf8mb4 < sql/pending/M7-area-data.sql
--   要求：先执行 M7-area.sql 建表；本脚本先 DELETE 再 INSERT，可反复跑
-- =====================================================================

SET NAMES utf8mb4 COLLATE utf8mb4_general_ci;

-- 依赖说明：sys_org 是成员1 的表，本脚本不建、也不插。
-- 约定 org_id=1 为「甲单位」、org_id=2 为「乙单位」。
-- 若你的库里 sys_org 还没有这两行，区域列表里"单位名称"一列会显示为空，
-- 但本模块的列表、地图、保存全部可以正常工作（不建物理外键，不阻塞）。
-- 等成员1 的 DDL 与单位数据合并后，这里不用改。

-- ---------------------------------------------------------------------
-- 清空（按外键顺序：子表先删）
-- ---------------------------------------------------------------------
DELETE FROM work_area_version;
DELETE FROM project_area;
DELETE FROM survey_site;
DELETE FROM work_area;
DELETE FROM survey_project;

-- ---------------------------------------------------------------------
-- 1. 调查项目（2 个，分属两个单位）
-- ---------------------------------------------------------------------
INSERT INTO survey_project
  (id, project_code, project_name, org_id, leader_id, start_date, end_date, status, description, create_by)
VALUES
  (1, 'PRJ-2026-001', '松山针叶林植物多样性调查', 1, 1, '2026-03-01', '2026-11-30', 'ACTIVE',
   '针对松山区域针叶林群落的样方调查与物种编目，含 3 个作业区。', 1),
  (2, 'PRJ-2026-002', '京西山地鸟类同步监测', 2, 2, '2026-04-01', '2026-12-15', 'ACTIVE',
   '沿固定样线开展鸟类同步监测，记录种类、数量与生境。', 2);

-- ---------------------------------------------------------------------
-- 2. 作业区：3 个区域（多边形 / 矩形 / 圆各 1）
--    id=1 的区域内再划 2 个分区（id=2、id=3）
-- ---------------------------------------------------------------------
INSERT INTO work_area
  (id, area_code, area_name, org_id, project_id, parent_id, node_type, boundary_type,
   boundary_geojson, center_lng, center_lat, radius_m, area_size, status, version_no, remark, create_by)
VALUES
  -- 区域 1：多边形（松山核心调查区）
  (1, 'WA-001', '松山核心调查区', 1, 1, NULL, 'AREA', 'POLYGON',
   '{"type":"Polygon","coordinates":[[[115.490100,40.510200],[115.512300,40.510200],[115.512300,40.527800],[115.490100,40.527800],[115.490100,40.510200]]]}',
   115.501200, 40.519000, NULL, 3679000.00, 'ACTIVE', 1, '构造坐标，用于演示多边形边界', 1),

  -- 分区 1-1：矩形（区域 1 内的东半部）
  (2, 'WA-001-Z1', '东侧针叶林分区', 1, 1, 1, 'ZONE', 'RECTANGLE',
   '{"type":"Polygon","coordinates":[[[115.503000,40.518000],[115.510500,40.518000],[115.510500,40.526000],[115.503000,40.526000],[115.503000,40.518000]]]}',
   115.506750, 40.522000, NULL, 565000.00, 'ACTIVE', 1, '分区必须落在父区域内', 1),

  -- 分区 1-2：矩形（区域 1 内的西南部）
  (3, 'WA-001-Z2', '西南灌丛分区', 1, 1, 1, 'ZONE', 'RECTANGLE',
   '{"type":"Polygon","coordinates":[[[115.492000,40.512000],[115.500000,40.512000],[115.500000,40.520000],[115.492000,40.520000],[115.492000,40.512000]]]}',
   115.496000, 40.516000, NULL, 603000.00, 'ACTIVE', 1, '分区必须落在父区域内', 1),

  -- 区域 2：矩形（百花山样带）
  (4, 'WA-002', '百花山固定样带', 2, 1, NULL, 'AREA', 'RECTANGLE',
   '{"type":"Polygon","coordinates":[[[115.560000,39.840000],[115.580000,39.840000],[115.580000,39.855000],[115.560000,39.855000],[115.560000,39.840000]]]}',
   115.570000, 39.847500, NULL, 2869000.00, 'ACTIVE', 1, '构造坐标，用于演示矩形边界', 2),

  -- 区域 3：圆（昌平试验林场，用中心点 + 半径表达）
  (5, 'WA-003', '昌平试验林场监测圈', 2, 2, NULL, 'AREA', 'CIRCLE',
   NULL, 116.350000, 40.420000, 800.00, 2010619.00, 'ACTIVE', 1,
   '构造坐标；圆形区域用 center_lng/center_lat/radius_m 渲染', 2);

-- ---------------------------------------------------------------------
-- 3. 边界版本（每个作业区/分区各一条 v1，作为初始留痕）
-- ---------------------------------------------------------------------
INSERT INTO work_area_version
  (area_id, version_no, boundary_type, boundary_geojson, center_lng, center_lat, radius_m, area_size, change_reason, create_by)
SELECT id, version_no, boundary_type, boundary_geojson, center_lng, center_lat, radius_m, area_size,
       '初始化版本', create_by
FROM work_area
WHERE deleted = 0;

-- ---------------------------------------------------------------------
-- 4. 项目-区域 关联
--    项目1（松山）覆盖区域1、区域2；项目2（鸟类监测）覆盖区域3
-- ---------------------------------------------------------------------
INSERT INTO project_area (project_id, area_id, create_by) VALUES
  (1, 1, 1),
  (1, 4, 1),
  (2, 5, 2);

-- ---------------------------------------------------------------------
-- 5. 样点（2 个）
-- ---------------------------------------------------------------------
INSERT INTO survey_site
  (id, site_code, site_name, area_id, org_id, lng, lat, location_source, elevation, habitat, remark, create_by)
VALUES
  (1, 'SS-001', '松山主峰样点', 1, 1, 115.501200, 40.519000, 'MAP_PICK', 1180.00,
   '针阔混交林，郁闭度 0.7', '地图选点；成员8 的任务可引用该样点', 1),
  (2, 'SS-002', '百花山样带起点', 4, 2, 115.562300, 39.842100, 'GPS', 1420.00,
   '山地草甸与灌丛交错带', 'GPS 实地采集（构造值）', 2);

-- =====================================================================
-- 自检：应看到 2 项目 / 5 作业区（含 2 分区）/ 3 关联 / 5 版本 / 2 样点
-- =====================================================================
SELECT '项目' AS 对象, COUNT(*) AS 条数 FROM survey_project WHERE deleted = 0
UNION ALL SELECT '作业区-区域', COUNT(*) FROM work_area WHERE node_type = 'AREA' AND deleted = 0
UNION ALL SELECT '作业区-分区', COUNT(*) FROM work_area WHERE node_type = 'ZONE' AND deleted = 0
UNION ALL SELECT '项目区域关联', COUNT(*) FROM project_area WHERE deleted = 0
UNION ALL SELECT '边界版本', COUNT(*) FROM work_area_version
UNION ALL SELECT '样点', COUNT(*) FROM survey_site WHERE deleted = 0;

COMMIT;

-- =====================================================================
-- -- 成员4 物种与分类树种子（10 条物种 + 49 个分类节点）
-- 来源：sql/pending/M4-species-data.sql
-- =====================================================================

-- =====================================================================
-- 【成员4 物种知识模块】M4-species-data.sql（第一轮：分类树 + 10 条物种）
-- 说明：
--   1) 执行顺序：先 M4-species.sql 建表，再本脚本
--   2) 可重复执行：先 DELETE 再 INSERT（遵循 sql/pending/README.md）；
--      未修改会话级 autocommit，不影响后续脚本（见 M6 教训）
--   3) species_id 是全组真值，identify_result / observation / field_task /
--      verification 的 species_id 请按下表引用，禁止伪造：
--      植物 1-5：银杏1 侧柏2 油松3 国槐4 白蜡树5
--      动物 6-10：猕猴6 赤腹松鼠7 狗獾8 鸿雁9 红隼10
--   4) taxon_node 的 id 分段：植物 1-99，动物 100-199，中间留空便于扩展
--   5) 每条物种均含完整七级分类路径（界>门>纲>目>科>属>种）：
--      species.class_path 为快照；taxon_node 中对应链路"种"级叶节点挂 species_id
--   6) 演示口诀：30 条物种、20 条知识关系由成员4 后续批次补齐，本批先保 10 条真值
-- =====================================================================
SET NAMES utf8mb4 COLLATE utf8mb4_general_ci;
USE senzhi;

-- ---------- 清空重灌（本两张表均由成员4 维护） ----------
DELETE FROM taxon_node;
DELETE FROM species;

-- ---------- 1. 分类树：植物（id 1-99） ----------
INSERT INTO taxon_node (id, parent_id, name_cn, name_latin, rank_level, root_type, source, sort_no, species_id) VALUES
(1,  NULL, '植物界',     'Plantae',          'KINGDOM', 'PLANT', '《中国植物志》分类体系', 1, NULL),
(2,  1,    '裸子植物门', 'Gymnospermae',     'PHYLUM',  'PLANT', '《中国植物志》分类体系', 1, NULL),
(3,  2,    '银杏纲',     'Ginkgoopsida',     'CLASS',   'PLANT', '《中国植物志》分类体系', 1, NULL),
(4,  3,    '银杏目',     'Ginkgoales',       'ORDER',   'PLANT', '《中国植物志》分类体系', 1, NULL),
(5,  4,    '银杏科',     'Ginkgoaceae',      'FAMILY',  'PLANT', '《中国植物志》分类体系', 1, NULL),
(6,  5,    '银杏属',     'Ginkgo',           'GENUS',   'PLANT', '《中国植物志》分类体系', 1, NULL),
(7,  6,    '银杏',       'Ginkgo biloba',    'SPECIES', 'PLANT', '《中国植物志》分类体系', 1, 1),
(8,  2,    '松杉纲',     'Coniferopsida',    'CLASS',   'PLANT', '《中国植物志》分类体系', 2, NULL),
(9,  8,    '松柏目',     'Coniferales',      'ORDER',   'PLANT', '《中国植物志》分类体系', 1, NULL),
(10, 9,    '柏科',       'Cupressaceae',     'FAMILY',  'PLANT', '《中国植物志》分类体系', 1, NULL),
(11, 10,   '侧柏属',     'Platycladus',      'GENUS',   'PLANT', '《中国植物志》分类体系', 1, NULL),
(12, 11,   '侧柏',       'Platycladus orientalis', 'SPECIES', 'PLANT', '《中国植物志》分类体系', 1, 2),
(13, 9,    '松科',       'Pinaceae',         'FAMILY',  'PLANT', '《中国植物志》分类体系', 2, NULL),
(14, 13,   '松属',       'Pinus',            'GENUS',   'PLANT', '《中国植物志》分类体系', 1, NULL),
(15, 14,   '油松',       'Pinus tabuliformis', 'SPECIES', 'PLANT', '《中国植物志》分类体系', 1, 3),
(16, 1,    '被子植物门', 'Angiospermae',     'PHYLUM',  'PLANT', '《中国植物志》分类体系', 2, NULL),
(17, 16,   '木兰纲',     'Magnoliopsida',    'CLASS',   'PLANT', '《中国植物志》分类体系', 1, NULL),
(18, 17,   '豆目',       'Fabales',         'ORDER',   'PLANT', '《中国植物志》分类体系', 1, NULL),
(19, 18,   '豆科',       'Fabaceae',        'FAMILY',  'PLANT', '《中国植物志》分类体系', 1, NULL),
(20, 19,   '槐属',       'Sophora',         'GENUS',   'PLANT', '《中国植物志》分类体系', 1, NULL),
(21, 20,   '国槐',       'Sophora japonica', 'SPECIES', 'PLANT', '《中国植物志》分类体系', 1, 4),
(22, 17,   '玄参目',     'Scrophulariales', 'ORDER',   'PLANT', '《中国植物志》分类体系', 2, NULL),
(23, 22,   '木犀科',     'Oleaceae',        'FAMILY',  'PLANT', '《中国植物志》分类体系', 1, NULL),
(24, 23,   '梣属',       'Fraxinus',        'GENUS',   'PLANT', '《中国植物志》分类体系', 1, NULL),
(25, 24,   '白蜡树',     'Fraxinus chinensis', 'SPECIES', 'PLANT', '《中国植物志》分类体系', 1, 5);

-- ---------- 2. 分类树：动物（id 100-199） ----------
INSERT INTO taxon_node (id, parent_id, name_cn, name_latin, rank_level, root_type, source, sort_no, species_id) VALUES
(100, NULL, '动物界',     'Animalia',              'KINGDOM', 'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(101, 100,  '脊索动物门', 'Chordata',              'PHYLUM',  'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(102, 101,  '哺乳纲',     'Mammalia',              'CLASS',   'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(103, 102,  '灵长目',     'Primates',              'ORDER',   'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(104, 103,  '猴科',       'Cercopithecidae',       'FAMILY',  'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(105, 104,  '猕猴属',     'Macaca',                'GENUS',   'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(106, 105,  '猕猴',       'Macaca mulatta',        'SPECIES', 'ANIMAL', '《中国动物志》分类体系', 1, 6),
(107, 102,  '啮齿目',     'Rodentia',              'ORDER',   'ANIMAL', '《中国动物志》分类体系', 2, NULL),
(108, 107,  '松鼠科',     'Sciuridae',             'FAMILY',  'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(109, 108,  '丽松鼠属',   'Callosciurus',          'GENUS',   'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(110, 109,  '赤腹松鼠',   'Callosciurus erythraeus', 'SPECIES', 'ANIMAL', '《中国动物志》分类体系', 1, 7),
(111, 102,  '食肉目',     'Carnivora',             'ORDER',   'ANIMAL', '《中国动物志》分类体系', 3, NULL),
(112, 111,  '鼬科',       'Mustelidae',            'FAMILY',  'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(113, 112,  '獾属',       'Meles',                 'GENUS',   'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(114, 113,  '狗獾',       'Meles meles',           'SPECIES', 'ANIMAL', '《中国动物志》分类体系', 1, 8),
(115, 101,  '鸟纲',       'Aves',                  'CLASS',   'ANIMAL', '《中国动物志》分类体系', 2, NULL),
(116, 115,  '雁形目',     'Anseriformes',          'ORDER',   'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(117, 116,  '鸭科',       'Anatidae',              'FAMILY',  'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(118, 117,  '雁属',       'Anser',                 'GENUS',   'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(119, 118,  '鸿雁',       'Anser cygnoides',       'SPECIES', 'ANIMAL', '《中国动物志》分类体系', 1, 9),
(120, 115,  '隼形目',     'Falconiformes',         'ORDER',   'ANIMAL', '《中国动物志》分类体系', 2, NULL),
(121, 120,  '隼科',       'Falconidae',            'FAMILY',  'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(122, 121,  '隼属',       'Falco',                 'GENUS',   'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(123, 122,  '红隼',       'Falco tinnunculus',     'SPECIES', 'ANIMAL', '《中国动物志》分类体系', 1, 10);

-- ---------- 3. 物种档案：植物 5 条（id 1-5） ----------
INSERT INTO species (id, taxon_node_id, name_cn, name_latin, category, class_path, habitat, morphology, intro, protection_level, source, audit_status) VALUES
(1, 7,  '银杏', 'Ginkgo biloba', 'PLANT',
 '植物界>裸子植物门>银杏纲>银杏目>银杏科>银杏属>银杏',
 '温带落叶阔叶林、城市绿化带',
 '落叶乔木；叶扇形，先端二裂，秋季转金黄；种子核果状，外种皮肉质有异味',
 '中国特有孑遗植物，被誉为"活化石"，华北城市绿化常见',
 NULL, '《中国植物志》第七卷', 'APPROVED'),
(2, 12, '侧柏', 'Platycladus orientalis', 'PLANT',
 '植物界>裸子植物门>松杉纲>松柏目>柏科>侧柏属>侧柏',
 '山地阳坡、石灰岩山地、城市绿化',
 '常绿乔木；小枝扁平，鳞叶交互对生；球果种鳞木质，成熟时开裂',
 '华北地区主要常绿造林与绿化树种，耐旱耐瘠薄',
 NULL, '《中国植物志》第七卷', 'APPROVED'),
(3, 15, '油松', 'Pinus tabuliformis', 'PLANT',
 '植物界>裸子植物门>松杉纲>松柏目>松科>松属>油松',
 '山地针叶林、阳坡',
 '常绿乔木；针叶两针一束，粗硬深绿；球果卵球形，宿存数年',
 '华北山地代表性针叶树种，主要造林树种之一',
 NULL, '《中国植物志》第七卷', 'APPROVED'),
(4, 21, '国槐', 'Sophora japonica', 'PLANT',
 '植物界>被子植物门>木兰纲>豆目>豆科>槐属>国槐',
 '华北平原、城市行道树',
 '落叶乔木；奇数羽状复叶；圆锥花序顶生，花黄白色；荚果念珠状',
 '北京市市树之一，常见乡土行道树种，栽培历史悠久',
 NULL, '《中国植物志》第四十卷', 'APPROVED'),
(5, 25, '白蜡树', 'Fraxinus chinensis', 'PLANT',
 '植物界>被子植物门>木兰纲>玄参目>木犀科>梣属>白蜡树',
 '河岸滩地、平原绿化',
 '落叶乔木；奇数羽状复叶，小叶对生；圆锥花序无花瓣；翅果倒披针形',
 '耐水湿，常用作护岸与庭荫绿化树种',
 NULL, '《中国植物志》第六十一卷', 'APPROVED');

-- ---------- 4. 物种档案：动物 5 条（id 6-10） ----------
INSERT INTO species (id, taxon_node_id, name_cn, name_latin, category, class_path, habitat, morphology, intro, protection_level, source, audit_status) VALUES
(6, 106, '猕猴', 'Macaca mulatta', 'ANIMAL',
 '动物界>脊索动物门>哺乳纲>灵长目>猴科>猕猴属>猕猴',
 '山地阔叶林、多岩山地',
 '体型中等；毛色灰褐，背部毛较长；面部裸露呈肉红色；尾长约为体长之半',
 '群居性灵长类，我国常见猴类',
 'NATIONAL_2', '《中国动物志》兽纲·灵长目卷', 'APPROVED'),
(7, 110, '赤腹松鼠', 'Callosciurus erythraeus', 'ANIMAL',
 '动物界>脊索动物门>哺乳纲>啮齿目>松鼠科>丽松鼠属>赤腹松鼠',
 '阔叶林、城市公园',
 '中小型松鼠；背部橄榄灰褐色，腹部及四肢内侧赤红色；尾蓬松',
 '树栖性啮齿类，常见于城市绿地与林缘',
 'THREE_BENEFICIAL', '《中国动物志》兽纲·啮齿目卷', 'APPROVED'),
(8, 114, '狗獾', 'Meles meles', 'ANIMAL',
 '动物界>脊索动物门>哺乳纲>食肉目>鼬科>獾属>狗獾',
 '林缘、灌丛、田野',
 '体形粗壮；头尖吻长，面部具黑白相间条纹；背部灰褐，四肢黑棕色',
 '夜行性鼬科动物，善于掘土穴居，华北丘陵常见',
 'THREE_BENEFICIAL', '《中国动物志》兽纲·食肉目卷', 'APPROVED'),
(9, 119, '鸿雁', 'Anser cygnoides', 'ANIMAL',
 '动物界>脊索动物门>鸟纲>雁形目>鸭科>雁属>鸿雁',
 '湖泊、湿地、稻田',
 '体型大，颈较长；嘴黑色，额基具白色细带；体羽灰褐色，下腹及尾下白色',
 '候鸟，家鹅的祖先之一，迁徙季结群见于华北湿地',
 'NATIONAL_2', '《中国动物志》鸟纲·雁形目卷', 'APPROVED'),
(10, 123, '红隼', 'Falco tinnunculus', 'ANIMAL',
 '动物界>脊索动物门>鸟纲>隼形目>隼科>隼属>红隼',
 '山地、旷野、城市上空',
 '小型猛禽；雄鸟头灰色、背砖红色具黑斑；雌鸟通体棕褐带纵纹；尾羽末端黑色宽带',
 '常见于城市上空，常悬停定翼捕食',
 'NATIONAL_2', '《中国动物志》鸟纲·隼形目卷', 'APPROVED');

-- ---------- 5. 自检 ----------
SELECT 'taxon_node' AS t, COUNT(*) AS c FROM taxon_node UNION ALL
SELECT 'species', COUNT(*) FROM species UNION ALL
SELECT 'species_plant', COUNT(*) FROM species WHERE category='PLANT' UNION ALL
SELECT 'species_animal', COUNT(*) FROM species WHERE category='ANIMAL' UNION ALL
SELECT 'species_full_path', COUNT(*) FROM species WHERE class_path IS NOT NULL AND taxon_node_id IS NOT NULL;
-- 预期：taxon_node=49(植物25+动物24), species=10, species_plant=5, species_animal=5, species_full_path=10

-- =====================================================================
-- 成员4 物种与分类树种子（30 条物种 + 118 个分类节点）
-- 来源：sql/pending/M4-species-data.sql
-- =====================================================================

-- =====================================================================
-- 【成员4 物种知识模块】M4-species-data.sql（第二轮：分类树 + 30 条物种）
-- 说明：
--   1) 执行顺序：先 M4-species.sql 建表，再本脚本
--   2) 可重复执行：先 DELETE 再 INSERT（遵循 sql/pending/README.md）；
--      未修改会话级 autocommit，不影响后续脚本（见 M6 教训）
--   3) species_id 是全组真值，identify_result / observation / field_task /
--      verification 的 species_id 请按下表引用，禁止伪造：
--      植物 1-5 + 11-20（共15）：银杏1 侧柏2 油松3 国槐4 白蜡树5
--                                白皮松11 山桃12 山杏13 栓皮栎14 荆条15
--                                酸枣16 诸葛菜17 蒲公英18 连翘19 紫薇20
--      动物 6-10 + 21-30（共15）：猕猴6 赤腹松鼠7 狗獾8 鸿雁9 红隼10
--                                豹猫21 猪獾22 狍23 灰喜鹊24 珠颈斑鸠25
--                                白头鹎26 大山雀27 黑斑蛙28 东北刺猬29 环颈雉30
--      第一轮 1-10 编号不变（成员8 已按真值落库），本轮只新增、不改旧值
--   4) taxon_node 的 id 分段：植物 1-99，动物 100-199，中间留空便于扩展
--   5) 每条物种均含完整七级分类路径（界>门>纲>目>科>属>种）：
--      species.class_path 为快照；taxon_node 中对应链路"种"级叶节点挂 species_id
--   6) maintainer_id 全部留 NULL（当前库无专家账号，待成员1 初始化专家后可回填）
--   7) 任务书第11节门槛：物种动物/植物各≥10条、总数≥30 —— 本轮已达标
-- =====================================================================
SET NAMES utf8mb4 COLLATE utf8mb4_general_ci;
USE senzhi;

-- ---------- 清空重灌（本两张表均由成员4 维护） ----------
DELETE FROM taxon_node;
DELETE FROM species;

-- ---------- 1. 分类树：植物（id 1-99） ----------
INSERT INTO taxon_node (id, parent_id, name_cn, name_latin, rank_level, root_type, source, sort_no, species_id) VALUES
(1,  NULL, '植物界',     'Plantae',          'KINGDOM', 'PLANT', '《中国植物志》分类体系', 1, NULL),
(2,  1,    '裸子植物门', 'Gymnospermae',     'PHYLUM',  'PLANT', '《中国植物志》分类体系', 1, NULL),
(3,  2,    '银杏纲',     'Ginkgoopsida',     'CLASS',   'PLANT', '《中国植物志》分类体系', 1, NULL),
(4,  3,    '银杏目',     'Ginkgoales',       'ORDER',   'PLANT', '《中国植物志》分类体系', 1, NULL),
(5,  4,    '银杏科',     'Ginkgoaceae',      'FAMILY',  'PLANT', '《中国植物志》分类体系', 1, NULL),
(6,  5,    '银杏属',     'Ginkgo',           'GENUS',   'PLANT', '《中国植物志》分类体系', 1, NULL),
(7,  6,    '银杏',       'Ginkgo biloba',    'SPECIES', 'PLANT', '《中国植物志》分类体系', 1, 1),
(8,  2,    '松杉纲',     'Coniferopsida',    'CLASS',   'PLANT', '《中国植物志》分类体系', 2, NULL),
(9,  8,    '松柏目',     'Coniferales',      'ORDER',   'PLANT', '《中国植物志》分类体系', 1, NULL),
(10, 9,    '柏科',       'Cupressaceae',     'FAMILY',  'PLANT', '《中国植物志》分类体系', 1, NULL),
(11, 10,   '侧柏属',     'Platycladus',      'GENUS',   'PLANT', '《中国植物志》分类体系', 1, NULL),
(12, 11,   '侧柏',       'Platycladus orientalis', 'SPECIES', 'PLANT', '《中国植物志》分类体系', 1, 2),
(13, 9,    '松科',       'Pinaceae',         'FAMILY',  'PLANT', '《中国植物志》分类体系', 2, NULL),
(14, 13,   '松属',       'Pinus',            'GENUS',   'PLANT', '《中国植物志》分类体系', 1, NULL),
(15, 14,   '油松',       'Pinus tabuliformis', 'SPECIES', 'PLANT', '《中国植物志》分类体系', 1, 3),
(16, 1,    '被子植物门', 'Angiospermae',     'PHYLUM',  'PLANT', '《中国植物志》分类体系', 2, NULL),
(17, 16,   '木兰纲',     'Magnoliopsida',    'CLASS',   'PLANT', '《中国植物志》分类体系', 1, NULL),
(18, 17,   '豆目',       'Fabales',          'ORDER',   'PLANT', '《中国植物志》分类体系', 1, NULL),
(19, 18,   '豆科',       'Fabaceae',         'FAMILY',  'PLANT', '《中国植物志》分类体系', 1, NULL),
(20, 19,   '槐属',       'Sophora',          'GENUS',   'PLANT', '《中国植物志》分类体系', 1, NULL),
(21, 20,   '国槐',       'Sophora japonica', 'SPECIES', 'PLANT', '《中国植物志》分类体系', 1, 4),
(22, 17,   '玄参目',     'Scrophulariales',  'ORDER',   'PLANT', '《中国植物志》分类体系', 2, NULL),
(23, 22,   '木犀科',     'Oleaceae',         'FAMILY',  'PLANT', '《中国植物志》分类体系', 1, NULL),
(24, 23,   '梣属',       'Fraxinus',         'GENUS',   'PLANT', '《中国植物志》分类体系', 1, NULL),
(25, 24,   '白蜡树',     'Fraxinus chinensis', 'SPECIES', 'PLANT', '《中国植物志》分类体系', 1, 5),
(26, 14,   '白皮松',     'Pinus bungeana',   'SPECIES', 'PLANT', '《中国植物志》分类体系', 2, 11),
(27, 17,   '蔷薇目',     'Rosales',          'ORDER',   'PLANT', '《中国植物志》分类体系', 3, NULL),
(28, 27,   '蔷薇科',     'Rosaceae',         'FAMILY',  'PLANT', '《中国植物志》分类体系', 1, NULL),
(29, 28,   '桃属',       'Amygdalus',        'GENUS',   'PLANT', '《中国植物志》分类体系', 1, NULL),
(30, 29,   '山桃',       'Amygdalus davidiana', 'SPECIES', 'PLANT', '《中国植物志》分类体系', 1, 12),
(31, 28,   '杏属',       'Armeniaca',        'GENUS',   'PLANT', '《中国植物志》分类体系', 2, NULL),
(32, 31,   '山杏',       'Armeniaca sibirica', 'SPECIES', 'PLANT', '《中国植物志》分类体系', 1, 13),
(33, 17,   '壳斗目',     'Fagales',          'ORDER',   'PLANT', '《中国植物志》分类体系', 4, NULL),
(34, 33,   '壳斗科',     'Fagaceae',         'FAMILY',  'PLANT', '《中国植物志》分类体系', 1, NULL),
(35, 34,   '栎属',       'Quercus',          'GENUS',   'PLANT', '《中国植物志》分类体系', 1, NULL),
(36, 35,   '栓皮栎',     'Quercus variabilis', 'SPECIES', 'PLANT', '《中国植物志》分类体系', 1, 14),
(37, 17,   '唇形目',     'Lamiales',         'ORDER',   'PLANT', '《中国植物志》分类体系', 5, NULL),
(38, 37,   '马鞭草科',   'Verbenaceae',      'FAMILY',  'PLANT', '《中国植物志》分类体系', 1, NULL),
(39, 38,   '牡荆属',     'Vitex',            'GENUS',   'PLANT', '《中国植物志》分类体系', 1, NULL),
(40, 39,   '荆条',       'Vitex negundo var. heterophylla', 'SPECIES', 'PLANT', '《中国植物志》分类体系', 1, 15),
(41, 17,   '鼠李目',     'Rhamnales',        'ORDER',   'PLANT', '《中国植物志》分类体系', 6, NULL),
(42, 41,   '鼠李科',     'Rhamnaceae',       'FAMILY',  'PLANT', '《中国植物志》分类体系', 1, NULL),
(43, 42,   '枣属',       'Ziziphus',         'GENUS',   'PLANT', '《中国植物志》分类体系', 1, NULL),
(44, 43,   '酸枣',       'Ziziphus jujuba var. spinosa', 'SPECIES', 'PLANT', '《中国植物志》分类体系', 1, 16),
(45, 17,   '白花菜目',   'Capparales',       'ORDER',   'PLANT', '《中国植物志》分类体系', 7, NULL),
(46, 45,   '十字花科',   'Brassicaceae',     'FAMILY',  'PLANT', '《中国植物志》分类体系', 1, NULL),
(47, 46,   '诸葛菜属',   'Orychophragmus',   'GENUS',   'PLANT', '《中国植物志》分类体系', 1, NULL),
(48, 47,   '诸葛菜',     'Orychophragmus violaceus', 'SPECIES', 'PLANT', '《中国植物志》分类体系', 1, 17),
(49, 17,   '桔梗目',     'Campanulales',     'ORDER',   'PLANT', '《中国植物志》分类体系', 8, NULL),
(50, 49,   '菊科',       'Asteraceae',       'FAMILY',  'PLANT', '《中国植物志》分类体系', 1, NULL),
(51, 50,   '蒲公英属',   'Taraxacum',        'GENUS',   'PLANT', '《中国植物志》分类体系', 1, NULL),
(52, 51,   '蒲公英',     'Taraxacum mongolicum', 'SPECIES', 'PLANT', '《中国植物志》分类体系', 1, 18),
(53, 23,   '连翘属',     'Forsythia',        'GENUS',   'PLANT', '《中国植物志》分类体系', 2, NULL),
(54, 53,   '连翘',       'Forsythia suspensa', 'SPECIES', 'PLANT', '《中国植物志》分类体系', 1, 19),
(55, 17,   '桃金娘目',   'Myrtales',         'ORDER',   'PLANT', '《中国植物志》分类体系', 9, NULL),
(56, 55,   '千屈菜科',   'Lythraceae',       'FAMILY',  'PLANT', '《中国植物志》分类体系', 1, NULL),
(57, 56,   '紫薇属',     'Lagerstroemia',    'GENUS',   'PLANT', '《中国植物志》分类体系', 1, NULL),
(58, 57,   '紫薇',       'Lagerstroemia indica', 'SPECIES', 'PLANT', '《中国植物志》分类体系', 1, 20);

-- ---------- 2. 分类树：动物（id 100-199） ----------
INSERT INTO taxon_node (id, parent_id, name_cn, name_latin, rank_level, root_type, source, sort_no, species_id) VALUES
(100, NULL, '动物界',     'Animalia',                'KINGDOM', 'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(101, 100,  '脊索动物门', 'Chordata',                'PHYLUM',  'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(102, 101,  '哺乳纲',     'Mammalia',                'CLASS',   'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(103, 102,  '灵长目',     'Primates',                'ORDER',   'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(104, 103,  '猴科',       'Cercopithecidae',         'FAMILY',  'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(105, 104,  '猕猴属',     'Macaca',                  'GENUS',   'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(106, 105,  '猕猴',       'Macaca mulatta',          'SPECIES', 'ANIMAL', '《中国动物志》分类体系', 1, 6),
(107, 102,  '啮齿目',     'Rodentia',                'ORDER',   'ANIMAL', '《中国动物志》分类体系', 2, NULL),
(108, 107,  '松鼠科',     'Sciuridae',               'FAMILY',  'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(109, 108,  '丽松鼠属',   'Callosciurus',            'GENUS',   'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(110, 109,  '赤腹松鼠',   'Callosciurus erythraeus', 'SPECIES', 'ANIMAL', '《中国动物志》分类体系', 1, 7),
(111, 102,  '食肉目',     'Carnivora',               'ORDER',   'ANIMAL', '《中国动物志》分类体系', 3, NULL),
(112, 111,  '鼬科',       'Mustelidae',              'FAMILY',  'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(113, 112,  '獾属',       'Meles',                   'GENUS',   'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(114, 113,  '狗獾',       'Meles meles',             'SPECIES', 'ANIMAL', '《中国动物志》分类体系', 1, 8),
(115, 101,  '鸟纲',       'Aves',                    'CLASS',   'ANIMAL', '《中国动物志》分类体系', 2, NULL),
(116, 115,  '雁形目',     'Anseriformes',            'ORDER',   'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(117, 116,  '鸭科',       'Anatidae',                'FAMILY',  'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(118, 117,  '雁属',       'Anser',                   'GENUS',   'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(119, 118,  '鸿雁',       'Anser cygnoides',         'SPECIES', 'ANIMAL', '《中国动物志》分类体系', 1, 9),
(120, 115,  '隼形目',     'Falconiformes',           'ORDER',   'ANIMAL', '《中国动物志》分类体系', 2, NULL),
(121, 120,  '隼科',       'Falconidae',              'FAMILY',  'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(122, 121,  '隼属',       'Falco',                  'GENUS',   'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(123, 122,  '红隼',       'Falco tinnunculus',       'SPECIES', 'ANIMAL', '《中国动物志》分类体系', 1, 10),
(124, 111,  '猫科',       'Felidae',                 'FAMILY',  'ANIMAL', '《中国动物志》分类体系', 2, NULL),
(125, 124,  '豹猫属',     'Prionailurus',            'GENUS',   'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(126, 125,  '豹猫',       'Prionailurus bengalensis', 'SPECIES', 'ANIMAL', '《中国动物志》分类体系', 1, 21),
(127, 112,  '猪獾属',     'Arctonyx',                'GENUS',   'ANIMAL', '《中国动物志》分类体系', 2, NULL),
(128, 127,  '猪獾',       'Arctonyx collaris',       'SPECIES', 'ANIMAL', '《中国动物志》分类体系', 1, 22),
(129, 102,  '偶蹄目',     'Artiodactyla',            'ORDER',   'ANIMAL', '《中国动物志》分类体系', 4, NULL),
(130, 129,  '鹿科',       'Cervidae',                'FAMILY',  'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(131, 130,  '狍属',       'Capreolus',               'GENUS',   'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(132, 131,  '狍',         'Capreolus pygargus',      'SPECIES', 'ANIMAL', '《中国动物志》分类体系', 1, 23),
(133, 115,  '雀形目',     'Passeriformes',           'ORDER',   'ANIMAL', '《中国动物志》分类体系', 3, NULL),
(134, 133,  '鸦科',       'Corvidae',                'FAMILY',  'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(135, 134,  '灰喜鹊属',   'Cyanopica',               'GENUS',   'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(136, 135,  '灰喜鹊',     'Cyanopica cyanus',        'SPECIES', 'ANIMAL', '《中国动物志》分类体系', 1, 24),
(137, 115,  '鸽形目',     'Columbiformes',           'ORDER',   'ANIMAL', '《中国动物志》分类体系', 4, NULL),
(138, 137,  '鸠鸽科',     'Columbidae',              'FAMILY',  'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(139, 138,  '珠颈斑鸠属', 'Spilopelia',              'GENUS',   'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(140, 139,  '珠颈斑鸠',   'Spilopelia chinensis',    'SPECIES', 'ANIMAL', '《中国动物志》分类体系', 1, 25),
(141, 133,  '鹎科',       'Pycnonotidae',            'FAMILY',  'ANIMAL', '《中国动物志》分类体系', 2, NULL),
(142, 141,  '鹎属',       'Pycnonotus',              'GENUS',   'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(143, 142,  '白头鹎',     'Pycnonotus sinensis',    'SPECIES', 'ANIMAL', '《中国动物志》分类体系', 1, 26),
(144, 133,  '山雀科',     'Paridae',                 'FAMILY',  'ANIMAL', '《中国动物志》分类体系', 3, NULL),
(145, 144,  '山雀属',     'Parus',                   'GENUS',   'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(146, 145,  '大山雀',     'Parus minor',             'SPECIES', 'ANIMAL', '《中国动物志》分类体系', 1, 27),
(147, 101,  '两栖纲',     'Amphibia',                'CLASS',   'ANIMAL', '《中国动物志》分类体系', 3, NULL),
(148, 147,  '无尾目',     'Anura',                   'ORDER',   'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(149, 148,  '蛙科',       'Ranidae',                 'FAMILY',  'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(150, 149,  '侧褶蛙属',   'Pelophylax',              'GENUS',   'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(151, 150,  '黑斑蛙',     'Pelophylax nigromaculatus', 'SPECIES', 'ANIMAL', '《中国动物志》分类体系', 1, 28),
(152, 102,  '食虫目',     'Insectivora',             'ORDER',   'ANIMAL', '《中国动物志》分类体系', 5, NULL),
(153, 152,  '猬科',       'Erinaceidae',             'FAMILY',  'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(154, 153,  '猬属',       'Erinaceus',               'GENUS',   'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(155, 154,  '东北刺猬',   'Erinaceus amurensis',     'SPECIES', 'ANIMAL', '《中国动物志》分类体系', 1, 29),
(156, 115,  '鸡形目',     'Galliformes',             'ORDER',   'ANIMAL', '《中国动物志》分类体系', 5, NULL),
(157, 156,  '雉科',       'Phasianidae',             'FAMILY',  'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(158, 157,  '雉属',       'Phasianus',               'GENUS',   'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(159, 158,  '环颈雉',     'Phasianus colchicus',     'SPECIES', 'ANIMAL', '《中国动物志》分类体系', 1, 30);

-- ---------- 3. 物种档案：植物（id 1-5 + 11-20，共 15 条） ----------
INSERT INTO species (id, taxon_node_id, name_cn, name_latin, category, class_path, habitat, morphology, intro, protection_level, source, audit_status) VALUES
(1, 7,  '银杏', 'Ginkgo biloba', 'PLANT',
 '植物界>裸子植物门>银杏纲>银杏目>银杏科>银杏属>银杏',
 '温带落叶阔叶林、城市绿化带',
 '落叶乔木；叶扇形，先端二裂，秋季转金黄；种子核果状，外种皮肉质有异味',
 '中国特有孑遗植物，被誉为"活化石"，华北城市绿化常见',
 NULL, '《中国植物志》第七卷', 'APPROVED'),
(2, 12, '侧柏', 'Platycladus orientalis', 'PLANT',
 '植物界>裸子植物门>松杉纲>松柏目>柏科>侧柏属>侧柏',
 '山地阳坡、石灰岩山地、城市绿化',
 '常绿乔木；小枝扁平，鳞叶交互对生；球果种鳞木质，成熟时开裂',
 '华北地区主要常绿造林与绿化树种，耐旱耐瘠薄',
 NULL, '《中国植物志》第七卷', 'APPROVED'),
(3, 15, '油松', 'Pinus tabuliformis', 'PLANT',
 '植物界>裸子植物门>松杉纲>松柏目>松科>松属>油松',
 '山地针叶林、阳坡',
 '常绿乔木；针叶两针一束，粗硬深绿；球果卵球形，宿存数年',
 '华北山地代表性针叶树种，主要造林树种之一',
 NULL, '《中国植物志》第七卷', 'APPROVED'),
(4, 21, '国槐', 'Sophora japonica', 'PLANT',
 '植物界>被子植物门>木兰纲>豆目>豆科>槐属>国槐',
 '华北平原、城市行道树',
 '落叶乔木；奇数羽状复叶；圆锥花序顶生，花黄白色；荚果念珠状',
 '北京市市树之一，常见乡土行道树种，栽培历史悠久',
 NULL, '《中国植物志》第四十卷', 'APPROVED'),
(5, 25, '白蜡树', 'Fraxinus chinensis', 'PLANT',
 '植物界>被子植物门>木兰纲>玄参目>木犀科>梣属>白蜡树',
 '河岸滩地、平原绿化',
 '落叶乔木；奇数羽状复叶，小叶对生；圆锥花序无花瓣；翅果倒披针形',
 '耐水湿，常用作护岸与庭荫绿化树种',
 NULL, '《中国植物志》第六十一卷', 'APPROVED'),
(11, 26, '白皮松', 'Pinus bungeana', 'PLANT',
 '植物界>裸子植物门>松杉纲>松柏目>松科>松属>白皮松',
 '山地疏林、城市公园',
 '常绿乔木；树皮不规则片状剥落，老树皮白色；针叶三针一束',
 '树姿优美，著名观赏针叶树，华北城市公园常见',
 NULL, '《中国植物志》第七卷', 'APPROVED'),
(12, 30, '山桃', 'Amygdalus davidiana', 'PLANT',
 '植物界>被子植物门>木兰纲>蔷薇目>蔷薇科>桃属>山桃',
 '山地阳坡、沟谷路旁',
 '落叶小乔木；树皮光滑紫褐色；叶卵状披针形；花先叶开放，粉白色',
 '华北低山常见野生桃树，早春先花后叶，山花观赏树种',
 NULL, '《中国植物志》第三十八卷', 'APPROVED'),
(13, 32, '山杏', 'Armeniaca sibirica', 'PLANT',
 '植物界>被子植物门>木兰纲>蔷薇目>蔷薇科>杏属>山杏',
 '干旱阳坡、丘陵山地',
 '落叶小乔木；小枝红褐色；花白色带粉；核果小而肉薄，果核具锐利边缘',
 '耐旱耐寒的先锋树种，春季山地杏花景观的主要来源',
 NULL, '《中国植物志》第三十八卷', 'APPROVED'),
(14, 36, '栓皮栎', 'Quercus variabilis', 'PLANT',
 '植物界>被子植物门>木兰纲>壳斗目>壳斗科>栎属>栓皮栎',
 '阳坡阔叶林、山地林缘',
 '落叶乔木；木栓层发达，树皮纵裂；叶背面密被灰白色星状毛；壳斗碗状',
 '重要用材与软木原料树种，华北山地落叶阔叶林建群种之一',
 NULL, '《中国植物志》第二十二卷', 'APPROVED'),
(15, 40, '荆条', 'Vitex negundo var. heterophylla', 'PLANT',
 '植物界>被子植物门>木兰纲>唇形目>马鞭草科>牡荆属>荆条',
 '低山丘陵、林缘灌丛',
 '落叶灌木；掌状复叶，小叶边缘有缺刻状锯齿；聚伞圆锥花序，花淡紫色',
 '华北山区最常见灌丛优势种之一，蜜源植物',
 NULL, '《中国植物志》第六十五卷', 'APPROVED'),
(16, 44, '酸枣', 'Ziziphus jujuba var. spinosa', 'PLANT',
 '植物界>被子植物门>木兰纲>鼠李目>鼠李科>枣属>酸枣',
 '向阳山坡、田边路旁',
 '灌木或小乔木；托叶刺一长一短；叶小卵形；核果小，味酸',
 '枣的野生近缘种，常见于华北荒坡，果实可食可入药',
 NULL, '《中国植物志》第四十八卷', 'APPROVED'),
(17, 48, '诸葛菜', 'Orychophragmus violaceus', 'PLANT',
 '植物界>被子植物门>木兰纲>白花菜目>十字花科>诸葛菜属>诸葛菜',
 '林下、荒地、路边',
 '一二年生草本；基生叶大头羽裂；总状花序，花淡紫色',
 '又名二月兰，华北早春最常见野花之一，常作地被观赏',
 NULL, '《中国植物志》第三十三卷', 'APPROVED'),
(18, 52, '蒲公英', 'Taraxacum mongolicum', 'PLANT',
 '植物界>被子植物门>木兰纲>桔梗目>菊科>蒲公英属>蒲公英',
 '路旁、田野、荒地',
 '多年生草本；叶莲座状平铺，倒向羽裂；头状花序黄色；瘦果具白色冠毛',
 '最常见野花之一，果实随风传播，全草可入药',
 NULL, '《中国植物志》第八十卷', 'APPROVED'),
(19, 54, '连翘', 'Forsythia suspensa', 'PLANT',
 '植物界>被子植物门>木兰纲>玄参目>木犀科>连翘属>连翘',
 '山坡灌丛、山谷疏林',
 '落叶灌木；枝条中空；花黄色，先叶开放；蒴果开裂',
 '早春观花灌木，果实为传统药材，与白蜡树同科',
 NULL, '《中国植物志》第六十一卷', 'APPROVED'),
(20, 58, '紫薇', 'Lagerstroemia indica', 'PLANT',
 '植物界>被子植物门>木兰纲>桃金娘目>千屈菜科>紫薇属>紫薇',
 '城市绿化、庭院栽培',
 '落叶小乔木；树皮光滑；花瓣皱缩，红色至紫色；花期长达百日',
 '又名痒痒树，轻抚树干全株颤动，夏季主要观花树种',
 NULL, '《中国植物志》第五十二卷', 'APPROVED');

-- ---------- 4. 物种档案：动物（id 6-10 + 21-30，共 15 条） ----------
INSERT INTO species (id, taxon_node_id, name_cn, name_latin, category, class_path, habitat, morphology, intro, protection_level, source, audit_status) VALUES
(6, 106, '猕猴', 'Macaca mulatta', 'ANIMAL',
 '动物界>脊索动物门>哺乳纲>灵长目>猴科>猕猴属>猕猴',
 '山地阔叶林、多岩山地',
 '体型中等；毛色灰褐，背部毛较长；面部裸露呈肉红色；尾长约为体长之半',
 '群居性灵长类，我国常见猴类',
 'NATIONAL_2', '《中国动物志》兽纲·灵长目卷', 'APPROVED'),
(7, 110, '赤腹松鼠', 'Callosciurus erythraeus', 'ANIMAL',
 '动物界>脊索动物门>哺乳纲>啮齿目>松鼠科>丽松鼠属>赤腹松鼠',
 '阔叶林、城市公园',
 '中小型松鼠；背部橄榄灰褐色，腹部及四肢内侧赤红色；尾蓬松',
 '树栖性啮齿类，常见于城市绿地与林缘',
 'THREE_BENEFICIAL', '《中国动物志》兽纲·啮齿目卷', 'APPROVED'),
(8, 114, '狗獾', 'Meles meles', 'ANIMAL',
 '动物界>脊索动物门>哺乳纲>食肉目>鼬科>獾属>狗獾',
 '林缘、灌丛、田野',
 '体形粗壮；头尖吻长，面部具黑白相间条纹；背部灰褐，四肢黑棕色',
 '夜行性鼬科动物，善于掘土穴居，华北丘陵常见',
 'THREE_BENEFICIAL', '《中国动物志》兽纲·食肉目卷', 'APPROVED'),
(9, 119, '鸿雁', 'Anser cygnoides', 'ANIMAL',
 '动物界>脊索动物门>鸟纲>雁形目>鸭科>雁属>鸿雁',
 '湖泊、湿地、稻田',
 '体型大，颈较长；嘴黑色，额基具白色细带；体羽灰褐色，下腹及尾下白色',
 '候鸟，家鹅的祖先之一，迁徙季结群见于华北湿地',
 'NATIONAL_2', '《中国动物志》鸟纲·雁形目卷', 'APPROVED'),
(10, 123, '红隼', 'Falco tinnunculus', 'ANIMAL',
 '动物界>脊索动物门>鸟纲>隼形目>隼科>隼属>红隼',
 '山地、旷野、城市上空',
 '小型猛禽；雄鸟头灰色、背砖红色具黑斑；雌鸟通体棕褐带纵纹；尾羽末端黑色宽带',
 '常见于城市上空，常悬停定翼捕食',
 'NATIONAL_2', '《中国动物志》鸟纲·隼形目卷', 'APPROVED'),
(21, 126, '豹猫', 'Prionailurus bengalensis', 'ANIMAL',
 '动物界>脊索动物门>哺乳纲>食肉目>猫科>豹猫属>豹猫',
 '山地林区、林缘村庄',
 '体型似家猫；全身布满黑色豹点斑纹；背部有数条黑色纵纹；尾长约为体长一半',
 '夜行性小型猫科动物，华北山林残留种群，体型最小的野生猫科代表',
 'NATIONAL_2', '《中国动物志》兽纲·食肉目卷', 'APPROVED'),
(22, 128, '猪獾', 'Arctonyx collaris', 'ANIMAL',
 '动物界>脊索动物门>哺乳纲>食肉目>鼬科>猪獾属>猪獾',
 '林缘、山坡灌丛、农田',
 '体形粗壮；鼻垫与上唇裸露似猪吻；喉部白色；体毛黑白混杂',
 '夜行性鼬科动物，善挖洞穴居，与狗獾同域分布易混淆',
 'THREE_BENEFICIAL', '《中国动物志》兽纲·食肉目卷', 'APPROVED'),
(23, 132, '狍', 'Capreolus pygargus', 'ANIMAL',
 '动物界>脊索动物门>哺乳纲>偶蹄目>鹿科>狍属>狍',
 '山地林缘、灌丛草地',
 '中小型鹿；臀部具白色心形斑；雄性角仅三叉；尾极短',
 '俗称"傻狍子"，受惊原地回望，华北山地常见有蹄类',
 'THREE_BENEFICIAL', '《中国动物志》兽纲·偶蹄目卷', 'APPROVED'),
(24, 136, '灰喜鹊', 'Cyanopica cyanus', 'ANIMAL',
 '动物界>脊索动物门>鸟纲>雀形目>鸦科>灰喜鹊属>灰喜鹊',
 '城市公园、林缘',
 '头黑色；背肩灰蓝色；尾长呈天蓝色；飞行轻盈',
 '群居性鸟类，常结小群穿梭树间，华北城市常见留鸟',
 'THREE_BENEFICIAL', '《中国动物志》鸟纲·雀形目卷', 'APPROVED'),
(25, 140, '珠颈斑鸠', 'Spilopelia chinensis', 'ANIMAL',
 '动物界>脊索动物门>鸟纲>鸽形目>鸠鸽科>珠颈斑鸠属>珠颈斑鸠',
 '城市公园、居民区绿地',
 '后颈具黑色半环、缀白色珠点；体羽粉褐色；外侧尾羽端部白色',
 '城市常见鸠鸽类，鸣声为低沉"咕咕"，常在地面觅食',
 'THREE_BENEFICIAL', '《中国动物志》鸟纲·鸽形目卷', 'APPROVED'),
(26, 143, '白头鹎', 'Pycnonotus sinensis', 'ANIMAL',
 '动物界>脊索动物门>鸟纲>雀形目>鹎科>鹎属>白头鹎',
 '城市绿地、林缘',
 '头顶黑色，枕部白色；上体橄榄绿；喉白，胸具灰褐色纵纹',
 '又名白头翁，鸣声婉转多变，城市绿地最常见鸟类之一',
 'THREE_BENEFICIAL', '《中国动物志》鸟纲·雀形目卷', 'APPROVED'),
(27, 146, '大山雀', 'Parus minor', 'ANIMAL',
 '动物界>脊索动物门>鸟纲>雀形目>山雀科>山雀属>大山雀',
 '阔叶林、城市公园',
 '头黑色，两颊具白色大斑；背灰绿色；胸腹中央具黑色纵带',
 '活泼好动的小型山雀，常倒挂枝头觅食虫卵',
 'THREE_BENEFICIAL', '《中国动物志》鸟纲·雀形目卷', 'APPROVED'),
(28, 151, '黑斑蛙', 'Pelophylax nigromaculatus', 'ANIMAL',
 '动物界>脊索动物门>两栖纲>无尾目>蛙科>侧褶蛙属>黑斑蛙',
 '稻田、池塘、水沟',
 '背部绿色或褐绿色，具黑斑；背侧褶明显；趾端圆',
 '俗称青蛙，华北最常见两栖类，捕食农业害虫',
 'THREE_BENEFICIAL', '《中国动物志》两栖纲·无尾目卷', 'APPROVED'),
(29, 155, '东北刺猬', 'Erinaceus amurensis', 'ANIMAL',
 '动物界>脊索动物门>哺乳纲>食虫目>猬科>猬属>东北刺猬',
 '林缘、灌丛、城郊荒地',
 '体背覆棘刺；面部尖吻；遇敌蜷缩成刺球',
 '夜行性食虫兽，秋季大量进食后进入蛰伏，城郊常见',
 'THREE_BENEFICIAL', '《中国动物志》兽纲·食虫目卷', 'APPROVED'),
(30, 159, '环颈雉', 'Phasianus colchicus', 'ANIMAL',
 '动物界>脊索动物门>鸟纲>鸡形目>雉科>雉属>环颈雉',
 '草灌丛、农田边缘',
 '雄鸟羽毛华丽，颈部具白色颈环，尾长而尖；雌鸟通体褐色具斑',
 '俗称野鸡，雄鸟清晨鸣叫，草地常见雉类，无人机计数演示目标种之一',
 'THREE_BENEFICIAL', '《中国动物志》鸟纲·鸡形目卷', 'APPROVED');

-- ---------- 5. 自检 ----------
SELECT 'taxon_node' AS t, COUNT(*) AS c FROM taxon_node UNION ALL
SELECT 'species', COUNT(*) FROM species UNION ALL
SELECT 'species_plant', COUNT(*) FROM species WHERE category='PLANT' UNION ALL
SELECT 'species_animal', COUNT(*) FROM species WHERE category='ANIMAL' UNION ALL
SELECT 'species_full_path', COUNT(*) FROM species WHERE class_path IS NOT NULL AND taxon_node_id IS NOT NULL;
-- 预期：taxon_node=118(植物58+动物60), species=30, species_plant=15, species_animal=15, species_full_path=30

-- =====================================================================
-- 成员4 知识实体/三元组/收藏种子
-- 来源：sql/pending/M4-knowledge-data.sql
-- =====================================================================

-- =====================================================================
-- 【成员4 物种知识模块】M4-knowledge-data.sql（第二批种子数据）
-- 内容：知识实体 15 条 + 知识关系三元组 20 条 + 物种收藏 5 条
-- 说明：
--   1) 执行顺序：先 M4-knowledge.sql 建表，且 M4-species-data.sql 已灌入
--      （三元组的 SPECIES 主体引用 species.id 真值 1-30）
--   2) 可重复执行：先 DELETE 再 INSERT；未修改会话级 autocommit
--   3) knowledge_entity.id 1-15 为全组真值：
--      1-6 HABITAT 生境、7-10 FOOD 食物、11-14 BEHAVIOR 行为、15 REGION 地区
--      其中 12(候鸟迁徙)挂 taxon_node_id=115(鸟纲)、13(悬停定翼捕食)挂
--      species_id=10(红隼)——演示两种挂接方式，其余通用实体两个挂接列均为 NULL
--   4) 三元组 relation_type 取值：栖息于/取食/行为/分布于（登记进字段字典）
--   5) 样本表（species_sample / sample_observation）本轮只交结构不灌种子：
--      样本文件 file_id 属成员2 的 file_info 真实上传（一份媒体一条样本），
--      60 条样本数据待成员2/3 提供真实 file_id 清单后由成员4 汇总灌入，不伪造
--   6) 收藏种子使用公共演示账号：user01(id=3)、admin01(id=2)，不伪造专家资格
-- =====================================================================
SET NAMES utf8mb4 COLLATE utf8mb4_general_ci;
USE senzhi;

-- ---------- 清空重灌（本三张表均由成员4 维护） ----------
DELETE FROM knowledge_relation;
DELETE FROM knowledge_entity;
DELETE FROM species_favorite;

-- ---------- 1. 知识实体（15 条） ----------
INSERT INTO knowledge_entity (id, entity_type, name, intro, species_id, taxon_node_id, source) VALUES
(1,  'HABITAT', '温带落叶阔叶林', '华北典型森林生境，以栎类、椴类为主', NULL, NULL, '课程设计构造数据'),
(2,  'HABITAT', '山地针叶林', '以油松、侧柏为主的山地针叶林生境', NULL, NULL, '课程设计构造数据'),
(3,  'HABITAT', '城市湿地', '城市公园与河湖湿地生境', NULL, NULL, '课程设计构造数据'),
(4,  'HABITAT', '林缘灌丛', '林缘与荒坡以荆条、酸枣为主的灌丛生境', NULL, NULL, '课程设计构造数据'),
(5,  'HABITAT', '河湖湿地', '河流湖泊与沿岸滩涂生境', NULL, NULL, '课程设计构造数据'),
(6,  'HABITAT', '城市公园绿地', '城市公园、行道与庭院绿地生境', NULL, NULL, '课程设计构造数据'),
(7,  'FOOD', '植物种子', '鸟类与兽类常见食物来源', NULL, NULL, '课程设计构造数据'),
(8,  'FOOD', '浆果', '灌木浆果类食物，秋冬季鸟类重要食源', NULL, NULL, '课程设计构造数据'),
(9,  'FOOD', '昆虫', '鸟类、刺猬等的主要动物性食物', NULL, NULL, '课程设计构造数据'),
(10, 'FOOD', '水生植物', '雁鸭类在水域取食的沉水与挺水植物', NULL, NULL, '课程设计构造数据'),
(11, 'BEHAVIOR', '夜行性', '夜间活动、白天隐蔽的昼夜节律', NULL, NULL, '课程设计构造数据'),
(12, 'BEHAVIOR', '候鸟迁徙', '随季节长距离往返繁殖地与越冬地的行为', NULL, 115, '课程设计构造数据(挂鸟纲节点)'),
(13, 'BEHAVIOR', '悬停定翼捕食', '在空中定点悬停、锁定地面猎物后俯冲捕食', 10, NULL, '课程设计构造数据(挂红隼物种)'),
(14, 'BEHAVIOR', '蛰伏越冬', '冬季低温期蛰伏洞中、依靠储脂越冬', NULL, NULL, '课程设计构造数据'),
(15, 'REGION', '华北山地', '华北地区中低山及丘陵地带', NULL, NULL, '课程设计构造数据');

-- ---------- 2. 知识关系三元组（20 条，主体-关系-客体均可回溯真实ID） ----------
INSERT INTO knowledge_relation (id, subject_type, subject_ref_id, relation_type, object_type, object_ref_id, relation_desc, source) VALUES
(1,  'SPECIES', 1,  'HABITAT', 'ENTITY', 1, '银杏常见于温带落叶阔叶林与城市绿化', '课程设计构造数据'),
(2,  'SPECIES', 4,  'HABITAT', 'ENTITY', 1, '国槐为城市行道与落叶阔叶林常见种', '课程设计构造数据'),
(3,  'SPECIES', 3,  'HABITAT', 'ENTITY', 2, '油松是华北山地针叶林的建群种', '课程设计构造数据'),
(4,  'SPECIES', 2,  'HABITAT', 'ENTITY', 2, '侧柏多见于干旱阳坡与石灰岩山地', '课程设计构造数据'),
(5,  'SPECIES', 15, 'HABITAT', 'ENTITY', 4, '荆条是林缘灌丛的优势种', '课程设计构造数据'),
(6,  'SPECIES', 16, 'HABITAT', 'ENTITY', 4, '酸枣常与荆条组成灌丛', '课程设计构造数据'),
(7,  'SPECIES', 9,  'HABITAT', 'ENTITY', 3, '鸿雁迁徙季见于城市湿地', '课程设计构造数据'),
(8,  'SPECIES', 30, 'HABITAT', 'ENTITY', 4, '环颈雉偏好草灌丛边缘', '课程设计构造数据'),
(9,  'SPECIES', 6,  'FOOD',   'ENTITY', 7, '猕猴取食植物种子与果实', '课程设计构造数据'),
(10, 'SPECIES', 7,  'FOOD',   'ENTITY', 7, '赤腹松鼠以种子为主食', '课程设计构造数据'),
(11, 'SPECIES', 7,  'FOOD',   'ENTITY', 8, '赤腹松鼠秋冬季大量取食浆果', '课程设计构造数据'),
(12, 'SPECIES', 24, 'FOOD',   'ENTITY', 9, '灰喜鹊繁殖季捕食大量昆虫', '课程设计构造数据'),
(13, 'SPECIES', 26, 'FOOD',   'ENTITY', 8, '白头鹎秋冬以浆果为主食', '课程设计构造数据'),
(14, 'SPECIES', 10, 'FOOD',   'ENTITY', 9, '红隼捕食昆虫、鼠类等', '课程设计构造数据'),
(15, 'SPECIES', 9,  'FOOD',   'ENTITY', 10, '鸿雁在浅水区取食水生植物', '课程设计构造数据'),
(16, 'SPECIES', 8,  'BEHAVIOR',   'ENTITY', 11, '狗獾夜间外出觅食', '课程设计构造数据'),
(17, 'SPECIES', 22, 'BEHAVIOR',   'ENTITY', 11, '猪獾与狗獾同为夜行性', '课程设计构造数据'),
(18, 'SPECIES', 29, 'BEHAVIOR',   'ENTITY', 14, '东北刺猬冬季蛰伏越冬', '课程设计构造数据'),
(19, 'SPECIES', 9,  'BEHAVIOR',   'ENTITY', 12, '鸿雁春秋两季沿湿地迁徙', '课程设计构造数据'),
(20, 'SPECIES', 10, 'BEHAVIOR',   'ENTITY', 13, '红隼典型捕食行为为悬停定翼', '课程设计构造数据');

-- ---------- 3. 物种收藏种子（5 条；user01=3、admin01=2 为公共演示账号） ----------
INSERT INTO species_favorite (id, user_id, species_id) VALUES
(1, 3, 1),   -- user01 收藏 银杏
(2, 3, 9),   -- user01 收藏 鸿雁
(3, 3, 10),  -- user01 收藏 红隼
(4, 3, 24),  -- user01 收藏 灰喜鹊
(5, 2, 6);   -- admin01 收藏 猕猴

-- ---------- 4. 自检 ----------
SELECT 'knowledge_entity' AS t, COUNT(*) AS c FROM knowledge_entity UNION ALL
SELECT 'knowledge_relation', COUNT(*) FROM knowledge_relation UNION ALL
SELECT 'entity_species_linked', COUNT(*) FROM knowledge_entity WHERE species_id IS NOT NULL UNION ALL
SELECT 'entity_taxon_linked', COUNT(*) FROM knowledge_entity WHERE taxon_node_id IS NOT NULL UNION ALL
SELECT 'relation_species_subject', COUNT(*) FROM knowledge_relation WHERE subject_type='SPECIES' UNION ALL
SELECT 'species_favorite', COUNT(*) FROM species_favorite;
-- 预期：knowledge_entity=15, knowledge_relation=20, entity_species_linked=1,
--       entity_taxon_linked=1, relation_species_subject=20, species_favorite=5

-- =====================================================================
-- 成员8 野外任务种子（4 任务 / 12 点位 / 20 观察）
-- 来源：sql/pending/M8-field-1202-data.sql
-- =====================================================================

-- 成员8构造数据，坐标不指向珍稀物种真实位置。只写自己的七张表。
-- 前置：成员1提供 manager/worker，成员7提供 area/project/org；先在同一连接设置下列变量。
-- 变量不设时默认为NULL，不猜测/伪造他人ID。四任务只在前置ID齐全且区域/用户存在时插入。
-- 示例（替换真实ID）：SET @m8_area_id=1,@m8_project_id=1,@m8_org_id=1,@m8_manager_id=1,@m8_worker_id=3;
SET NAMES utf8mb4 COLLATE utf8mb4_general_ci;
-- 仅补导成员8演示数据。未设变量时按真实业务编码/基线账号查询，不写公共表。
SET @m8_area_id=COALESCE(@m8_area_id,(SELECT id FROM work_area WHERE area_code='WA-001' AND deleted=0));
SET @m8_project_id=COALESCE(@m8_project_id,(SELECT id FROM survey_project WHERE project_code='PRJ-2026-001' AND deleted=0));
SET @m8_org_id=COALESCE(@m8_org_id,(SELECT org_id FROM work_area WHERE id=@m8_area_id));
SET @m8_manager_id=COALESCE(@m8_manager_id,(SELECT id FROM sys_user WHERE account='superadmin' AND deleted=0));
SET @m8_worker_id=COALESCE(@m8_worker_id,(SELECT id FROM sys_user WHERE account='user01' AND deleted=0));
-- 调用方先选择目标数据库，本文件不切库、不建库、不清空。
-- 仅用于成员7 WA-001 松山演示区；不适用于任意作业区。先用联调配置.sql查找真实ID。
-- 不创建/修改成员7的表；校验活动区域、单位、项目关联及任务范围包含关系。
SET @m8_demo_boundary='[[115.494,40.513],[115.508,40.513],[115.508,40.525],[115.494,40.525],[115.494,40.513]]';
SET @m8_area_boundary=(SELECT boundary_geojson FROM work_area WHERE id=@m8_area_id);
SET @m8_area_version=(SELECT version_no FROM work_area WHERE id=@m8_area_id);
SET @m8_ready=EXISTS(
 SELECT 1 FROM work_area a
 JOIN project_area pa ON pa.area_id=a.id AND pa.project_id=@m8_project_id AND pa.deleted=0
 JOIN survey_project p ON p.id=pa.project_id AND p.deleted=0 AND p.status='ACTIVE'
 WHERE a.id=@m8_area_id AND a.area_code='WA-001' AND a.node_type='AREA'
 AND a.deleted=0 AND a.status='ACTIVE' AND a.org_id=@m8_org_id AND p.org_id=@m8_org_id
 AND a.boundary_type IN ('POLYGON','RECTANGLE')
 -- WKB往返统一为SRID 0，避免MySQL 8 GeoJSON默认SRID 4326与WKT的0不匹配。
 AND ST_Contains(ST_GeomFromGeoJSON(a.boundary_geojson),
     ST_GeomFromText('POLYGON((115.494 40.513,115.508 40.513,115.508 40.525,115.494 40.525,115.494 40.513))', 4326, 'axis-order=long-lat'))=1)
 AND EXISTS(SELECT 1 FROM sys_user WHERE id=@m8_manager_id AND deleted=0 AND status='ENABLED')
 AND EXISTS(SELECT 1 FROM sys_user WHERE id=@m8_worker_id AND deleted=0 AND status='ENABLED');
-- 已有同编号任务不迁移、不覆盖。旧版坐标或不同账号/区域应另建隔离库验证。
SET @m8_ready=@m8_ready AND NOT EXISTS(
 SELECT 1 FROM field_task WHERE task_no IN ('M8-T-001','M8-T-002','M8-T-003','M8-T-004')
 AND (deleted<>0 OR NOT (work_area_id <=> @m8_area_id) OR NOT (project_id <=> @m8_project_id)
 OR NOT (org_id <=> @m8_org_id) OR NOT (create_by <=> @m8_manager_id)
 OR NOT (boundary_json <=> @m8_demo_boundary)
 OR (executor_id IS NOT NULL AND NOT (executor_id <=> @m8_worker_id))));
-- 原始区域边界/版本来自成员7；仅是模拟状态样例，不代表真实发布授权或材料已齐备。
SET @m8_demo_snapshot=JSON_ARRAY(JSON_OBJECT('areaVersion',CAST(@m8_area_version AS CHAR),
 'areaBoundary',@m8_area_boundary,'taskBoundary',@m8_demo_boundary,'planVersion',1,
 'requirements','演示数据，真实媒体由成员2/4供给后联验','simulation',true));
START TRANSACTION;
INSERT INTO field_task (task_no,name,project_id,org_id,work_area_id,create_by,leader_id,executor_id,exec_type,priority,objective,requirements,start_time,end_time,status,plan_version,boundary_json,plan_snapshot,summary,max_accuracy,min_audio,version) SELECT 'M8-T-001','林地地面调查草稿',@m8_project_id,@m8_org_id,@m8_area_id,@m8_manager_id,@m8_manager_id,NULL,'GROUND','NORMAL','构造样例：记录林地物种，未知物种保留待鉴定','每点至少1张照片；无人机架次需原始影像','2026-12-01 08:00:00','2026-12-13 17:00:00','DRAFT',1,'[[115.494,40.513],[115.508,40.513],[115.508,40.525],[115.494,40.525],[115.494,40.513]]',NULL,'模拟初始化记录；材料不足时正式验收仍会拒绝',50,0,0 WHERE @m8_ready ON DUPLICATE KEY UPDATE task_no=VALUES(task_no);
SET @m8_t1=(SELECT id FROM field_task WHERE task_no='M8-T-001');
INSERT INTO task_plan_point (task_id,plan_version,name,point_type,sort_no,longitude,latitude,required_flag,arrival_radius,min_photos,instructions) SELECT @m8_t1,1,'1-A1','WALK',1,115.497000,40.516000,1,50,1,'构造测试点；现场使用GPS核验' WHERE @m8_ready AND @m8_t1 IS NOT NULL ON DUPLICATE KEY UPDATE task_id=VALUES(task_id);
INSERT INTO task_plan_point (task_id,plan_version,name,point_type,sort_no,longitude,latitude,required_flag,arrival_radius,min_photos,instructions) SELECT @m8_t1,1,'1-A2','WALK',2,115.501000,40.519000,1,50,1,'构造测试点；现场使用GPS核验' WHERE @m8_ready AND @m8_t1 IS NOT NULL ON DUPLICATE KEY UPDATE task_id=VALUES(task_id);
INSERT INTO task_plan_point (task_id,plan_version,name,point_type,sort_no,longitude,latitude,required_flag,arrival_radius,min_photos,instructions) SELECT @m8_t1,1,'1-A3','WALK',3,115.505000,40.522000,1,50,1,'构造测试点；现场使用GPS核验' WHERE @m8_ready AND @m8_t1 IS NOT NULL ON DUPLICATE KEY UPDATE task_id=VALUES(task_id);
INSERT INTO field_task (task_no,name,project_id,org_id,work_area_id,create_by,leader_id,executor_id,exec_type,priority,objective,requirements,start_time,end_time,status,plan_version,boundary_json,plan_snapshot,summary,max_accuracy,min_audio,version) SELECT 'M8-T-002','无人机待接收示例',@m8_project_id,@m8_org_id,@m8_area_id,@m8_manager_id,@m8_manager_id,@m8_worker_id,'UAV','NORMAL','构造样例：记录林地物种，未知物种保留待鉴定','每点至少1张照片；无人机架次需原始影像','2026-12-01 08:00:00','2026-12-13 17:00:00','PUBLISHED',1,'[[115.494,40.513],[115.508,40.513],[115.508,40.525],[115.494,40.525],[115.494,40.513]]',@m8_demo_snapshot,'模拟初始化记录；材料不足时正式验收仍会拒绝',50,0,0 WHERE @m8_ready ON DUPLICATE KEY UPDATE task_no=VALUES(task_no);
SET @m8_t2=(SELECT id FROM field_task WHERE task_no='M8-T-002');
INSERT INTO task_plan_point (task_id,plan_version,name,point_type,sort_no,longitude,latitude,required_flag,arrival_radius,min_photos,instructions) SELECT @m8_t2,1,'2-A1','TAKEOFF',1,115.497000,40.516000,1,50,1,'构造测试点；现场使用GPS核验' WHERE @m8_ready AND @m8_t2 IS NOT NULL ON DUPLICATE KEY UPDATE task_id=VALUES(task_id);
INSERT INTO task_plan_point (task_id,plan_version,name,point_type,sort_no,longitude,latitude,required_flag,arrival_radius,min_photos,instructions) SELECT @m8_t2,1,'2-A2','WALK',2,115.501000,40.519000,1,50,1,'构造测试点；现场使用GPS核验' WHERE @m8_ready AND @m8_t2 IS NOT NULL ON DUPLICATE KEY UPDATE task_id=VALUES(task_id);
INSERT INTO task_plan_point (task_id,plan_version,name,point_type,sort_no,longitude,latitude,required_flag,arrival_radius,min_photos,instructions) SELECT @m8_t2,1,'2-A3','LANDING',3,115.505000,40.522000,1,50,1,'构造测试点；现场使用GPS核验' WHERE @m8_ready AND @m8_t2 IS NOT NULL ON DUPLICATE KEY UPDATE task_id=VALUES(task_id);
INSERT INTO task_plan_line(task_id,plan_version,name,coordinates_json) SELECT @m8_t2,1,'M8构造样线','[[115.497,40.516],[115.501,40.519],[115.505,40.522]]' WHERE @m8_ready AND @m8_t2 IS NOT NULL AND NOT EXISTS(SELECT 1 FROM task_plan_line WHERE task_id=@m8_t2 AND plan_version=1 AND name='M8构造样线');
INSERT INTO field_task (task_no,name,project_id,org_id,work_area_id,create_by,leader_id,executor_id,exec_type,priority,objective,requirements,start_time,end_time,status,plan_version,boundary_json,plan_snapshot,summary,max_accuracy,min_audio,version) SELECT 'M8-T-003','地面现场采集示例',@m8_project_id,@m8_org_id,@m8_area_id,@m8_manager_id,@m8_manager_id,@m8_worker_id,'GROUND','NORMAL','构造样例：记录林地物种，未知物种保留待鉴定','每点至少1张照片；无人机架次需原始影像','2026-12-01 08:00:00','2026-12-13 17:00:00','EXECUTING',1,'[[115.494,40.513],[115.508,40.513],[115.508,40.525],[115.494,40.525],[115.494,40.513]]',@m8_demo_snapshot,'模拟初始化记录；材料不足时正式验收仍会拒绝',50,0,0 WHERE @m8_ready ON DUPLICATE KEY UPDATE task_no=VALUES(task_no);
SET @m8_t3=(SELECT id FROM field_task WHERE task_no='M8-T-003');
INSERT INTO task_plan_point (task_id,plan_version,name,point_type,sort_no,longitude,latitude,required_flag,arrival_radius,min_photos,instructions) SELECT @m8_t3,1,'3-A1','WALK',1,115.497000,40.516000,1,50,1,'构造测试点；现场使用GPS核验' WHERE @m8_ready AND @m8_t3 IS NOT NULL ON DUPLICATE KEY UPDATE task_id=VALUES(task_id);
INSERT INTO task_plan_point (task_id,plan_version,name,point_type,sort_no,longitude,latitude,required_flag,arrival_radius,min_photos,instructions) SELECT @m8_t3,1,'3-A2','WALK',2,115.501000,40.519000,1,50,1,'构造测试点；现场使用GPS核验' WHERE @m8_ready AND @m8_t3 IS NOT NULL ON DUPLICATE KEY UPDATE task_id=VALUES(task_id);
INSERT INTO task_plan_point (task_id,plan_version,name,point_type,sort_no,longitude,latitude,required_flag,arrival_radius,min_photos,instructions) SELECT @m8_t3,1,'3-A3','WALK',3,115.505000,40.522000,1,50,1,'构造测试点；现场使用GPS核验' WHERE @m8_ready AND @m8_t3 IS NOT NULL ON DUPLICATE KEY UPDATE task_id=VALUES(task_id);
INSERT INTO field_task (task_no,name,project_id,org_id,work_area_id,create_by,leader_id,executor_id,exec_type,priority,objective,requirements,start_time,end_time,status,plan_version,boundary_json,plan_snapshot,summary,max_accuracy,min_audio,version) SELECT 'M8-T-004','无人机待验收示例',@m8_project_id,@m8_org_id,@m8_area_id,@m8_manager_id,@m8_manager_id,@m8_worker_id,'UAV','NORMAL','构造样例：记录林地物种，未知物种保留待鉴定','每点至少1张照片；无人机架次需原始影像','2026-12-01 08:00:00','2026-12-13 17:00:00','SUBMITTED',1,'[[115.494,40.513],[115.508,40.513],[115.508,40.525],[115.494,40.525],[115.494,40.513]]',@m8_demo_snapshot,'模拟初始化记录；材料不足时正式验收仍会拒绝',50,0,0 WHERE @m8_ready ON DUPLICATE KEY UPDATE task_no=VALUES(task_no);
SET @m8_t4=(SELECT id FROM field_task WHERE task_no='M8-T-004');
INSERT INTO task_plan_point (task_id,plan_version,name,point_type,sort_no,longitude,latitude,required_flag,arrival_radius,min_photos,instructions) SELECT @m8_t4,1,'4-A1','TAKEOFF',1,115.497000,40.516000,1,50,1,'构造测试点；现场使用GPS核验' WHERE @m8_ready AND @m8_t4 IS NOT NULL ON DUPLICATE KEY UPDATE task_id=VALUES(task_id);
INSERT INTO task_plan_point (task_id,plan_version,name,point_type,sort_no,longitude,latitude,required_flag,arrival_radius,min_photos,instructions) SELECT @m8_t4,1,'4-A2','WALK',2,115.501000,40.519000,1,50,1,'构造测试点；现场使用GPS核验' WHERE @m8_ready AND @m8_t4 IS NOT NULL ON DUPLICATE KEY UPDATE task_id=VALUES(task_id);
INSERT INTO task_plan_point (task_id,plan_version,name,point_type,sort_no,longitude,latitude,required_flag,arrival_radius,min_photos,instructions) SELECT @m8_t4,1,'4-A3','LANDING',3,115.505000,40.522000,1,50,1,'构造测试点；现场使用GPS核验' WHERE @m8_ready AND @m8_t4 IS NOT NULL ON DUPLICATE KEY UPDATE task_id=VALUES(task_id);
INSERT INTO task_plan_line(task_id,plan_version,name,coordinates_json) SELECT @m8_t4,1,'M8构造样线','[[115.497,40.516],[115.501,40.519],[115.505,40.522]]' WHERE @m8_ready AND @m8_t4 IS NOT NULL AND NOT EXISTS(SELECT 1 FROM task_plan_line WHERE task_id=@m8_t4 AND plan_version=1 AND name='M8构造样线');
INSERT INTO observation(user_id,org_id,task_id,work_area_id,point_id,plan_version,species_id,tentative_name,observed_at,quantity,habitat,description,longitude,latitude,coordinate_system,location_source,source_type,source_id,public_scope,status) SELECT @m8_worker_id,@m8_org_id,NULL,@m8_area_id,NULL,1,NULL,'待鉴定','2026-12-01 09:00:00',2,'构造林地生境','M8初始化演示记录，非真实专家鉴定，媒体需联调供给',115.501000,40.519000,'WGS84','SIMULATED','MANUAL',880001,'PRIVATE','APPROVED' WHERE @m8_ready AND NOT EXISTS(SELECT 1 FROM observation WHERE user_id=@m8_worker_id AND source_type='MANUAL' AND source_id=880001);
INSERT INTO observation(user_id,org_id,task_id,work_area_id,point_id,plan_version,species_id,tentative_name,observed_at,quantity,habitat,description,longitude,latitude,coordinate_system,location_source,source_type,source_id,public_scope,status) SELECT @m8_worker_id,@m8_org_id,NULL,@m8_area_id,NULL,1,NULL,'待鉴定','2026-12-01 09:00:00',3,'构造林地生境','M8初始化演示记录，非真实专家鉴定，媒体需联调供给',115.501000,40.519000,'WGS84','SIMULATED','MANUAL',880002,'PRIVATE','APPROVED' WHERE @m8_ready AND NOT EXISTS(SELECT 1 FROM observation WHERE user_id=@m8_worker_id AND source_type='MANUAL' AND source_id=880002);
INSERT INTO observation(user_id,org_id,task_id,work_area_id,point_id,plan_version,species_id,tentative_name,observed_at,quantity,habitat,description,longitude,latitude,coordinate_system,location_source,source_type,source_id,public_scope,status) SELECT @m8_worker_id,@m8_org_id,NULL,@m8_area_id,NULL,1,NULL,'待鉴定','2026-12-01 09:00:00',4,'构造林地生境','M8初始化演示记录，非真实专家鉴定，媒体需联调供给',115.501000,40.519000,'WGS84','SIMULATED','MANUAL',880003,'PRIVATE','APPROVED' WHERE @m8_ready AND NOT EXISTS(SELECT 1 FROM observation WHERE user_id=@m8_worker_id AND source_type='MANUAL' AND source_id=880003);
INSERT INTO observation(user_id,org_id,task_id,work_area_id,point_id,plan_version,species_id,tentative_name,observed_at,quantity,habitat,description,longitude,latitude,coordinate_system,location_source,source_type,source_id,public_scope,status) SELECT @m8_worker_id,@m8_org_id,NULL,@m8_area_id,NULL,1,NULL,'待鉴定','2026-12-01 09:00:00',5,'构造林地生境','M8初始化演示记录，非真实专家鉴定，媒体需联调供给',115.501000,40.519000,'WGS84','SIMULATED','MANUAL',880004,'PRIVATE','APPROVED' WHERE @m8_ready AND NOT EXISTS(SELECT 1 FROM observation WHERE user_id=@m8_worker_id AND source_type='MANUAL' AND source_id=880004);
INSERT INTO observation(user_id,org_id,task_id,work_area_id,point_id,plan_version,species_id,tentative_name,observed_at,quantity,habitat,description,longitude,latitude,coordinate_system,location_source,source_type,source_id,public_scope,status) SELECT @m8_worker_id,@m8_org_id,NULL,@m8_area_id,NULL,1,NULL,'待鉴定','2026-12-01 09:00:00',1,'构造林地生境','M8初始化演示记录，非真实专家鉴定，媒体需联调供给',115.501000,40.519000,'WGS84','SIMULATED','MANUAL',880005,'PRIVATE','APPROVED' WHERE @m8_ready AND NOT EXISTS(SELECT 1 FROM observation WHERE user_id=@m8_worker_id AND source_type='MANUAL' AND source_id=880005);
INSERT INTO observation(user_id,org_id,task_id,work_area_id,point_id,plan_version,species_id,tentative_name,observed_at,quantity,habitat,description,longitude,latitude,coordinate_system,location_source,source_type,source_id,public_scope,status) SELECT @m8_worker_id,@m8_org_id,@m8_t3,@m8_area_id,NULL,1,NULL,'待鉴定','2026-12-01 09:00:00',2,'构造林地生境','M8初始化演示记录，非真实专家鉴定，媒体需联调供给',115.501000,40.519000,'WGS84','SIMULATED','FIELD',880006,'PRIVATE','DRAFT' WHERE @m8_ready AND NOT EXISTS(SELECT 1 FROM observation WHERE user_id=@m8_worker_id AND source_type='FIELD' AND source_id=880006);
INSERT INTO observation(user_id,org_id,task_id,work_area_id,point_id,plan_version,species_id,tentative_name,observed_at,quantity,habitat,description,longitude,latitude,coordinate_system,location_source,source_type,source_id,public_scope,status) SELECT @m8_worker_id,@m8_org_id,@m8_t3,@m8_area_id,NULL,1,NULL,'待鉴定','2026-12-01 09:00:00',3,'构造林地生境','M8初始化演示记录，非真实专家鉴定，媒体需联调供给',115.501000,40.519000,'WGS84','SIMULATED','FIELD',880007,'PRIVATE','DRAFT' WHERE @m8_ready AND NOT EXISTS(SELECT 1 FROM observation WHERE user_id=@m8_worker_id AND source_type='FIELD' AND source_id=880007);
INSERT INTO observation(user_id,org_id,task_id,work_area_id,point_id,plan_version,species_id,tentative_name,observed_at,quantity,habitat,description,longitude,latitude,coordinate_system,location_source,source_type,source_id,public_scope,status) SELECT @m8_worker_id,@m8_org_id,@m8_t3,@m8_area_id,NULL,1,NULL,'待鉴定','2026-12-01 09:00:00',4,'构造林地生境','M8初始化演示记录，非真实专家鉴定，媒体需联调供给',115.501000,40.519000,'WGS84','SIMULATED','FIELD',880008,'PRIVATE','DRAFT' WHERE @m8_ready AND NOT EXISTS(SELECT 1 FROM observation WHERE user_id=@m8_worker_id AND source_type='FIELD' AND source_id=880008);
INSERT INTO observation(user_id,org_id,task_id,work_area_id,point_id,plan_version,species_id,tentative_name,observed_at,quantity,habitat,description,longitude,latitude,coordinate_system,location_source,source_type,source_id,public_scope,status) SELECT @m8_worker_id,@m8_org_id,@m8_t3,@m8_area_id,NULL,1,NULL,'待鉴定','2026-12-01 09:00:00',5,'构造林地生境','M8初始化演示记录，非真实专家鉴定，媒体需联调供给',115.501000,40.519000,'WGS84','SIMULATED','FIELD',880009,'PRIVATE','DRAFT' WHERE @m8_ready AND NOT EXISTS(SELECT 1 FROM observation WHERE user_id=@m8_worker_id AND source_type='FIELD' AND source_id=880009);
INSERT INTO observation(user_id,org_id,task_id,work_area_id,point_id,plan_version,species_id,tentative_name,observed_at,quantity,habitat,description,longitude,latitude,coordinate_system,location_source,source_type,source_id,public_scope,status) SELECT @m8_worker_id,@m8_org_id,@m8_t3,@m8_area_id,NULL,1,NULL,'待鉴定','2026-12-01 09:00:00',1,'构造林地生境','M8初始化演示记录，非真实专家鉴定，媒体需联调供给',115.501000,40.519000,'WGS84','SIMULATED','FIELD',880010,'PRIVATE','DRAFT' WHERE @m8_ready AND NOT EXISTS(SELECT 1 FROM observation WHERE user_id=@m8_worker_id AND source_type='FIELD' AND source_id=880010);
INSERT INTO observation(user_id,org_id,task_id,work_area_id,point_id,plan_version,species_id,tentative_name,observed_at,quantity,habitat,description,longitude,latitude,coordinate_system,location_source,source_type,source_id,public_scope,status) SELECT @m8_worker_id,@m8_org_id,@m8_t3,@m8_area_id,NULL,1,NULL,'待鉴定','2026-12-01 09:00:00',2,'构造林地生境','M8初始化演示记录，非真实专家鉴定，媒体需联调供给',115.501000,40.519000,'WGS84','SIMULATED','FIELD',880011,'PRIVATE','SUBMITTED' WHERE @m8_ready AND NOT EXISTS(SELECT 1 FROM observation WHERE user_id=@m8_worker_id AND source_type='FIELD' AND source_id=880011);
INSERT INTO observation(user_id,org_id,task_id,work_area_id,point_id,plan_version,species_id,tentative_name,observed_at,quantity,habitat,description,longitude,latitude,coordinate_system,location_source,source_type,source_id,public_scope,status) SELECT @m8_worker_id,@m8_org_id,@m8_t3,@m8_area_id,NULL,1,NULL,'待鉴定','2026-12-01 09:00:00',3,'构造林地生境','M8初始化演示记录，非真实专家鉴定，媒体需联调供给',115.501000,40.519000,'WGS84','SIMULATED','FIELD',880012,'PRIVATE','SUBMITTED' WHERE @m8_ready AND NOT EXISTS(SELECT 1 FROM observation WHERE user_id=@m8_worker_id AND source_type='FIELD' AND source_id=880012);
INSERT INTO observation(user_id,org_id,task_id,work_area_id,point_id,plan_version,species_id,tentative_name,observed_at,quantity,habitat,description,longitude,latitude,coordinate_system,location_source,source_type,source_id,public_scope,status) SELECT @m8_worker_id,@m8_org_id,@m8_t3,@m8_area_id,NULL,1,NULL,'待鉴定','2026-12-01 09:00:00',4,'构造林地生境','M8初始化演示记录，非真实专家鉴定，媒体需联调供给',115.501000,40.519000,'WGS84','SIMULATED','FIELD',880013,'PRIVATE','SUBMITTED' WHERE @m8_ready AND NOT EXISTS(SELECT 1 FROM observation WHERE user_id=@m8_worker_id AND source_type='FIELD' AND source_id=880013);
INSERT INTO observation(user_id,org_id,task_id,work_area_id,point_id,plan_version,species_id,tentative_name,observed_at,quantity,habitat,description,longitude,latitude,coordinate_system,location_source,source_type,source_id,public_scope,status) SELECT @m8_worker_id,@m8_org_id,@m8_t3,@m8_area_id,NULL,1,NULL,'待鉴定','2026-12-01 09:00:00',5,'构造林地生境','M8初始化演示记录，非真实专家鉴定，媒体需联调供给',115.501000,40.519000,'WGS84','SIMULATED','FIELD',880014,'PRIVATE','SUBMITTED' WHERE @m8_ready AND NOT EXISTS(SELECT 1 FROM observation WHERE user_id=@m8_worker_id AND source_type='FIELD' AND source_id=880014);
INSERT INTO observation(user_id,org_id,task_id,work_area_id,point_id,plan_version,species_id,tentative_name,observed_at,quantity,habitat,description,longitude,latitude,coordinate_system,location_source,source_type,source_id,public_scope,status) SELECT @m8_worker_id,@m8_org_id,@m8_t3,@m8_area_id,NULL,1,NULL,'待鉴定','2026-12-01 09:00:00',1,'构造林地生境','M8初始化演示记录，非真实专家鉴定，媒体需联调供给',115.501000,40.519000,'WGS84','SIMULATED','FIELD',880015,'PRIVATE','SUBMITTED' WHERE @m8_ready AND NOT EXISTS(SELECT 1 FROM observation WHERE user_id=@m8_worker_id AND source_type='FIELD' AND source_id=880015);
INSERT INTO observation(user_id,org_id,task_id,work_area_id,point_id,plan_version,species_id,tentative_name,observed_at,quantity,habitat,description,longitude,latitude,coordinate_system,location_source,source_type,source_id,public_scope,status) SELECT @m8_worker_id,@m8_org_id,@m8_t4,@m8_area_id,NULL,1,NULL,'待鉴定','2026-12-01 09:00:00',2,'构造林地生境','M8初始化演示记录，非真实专家鉴定，媒体需联调供给',115.501000,40.519000,'WGS84','SIMULATED','FIELD',880016,'PRIVATE','SUBMITTED' WHERE @m8_ready AND NOT EXISTS(SELECT 1 FROM observation WHERE user_id=@m8_worker_id AND source_type='FIELD' AND source_id=880016);
INSERT INTO observation(user_id,org_id,task_id,work_area_id,point_id,plan_version,species_id,tentative_name,observed_at,quantity,habitat,description,longitude,latitude,coordinate_system,location_source,source_type,source_id,public_scope,status) SELECT @m8_worker_id,@m8_org_id,@m8_t4,@m8_area_id,NULL,1,NULL,'待鉴定','2026-12-01 09:00:00',3,'构造林地生境','M8初始化演示记录，非真实专家鉴定，媒体需联调供给',115.501000,40.519000,'WGS84','SIMULATED','FIELD',880017,'PRIVATE','SUBMITTED' WHERE @m8_ready AND NOT EXISTS(SELECT 1 FROM observation WHERE user_id=@m8_worker_id AND source_type='FIELD' AND source_id=880017);
INSERT INTO observation(user_id,org_id,task_id,work_area_id,point_id,plan_version,species_id,tentative_name,observed_at,quantity,habitat,description,longitude,latitude,coordinate_system,location_source,source_type,source_id,public_scope,status) SELECT @m8_worker_id,@m8_org_id,@m8_t4,@m8_area_id,NULL,1,NULL,'待鉴定','2026-12-01 09:00:00',4,'构造林地生境','M8初始化演示记录，非真实专家鉴定，媒体需联调供给',115.501000,40.519000,'WGS84','SIMULATED','FIELD',880018,'PRIVATE','SUBMITTED' WHERE @m8_ready AND NOT EXISTS(SELECT 1 FROM observation WHERE user_id=@m8_worker_id AND source_type='FIELD' AND source_id=880018);
INSERT INTO observation(user_id,org_id,task_id,work_area_id,point_id,plan_version,species_id,tentative_name,observed_at,quantity,habitat,description,longitude,latitude,coordinate_system,location_source,source_type,source_id,public_scope,status) SELECT @m8_worker_id,@m8_org_id,@m8_t4,@m8_area_id,NULL,1,NULL,'待鉴定','2026-12-01 09:00:00',5,'构造林地生境','M8初始化演示记录，非真实专家鉴定，媒体需联调供给',115.501000,40.519000,'WGS84','SIMULATED','FIELD',880019,'PRIVATE','SUBMITTED' WHERE @m8_ready AND NOT EXISTS(SELECT 1 FROM observation WHERE user_id=@m8_worker_id AND source_type='FIELD' AND source_id=880019);
INSERT INTO observation(user_id,org_id,task_id,work_area_id,point_id,plan_version,species_id,tentative_name,observed_at,quantity,habitat,description,longitude,latitude,coordinate_system,location_source,source_type,source_id,public_scope,status) SELECT @m8_worker_id,@m8_org_id,@m8_t4,@m8_area_id,NULL,1,NULL,'待鉴定','2026-12-01 09:00:00',1,'构造林地生境','M8初始化演示记录，非真实专家鉴定，媒体需联调供给',115.501000,40.519000,'WGS84','SIMULATED','FIELD',880020,'PRIVATE','SUBMITTED' WHERE @m8_ready AND NOT EXISTS(SELECT 1 FROM observation WHERE user_id=@m8_worker_id AND source_type='FIELD' AND source_id=880020);
COMMIT;
SELECT IF(@m8_ready,'M8演示数据初始化完成；分派仍须真实作业人员角色及单位成员关系，验收仍需媒体契约','未初始化：关联ID/松山边界不匹配，或存在旧版同编号任务；请检查前置条件，勿覆盖已有数据') AS result;
SELECT 'tasks' AS item,COUNT(*) AS total FROM field_task WHERE task_no IN ('M8-T-001','M8-T-002','M8-T-003','M8-T-004') UNION ALL SELECT 'points',COUNT(*) FROM task_plan_point WHERE task_id IN (@m8_t1,@m8_t2,@m8_t3,@m8_t4) UNION ALL SELECT 'observations',COUNT(*) FROM observation WHERE source_id BETWEEN 880001 AND 880020 AND user_id=@m8_worker_id;

-- =====================================================================
-- 待补充（暂未合并）
-- · 成员2/3 的样本 60 条（需真实 file_id 清单）
-- =====================================================================

-- =====================================================================
-- 六类身份账号补全（任务书 11：配置管理者、作业人员、专家、普通用户及两类管理员）
-- 追加到 sql/02-init-data.sql 末尾（在现有的 3 个账号之后）
-- 口令统一 123456，摘要同现有账号
-- =====================================================================

-- 先清（可重复执行）
DELETE FROM expert_profile;
DELETE FROM sys_org_member;

-- ---------- 新增 5 个账号（共 8 个，覆盖 6 类身份）----------
INSERT INTO sys_user (id, account, password_hash, real_name, email, status,
                      security_question, security_answer_hash, create_by) VALUES
(4, 'expert01',
 '68a654c030a48120c6065dce9d9a3ed207a397edc42bda775a5ca336ae1e2b2d',
 '张明', 'expert01@bjfu.edu.cn', 'ENABLED',
 '你的学校简称', '65d1124bf2dedbe3539f2dd9dff8c0b47665574b9c8d907fad815f01e4fc5454', 1),
(5, 'worker01',
 '68a654c030a48120c6065dce9d9a3ed207a397edc42bda775a5ca336ae1e2b2d',
 '王林', 'worker01@bjfu.edu.cn', 'ENABLED',
 '你的学校简称', '65d1124bf2dedbe3539f2dd9dff8c0b47665574b9c8d907fad815f01e4fc5454', 1),
(6, 'orgmgrA',
 '68a654c030a48120c6065dce9d9a3ed207a397edc42bda775a5ca336ae1e2b2d',
 '李甲', 'orgmgrA@bjfu.edu.cn', 'ENABLED',
 '你的学校简称', '65d1124bf2dedbe3539f2dd9dff8c0b47665574b9c8d907fad815f01e4fc5454', 1),
(7, 'orgmgrB',
 '68a654c030a48120c6065dce9d9a3ed207a397edc42bda775a5ca336ae1e2b2d',
 '赵乙', 'orgmgrB@bjfu.edu.cn', 'ENABLED',
 '你的学校简称', '65d1124bf2dedbe3539f2dd9dff8c0b47665574b9c8d907fad815f01e4fc5454', 1),
(8, 'user02',
 '68a654c030a48120c6065dce9d9a3ed207a397edc42bda775a5ca336ae1e2b2d',
 '陈小满', 'user02@bjfu.edu.cn', 'ENABLED',
 '你的学校简称', '65d1124bf2dedbe3539f2dd9dff8c0b47665574b9c8d907fad815f01e4fc5454', NULL);

-- ---------- 角色绑定 ----------
-- role_id：1=USER 2=EXPERT 3=FIELD_WORKER 4=ORG_MANAGER 5=ADMIN 6=SUPER_ADMIN
INSERT INTO sys_user_role (user_id, role_id, status, grant_by, grant_time) VALUES
(4, 1, 'ACTIVE', 1, NOW()),   -- expert01  = 注册用户
(4, 2, 'ACTIVE', 2, NOW()),   --            + 专家（已认证）
(5, 1, 'ACTIVE', 1, NOW()),   -- worker01  = 注册用户
(5, 3, 'ACTIVE', 6, NOW()),   --            + 作业人员
(6, 1, 'ACTIVE', 1, NOW()),   -- orgmgrA   = 注册用户
(6, 4, 'ACTIVE', 1, NOW()),   --            + 单位管理者（甲单位）
(7, 1, 'ACTIVE', 1, NOW()),   -- orgmgrB   = 注册用户
(7, 4, 'ACTIVE', 1, NOW()),   --            + 单位管理者（乙单位）
(8, 1, 'ACTIVE', NULL, NOW());-- user02    = 注册用户

-- ---------- 专家档案（expert01 已认证，演示可直接进专家工作台）----------
INSERT INTO expert_profile (user_id, direction, intro, cert_status, audit_opinion, audit_by, audit_time) VALUES
(4, '植物分类', '从事林木分类与鉴定 8 年，擅长华北地区常见树种识别。', 'APPROVED', '材料齐全，通过', 2, NOW());

-- ---------- 单位成员关系 ----------
INSERT INTO sys_org_member (org_id, user_id, duty, status, join_time, create_by) VALUES
(1, 6, '单位管理者', 'ACTIVE', NOW(), 1),   -- 甲单位：李甲
(1, 5, '作业人员',   'ACTIVE', NOW(), 6),   -- 甲单位：王林
(2, 7, '单位管理者', 'ACTIVE', NOW(), 1);   -- 乙单位：赵乙

-- ---------- 自检 ----------
SELECT '账号总数' AS 项, COUNT(*) AS 值 FROM sys_user
UNION ALL SELECT '角色绑定', COUNT(*) FROM sys_user_role
UNION ALL SELECT '专家档案', COUNT(*) FROM expert_profile
UNION ALL SELECT '单位成员', COUNT(*) FROM sys_org_member;

-- 外部接口配置（课程演示默认走模拟结果；接入真实接口时把 call_mode 改为 REMOTE_API 并填 base_url/secret_key）
INSERT INTO api_config (api_code, api_name, base_url, secret_key, call_mode, status, remark) VALUES
('SPECIES_IDENTIFY','物种图像识别','https://api.example.com/v1/identify',NULL,'SIMULATED','ACTIVE','课程演示使用模拟结果，接入真实接口时切换为远程'),
('SPECIES_AUDIO','物种声音识别','https://api.example.com/v1/audio',NULL,'SIMULATED','ACTIVE','课程演示使用模拟结果'),
('EXPORT_SERVICE','导出服务','https://api.example.com/v1/export',NULL,'SIMULATED','INACTIVE','作业区与任务导出，停用时不对外提供');

-- 物种配图路径回填（M4 物种配图；图片在 static/img/species/{id}.jpg，仅存路径）
UPDATE species SET cover_image = '/static/img/species/1.jpg' WHERE id = 1;
UPDATE species SET cover_image = '/static/img/species/2.jpg' WHERE id = 2;
UPDATE species SET cover_image = '/static/img/species/3.jpg' WHERE id = 3;
UPDATE species SET cover_image = '/static/img/species/4.jpg' WHERE id = 4;
UPDATE species SET cover_image = '/static/img/species/5.jpg' WHERE id = 5;
UPDATE species SET cover_image = '/static/img/species/6.jpg' WHERE id = 6;
UPDATE species SET cover_image = '/static/img/species/7.jpg' WHERE id = 7;
UPDATE species SET cover_image = '/static/img/species/8.jpg' WHERE id = 8;
UPDATE species SET cover_image = '/static/img/species/9.jpg' WHERE id = 9;
UPDATE species SET cover_image = '/static/img/species/10.jpg' WHERE id = 10;
UPDATE species SET cover_image = '/static/img/species/11.jpg' WHERE id = 11;
UPDATE species SET cover_image = '/static/img/species/12.jpg' WHERE id = 12;
UPDATE species SET cover_image = '/static/img/species/13.jpg' WHERE id = 13;
UPDATE species SET cover_image = '/static/img/species/14.jpg' WHERE id = 14;
UPDATE species SET cover_image = '/static/img/species/15.jpg' WHERE id = 15;
UPDATE species SET cover_image = '/static/img/species/16.jpg' WHERE id = 16;
UPDATE species SET cover_image = '/static/img/species/17.jpg' WHERE id = 17;
UPDATE species SET cover_image = '/static/img/species/18.jpg' WHERE id = 18;
UPDATE species SET cover_image = '/static/img/species/19.jpg' WHERE id = 19;
UPDATE species SET cover_image = '/static/img/species/20.jpg' WHERE id = 20;
UPDATE species SET cover_image = '/static/img/species/21.jpg' WHERE id = 21;
UPDATE species SET cover_image = '/static/img/species/22.jpg' WHERE id = 22;
UPDATE species SET cover_image = '/static/img/species/23.jpg' WHERE id = 23;
UPDATE species SET cover_image = '/static/img/species/24.jpg' WHERE id = 24;
UPDATE species SET cover_image = '/static/img/species/25.jpg' WHERE id = 25;
UPDATE species SET cover_image = '/static/img/species/26.jpg' WHERE id = 26;
UPDATE species SET cover_image = '/static/img/species/27.jpg' WHERE id = 27;
UPDATE species SET cover_image = '/static/img/species/28.jpg' WHERE id = 28;
UPDATE species SET cover_image = '/static/img/species/29.jpg' WHERE id = 29;
UPDATE species SET cover_image = '/static/img/species/30.jpg' WHERE id = 30;
