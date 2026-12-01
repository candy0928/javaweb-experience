-- 虚构课程演示数据。观察与附件关联留空。
-- 本脚本只提供社区五表的静态演示数据。
-- 通知和公共业务历史通过后续应用层流程验证。
-- 先准备组长骨架及其账号，再加载社区 DDL；在隔离库中单会话串行运行。
-- 任一演示账号缺失、停用或软删时跳过全部插入，先修正前置条件。
-- 重跑按帖子固定标识、点赞唯一键及子记录原始身份补缺，保留已存在的记录。
-- 子记录重跑依赖原始创建人（或原始操作者）及时间，演示值不得被复用于普通内容。
-- 通过外连接查重，符合 MySQL 对 INSERT ... SELECT 的目标表读取限制。
-- 本脚本没有自动异常处理。执行方遇错必须停止后续语句，在同一会话执行 ROLLBACK，并检查五表实际行数。

SET @seed_super = (SELECT id FROM sys_user WHERE account = 'superadmin' AND deleted = 0 AND status = 'ENABLED');
SET @seed_admin = (SELECT id FROM sys_user WHERE account = 'admin01' AND deleted = 0 AND status = 'ENABLED');
SET @seed_user = (SELECT id FROM sys_user WHERE account = 'user01' AND deleted = 0 AND status = 'ENABLED');
SET @seed_ready = (@seed_super IS NOT NULL AND @seed_admin IS NOT NULL AND @seed_user IS NOT NULL);
SELECT @seed_ready AS community_seed_accounts_ready;

START TRANSACTION;

INSERT INTO post (
  demo_key, author_id, category, title, content, status, observation_id,
  publish_time, review_opinion, create_by, create_time
)
SELECT seed.demo_key, seed.author_id, seed.category, seed.title, seed.content,
       seed.status, NULL, seed.publish_time, seed.review_opinion, seed.author_id, '2026-01-01 10:00:00'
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
) AS seed
LEFT JOIN post AS existing ON existing.demo_key = seed.demo_key
WHERE @seed_ready = 1 AND existing.id IS NULL;

INSERT INTO post_comment (post_id, user_id, content, status, create_by, create_time)
SELECT p.id, seed.user_id, seed.content, seed.status, seed.user_id, seed.create_time
FROM (
  SELECT 'member6-community-demo-01' AS demo_key, @seed_super AS user_id, '记录格式便于复核。' AS content, 'VISIBLE' AS status, '2026-01-11 10:00:00' AS create_time
  UNION ALL SELECT 'member6-community-demo-02', @seed_user, '能否加一份叶形记录表？', 'VISIBLE', '2026-01-12 10:00:00'
  UNION ALL SELECT 'member6-community-demo-03', @seed_admin, '请补充叶片背面特征。', 'VISIBLE', '2026-01-13 10:00:00'
  UNION ALL SELECT 'member6-community-demo-04', @seed_user, '课程演示用的隐藏评论。', 'HIDDEN', '2026-01-14 10:00:00'
  UNION ALL SELECT 'member6-community-demo-09', @seed_super, '课程演示：下架前已有的评论。', 'VISIBLE', '2026-01-15 10:00:00'
) AS seed
JOIN post AS p ON p.demo_key = seed.demo_key
LEFT JOIN post_comment AS existing ON existing.post_id = p.id AND existing.user_id = seed.user_id
    AND existing.create_time = CAST(seed.create_time AS DATETIME)

WHERE @seed_ready = 1 AND existing.id IS NULL;

