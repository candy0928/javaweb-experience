-- 修正 M8 种子示例把 @m8_worker_id 填成 user01 造成的数据污染
-- 背景：sql/archive/2026-12-01/M8-field-data.sql 第 4 行示例 worker=3（user01），
--       但 user01 没有单位，导致「我的观察」出现 22 条带单位/已通过的野外记录。
-- 处理：把 FIELD/MANUAL 来源的种子记录改挂到 worker01（王林，单位1 作业人员），
--       保留 user01 自己产生的 IDENTIFY 记录。
-- 备份：sql/backup/2026-12-10-user01-seed-observations.sql
START TRANSACTION;
UPDATE observation
   SET user_id = (SELECT id FROM sys_user WHERE account='worker01' AND deleted=0 LIMIT 1)
 WHERE user_id = (SELECT id FROM sys_user WHERE account='user01' AND deleted=0 LIMIT 1)
   AND source_type IN ('FIELD','MANUAL')
   AND deleted = 0;
COMMIT;
