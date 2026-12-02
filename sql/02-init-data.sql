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
 '国家二级', '《中国动物志》兽纲·灵长目卷', 'APPROVED'),
(7, 110, '赤腹松鼠', 'Callosciurus erythraeus', 'ANIMAL',
 '动物界>脊索动物门>哺乳纲>啮齿目>松鼠科>丽松鼠属>赤腹松鼠',
 '阔叶林、城市公园',
 '中小型松鼠；背部橄榄灰褐色，腹部及四肢内侧赤红色；尾蓬松',
 '树栖性啮齿类，常见于城市绿地与林缘',
 '三有名录', '《中国动物志》兽纲·啮齿目卷', 'APPROVED'),
(8, 114, '狗獾', 'Meles meles', 'ANIMAL',
 '动物界>脊索动物门>哺乳纲>食肉目>鼬科>獾属>狗獾',
 '林缘、灌丛、田野',
 '体形粗壮；头尖吻长，面部具黑白相间条纹；背部灰褐，四肢黑棕色',
 '夜行性鼬科动物，善于掘土穴居，华北丘陵常见',
 '三有名录', '《中国动物志》兽纲·食肉目卷', 'APPROVED'),
(9, 119, '鸿雁', 'Anser cygnoides', 'ANIMAL',
 '动物界>脊索动物门>鸟纲>雁形目>鸭科>雁属>鸿雁',
 '湖泊、湿地、稻田',
 '体型大，颈较长；嘴黑色，额基具白色细带；体羽灰褐色，下腹及尾下白色',
 '候鸟，家鹅的祖先之一，迁徙季结群见于华北湿地',
 '国家二级', '《中国动物志》鸟纲·雁形目卷', 'APPROVED'),
(10, 123, '红隼', 'Falco tinnunculus', 'ANIMAL',
 '动物界>脊索动物门>鸟纲>隼形目>隼科>隼属>红隼',
 '山地、旷野、城市上空',
 '小型猛禽；雄鸟头灰色、背砖红色具黑斑；雌鸟通体棕褐带纵纹；尾羽末端黑色宽带',
 '常见于城市上空，常悬停定翼捕食',
 '国家二级', '《中国动物志》鸟纲·隼形目卷', 'APPROVED');

-- ---------- 5. 自检 ----------
SELECT 'taxon_node' AS t, COUNT(*) AS c FROM taxon_node UNION ALL
SELECT 'species', COUNT(*) FROM species UNION ALL
SELECT 'species_plant', COUNT(*) FROM species WHERE category='PLANT' UNION ALL
SELECT 'species_animal', COUNT(*) FROM species WHERE category='ANIMAL' UNION ALL
SELECT 'species_full_path', COUNT(*) FROM species WHERE class_path IS NOT NULL AND taxon_node_id IS NOT NULL;
-- 预期：taxon_node=49(植物25+动物24), species=10, species_plant=5, species_animal=5, species_full_path=10

-- =====================================================================
-- 待补充（暂未合并）
-- · 成员8 野外种子：需 sys_org 单位 + work_area 边界匹配后执行
-- · 成员4 物种 ≥30 / 知识关系 20 / 样本 60
-- · 成员2 识图与文件数据
-- =====================================================================