INSERT INTO post_like (post_id, user_id, deleted, create_by, create_time)
SELECT p.id, seed.user_id, seed.deleted, seed.user_id, '2026-01-10 10:00:00'
FROM (
  SELECT 'member6-community-demo-01' AS demo_key, @seed_admin AS user_id, 0 AS deleted
  UNION ALL SELECT 'member6-community-demo-01', @seed_super, 0
  UNION ALL SELECT 'member6-community-demo-02', @seed_user, 0
  UNION ALL SELECT 'member6-community-demo-03', @seed_super, 1
  UNION ALL SELECT 'member6-community-demo-04', @seed_admin, 0
  UNION ALL SELECT 'member6-community-demo-05', @seed_user, 0
) AS seed
JOIN post AS p ON p.demo_key = seed.demo_key
LEFT JOIN post_like AS existing ON existing.post_id = p.id AND existing.user_id = seed.user_id

WHERE @seed_ready = 1 AND existing.id IS NULL;

INSERT INTO report_record (
  biz_type, biz_id, reporter_id, reason, status, handler_id, handle_opinion,
  handle_time, create_by, create_time
)
SELECT seed.biz_type, CASE WHEN seed.biz_type = 'POST' THEN p.id ELSE c.id END,
       seed.reporter_id, seed.reason, seed.status, seed.handler_id,
       seed.handle_opinion, seed.handle_time, seed.reporter_id, seed.create_time
FROM (
  SELECT 'POST' AS biz_type, 'member6-community-demo-03' AS demo_key, NULL AS comment_time, @seed_super AS reporter_id, '课程演示：请复核鉴定信息。' AS reason, 'PENDING' AS status, NULL AS handler_id, NULL AS handle_opinion, '2026-01-16 10:00:00' AS create_time, NULL AS handle_time
  UNION ALL SELECT 'COMMENT', 'member6-community-demo-04', '2026-01-14 10:00:00', @seed_admin, '课程演示：评论内容需要处理。', 'ACCEPTED', @seed_super, '已确认并隐藏评论', '2026-01-17 10:00:00', '2026-01-20 10:00:00'
  UNION ALL SELECT 'POST', 'member6-community-demo-02', NULL, @seed_user, '课程演示：反馈文字疑似有误。', 'REJECTED', @seed_admin, '核对后未发现该问题', '2026-01-18 10:00:00', '2026-01-21 10:00:00'
) AS seed
JOIN post AS p ON p.demo_key = seed.demo_key
LEFT JOIN post_comment AS c ON seed.biz_type = 'COMMENT'
  AND c.post_id = p.id AND c.create_time = CAST(seed.comment_time AS DATETIME)
  AND c.user_id = @seed_user
LEFT JOIN report_record AS existing ON existing.biz_type = seed.biz_type
    AND existing.biz_id = CASE WHEN seed.biz_type = 'POST' THEN p.id ELSE c.id END
    AND existing.reporter_id = seed.reporter_id AND existing.create_time = CAST(seed.create_time AS DATETIME)

WHERE @seed_ready = 1 AND (seed.biz_type = 'POST' OR c.id IS NOT NULL) AND existing.id IS NULL;

INSERT INTO content_review (
  biz_type, biz_id, operator_id, result, opinion, review_time, create_by, create_time
)
SELECT seed.biz_type, CASE WHEN seed.biz_type = 'POST' THEN p.id ELSE c.id END,
       seed.operator_id, seed.result, seed.opinion, seed.review_time, seed.operator_id, seed.review_time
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
) AS seed
JOIN post AS p ON p.demo_key = seed.demo_key
LEFT JOIN post_comment AS c ON seed.biz_type = 'COMMENT'
  AND c.post_id = p.id AND c.create_time = CAST(seed.comment_time AS DATETIME)
  AND c.user_id = @seed_user
LEFT JOIN content_review AS existing ON existing.biz_type = seed.biz_type
    AND existing.biz_id = CASE WHEN seed.biz_type = 'POST' THEN p.id ELSE c.id END
    AND existing.operator_id = seed.operator_id AND existing.review_time = CAST(seed.review_time AS DATETIME)

WHERE @seed_ready = 1 AND (seed.biz_type = 'POST' OR c.id IS NOT NULL) AND existing.id IS NULL;

COMMIT;
