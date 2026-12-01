-- 成员2第一轮供数与校验脚本（不执行DDL、不清空数据，可重复运行）。
-- 本轮初始文件/任务/结果/复核数据集为空：真实上传才生成file_info，不能伪造磁盘文件、用户或物种ID。
-- 因此不INSERT假文件记录，不DELETE任何业务数据；这是对pending README先DELETE后INSERT范例的有意例外，待组长确认。
-- 正式样例数据由组长在有真实素材与真实引用ID后汇总，本脚本只提供五表记录数核对。
-- 必须先由有权限的负责人单独应用已评审DDL；本轮未运行本脚本。
SET NAMES utf8mb4;
USE senzhi;
SELECT 'file_info' AS table_name, COUNT(*) AS total, COALESCE(SUM(deleted=0),0) AS active FROM file_info
UNION ALL SELECT 'file_relation',COUNT(*),COALESCE(SUM(deleted=0),0) FROM file_relation
UNION ALL SELECT 'identify_task',COUNT(*),COALESCE(SUM(deleted=0),0) FROM identify_task
UNION ALL SELECT 'identify_result',COUNT(*),COALESCE(SUM(deleted=0),0) FROM identify_result
UNION ALL SELECT 'verification',COUNT(*),COALESCE(SUM(deleted=0),0) FROM verification;
