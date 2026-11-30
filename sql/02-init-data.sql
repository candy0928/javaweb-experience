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
(5, 'ADMIN',        '系统管理员', 0, 'USER_ADMIN,ROLE_GRANT,CONTENT_AUDIT,LOG,CONFIG',    '初始化脚本创建'),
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
