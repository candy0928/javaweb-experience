-- 2026-12-06：专家问题区分「鉴定/问答」+ 动物方向专家账号
-- 在 MySQL 8.4 / senzhi 库执行；脚本可重复执行。

-- 1. 专家问题来源类型（IDENTIFY=鉴定 / CHAT_MESSAGE=问答-BOT 转专家 / MANUAL=问答-直接提问）
ALTER TABLE expert_question
    ADD COLUMN IF NOT EXISTS source_type VARCHAR(20) NOT NULL DEFAULT 'MANUAL' AFTER from_chat_msg_id;

UPDATE expert_question SET source_type = 'CHAT_MESSAGE' WHERE from_chat_msg_id IS NOT NULL AND source_type = 'MANUAL';
UPDATE expert_question SET source_type = 'IDENTIFY'
 WHERE source_type = 'MANUAL' AND (background LIKE '%识别结果%' OR title LIKE '%识别结果%');

-- 2. 动物方向专家 expert02（口令 123456，SHA-256 + 固定盐 senzhi2026）
INSERT INTO sys_user(account, password_hash, real_name, email, phone, status, create_time)
SELECT 'expert02', '68a654c030a48120c6065dce9d9a3ed207a397edc42bda775a5ca336ae1e2b2d',
       '李婷', 'expert02@senzhi.local', '13800000002', 'ENABLED', NOW()
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_user WHERE account = 'expert02');

INSERT INTO sys_user_role(user_id, role_id, status, grant_time)
SELECT u.id, r.id, 'ACTIVE', NOW() FROM sys_user u JOIN sys_role r ON r.role_code = 'EXPERT'
WHERE u.account = 'expert02'
  AND NOT EXISTS (SELECT 1 FROM sys_user_role ur WHERE ur.user_id = u.id AND ur.role_id = r.id);

INSERT INTO sys_user_role(user_id, role_id, status, grant_time)
SELECT u.id, r.id, 'ACTIVE', NOW() FROM sys_user u JOIN sys_role r ON r.role_code = 'USER'
WHERE u.account = 'expert02'
  AND NOT EXISTS (SELECT 1 FROM sys_user_role ur WHERE ur.user_id = u.id AND ur.role_id = r.id);

INSERT INTO expert_profile(user_id, direction, intro, cert_status, audit_by, audit_time, create_time)
SELECT u.id, '动物分类', '动物方向专家：鸟类与兽类识别、野外痕迹判断。', 'APPROVED', 2, NOW(), NOW()
FROM sys_user u
WHERE u.account = 'expert02'
  AND NOT EXISTS (SELECT 1 FROM expert_profile p WHERE p.user_id = u.id);
