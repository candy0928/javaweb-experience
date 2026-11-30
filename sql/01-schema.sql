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
