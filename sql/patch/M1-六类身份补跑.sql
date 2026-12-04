-- =====================================================================
-- 补跑片段：六类身份账号 + 专家档案 + 单位成员关系
-- 用途：本地库只跑过 02-init-data.sql 前半段、缺少 expert01/worker01/orgmgrA/orgmgrB/user02
--       时，单独执行本文件即可；**不要重跑整个 02**（会清掉已有测试数据）。
-- 幂等：本文件可重复执行（先删本段涉及的两张表再插）。
-- 依赖：sys_user / sys_role / sys_org 中的 6 个角色与 2 个单位已存在（01+02 前段已建）。
-- =====================================================================
SET NAMES utf8mb4 COLLATE utf8mb4_general_ci;
USE senzhi;

-- =====================================================================
-- 六类身份账号补全（任务书 11：配置管理者、作业人员、专家、普通用户及两类管理员）
-- 追加到 sql/02-init-data.sql 末尾（在现有的 3 个账号之后）
-- 口令统一 123456，摘要同现有账号
-- =====================================================================

-- 先清（按账号名，可重复执行；不会误删其他账号）
DELETE FROM sys_user_role
 WHERE user_id IN (SELECT id FROM sys_user
                    WHERE account IN ('expert01','worker01','orgmgrA','orgmgrB','user02'));
DELETE FROM sys_user
 WHERE account IN ('expert01','worker01','orgmgrA','orgmgrB','user02');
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
