-- =====================================================================
-- 02-init-data.sql  —— 骨架初始化数据（可重复执行）
-- 口令统一 123456，摘要 = SHA-256("123456" + "senzhi2026")
-- 用法：mysql -uroot -p123456 < sql/02-init-data.sql
-- =====================================================================
SET NAMES utf8mb4;
USE senzhi;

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
(5, 'ADMIN',        '系统管理员', 0, 'USER_ADMIN,ROLE_GRANT,CONTENT_AUDIT,LOG,CONFIG,EXPERT_DISPATCH,EXPERT_CLOSE',    '初始化脚本创建'),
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
  SELECT 'member6-community-demo-01' AS demo_key, @seed_super AS user_id, '记录格式便于复核。' AS content, 'VISIBLE' AS status, '2026-01-11 10:00:00' AS create_time
  UNION ALL SELECT 'member6-community-demo-02', @seed_user, '能否加一份叶形记录表？', 'VISIBLE', '2026-01-12 10:00:00'
  UNION ALL SELECT 'member6-community-demo-03', @seed_admin, '请补充叶片背面特征。', 'VISIBLE', '2026-01-13 10:00:00'
  UNION ALL SELECT 'member6-community-demo-04', @seed_user, '课程演示用的隐藏评论。', 'HIDDEN', '2026-01-14 10:00:00'
  UNION ALL SELECT 'member6-community-demo-09', @seed_super, '课程演示：下架前已有的评论。', 'VISIBLE', '2026-01-15 10:00:00'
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
-- 待补充（暂未合并）
-- · 成员8 野外种子：需 sys_org 单位 + work_area 边界匹配后执行
-- · 成员4 物种 ≥30 / 知识关系 20 / 样本 60
-- · 成员2 识图与文件数据
-- =====================================================================
