-- =====================================================================
-- 森知平台  建表脚本（骨架版 v1.1-mini）
-- 数据库：MySQL 8.0   字符集：utf8mb4   引擎：InnoDB
-- 说明：
--   1) 骨架阶段只建「登录与权限」3 张表，其余 38 张表由各模块负责人在
--      表结构评审后追加到本文件（见 docs/成员分工-v1.0 第 2 节表归属裁定）。
--   2) 本文件可重复执行：先 DROP TABLE IF EXISTS 再 CREATE。
--   3) 已包含的问题修复（对应 问题汇总-2026-11-30）：
--      - B4 重置密码：sys_user 增加 security_question / security_answer_hash
--      - B1 软删+唯一键冲突：sys_user_role 只用 status(ACTIVE/REVOKED) 表达撤销，
--        不再使用 deleted 字段，避免「撤销后重新授权」撞唯一键
--   4) 未沿用基线的「无物理外键」做法：本骨架 3 张表带物理外键，
--      后续 38 张表是否加外键由组会决定（报告需补逻辑外键清单）。
-- =====================================================================

SET NAMES utf8mb4;

CREATE DATABASE IF NOT EXISTS senzhi
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_general_ci;
USE senzhi;

DROP TABLE IF EXISTS operation_log;
DROP TABLE IF EXISTS biz_history;
DROP TABLE IF EXISTS notification;
DROP TABLE IF EXISTS bulletin;
DROP TABLE IF EXISTS api_config;
DROP TABLE IF EXISTS sys_org_member;
DROP TABLE IF EXISTS sys_org;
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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户';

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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色';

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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户角色关系';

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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='单位';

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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='单位成员关系';

CREATE TABLE notification (
  id          BIGINT        NOT NULL AUTO_INCREMENT,
  receiver_id BIGINT        NOT NULL COMMENT '接收人',
  biz_type    VARCHAR(30)   NOT NULL COMMENT 'TASK_ASSIGN/SUPPLEMENT/REPLY/REVIEW_RETURN/EXPERT_AUDIT',
  biz_id      BIGINT        NOT NULL COMMENT '业务对象ID',
  title       VARCHAR(200)  NOT NULL,
  content     VARCHAR(1000) NOT NULL,
  read_flag   TINYINT       NOT NULL DEFAULT 0 COMMENT '0未读 1已读',
  create_time DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_notify_biz (receiver_id, biz_type, biz_id),
  KEY idx_noti_receiver (receiver_id, read_flag)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='站内通知';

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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='业务状态历史';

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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='关键操作日志';

CREATE TABLE api_config (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  api_code    VARCHAR(50)  NOT NULL,
  api_name    VARCHAR(100) NOT NULL,
  base_url    VARCHAR(300) DEFAULT NULL,
  secret_key  VARCHAR(200) DEFAULT NULL COMMENT '仅后端使用，禁止下发前端',
  call_mode   VARCHAR(20)  NOT NULL DEFAULT 'SIMULATED' COMMENT 'SIMULATED/REMOTE_API',
  status      VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
  remark      VARCHAR(300) DEFAULT NULL,
  create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  deleted     TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_api_code (api_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='外部接口配置';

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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='公告';
