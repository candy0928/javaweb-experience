-- 成员5最小竖切初始化数据；调用方显式选择独立测试库，无USE/建库/清空。
-- 前置：组长公共初始化已在该测试库完成，存在有效user01/admin01账号。
-- 只写成员5表，不读写sys_user_role/notification/biz_history，不创建公共表。
-- 本轮种子为最小会话验收；不伪造专家资格、知识引用或专家答复。
-- 950500001/950500002为本脚本保留演示ID；重复执行不覆盖既有行。
SET NAMES utf8mb4;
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
