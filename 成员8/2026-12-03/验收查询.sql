-- 仅隔离库 m8_1203_delivery；编号来自同目录HTTP验收结果.json。
SELECT 'individual_association' AS item, COUNT(*) AS actual, 1 AS expected FROM observation WHERE id=57 AND individual_id=8 AND org_id=1;
SELECT 'failed_individual_rolled_back' AS item, COUNT(*) AS actual, 0 AS expected FROM individual WHERE individual_name='M8_ROLLBACK_SENTINEL';
SELECT 'failed_observation_rolled_back' AS item, COUNT(*) AS actual, 1 AS expected FROM observation WHERE task_id=65;
SELECT 'personal_org_remains_null' AS item, COUNT(*) AS actual, 1 AS expected FROM observation WHERE id=60 AND org_id IS NULL AND individual_id=8;
SELECT 'audio_relation_soft_deleted' AS item, COUNT(*) AS actual, 1 AS expected FROM file_relation WHERE biz_type='OBSERVATION' AND biz_id=57 AND file_id=5 AND deleted=1;
SELECT 'audio_original_retained' AS item, COUNT(*) AS actual, 1 AS expected FROM file_info WHERE id=5 AND deleted=0;
SELECT 'successful_reads_audited' AS item, COUNT(DISTINCT operator_id) AS actual, 4 AS expected FROM operation_log WHERE biz_type='FILE' AND action='READ' AND target_desc='4' AND result='SUCCESS';
