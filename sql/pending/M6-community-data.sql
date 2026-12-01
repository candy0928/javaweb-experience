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
