-- 成员8 2026-12-05：旧草稿org_id修复。先显式选择目标库；不含USE/DROP。
-- 可重复执行；只改org_id IS NULL且DRAFT的有效任务。其他状态交人工核查。
START TRANSACTION;
UPDATE field_task t
JOIN work_area a ON a.id=t.work_area_id AND a.deleted=0 AND a.node_type IN ('AREA','ZONE')
JOIN work_area root ON root.id=CASE WHEN a.node_type='ZONE' THEN a.parent_id ELSE a.id END
 AND root.node_type='AREA' AND root.deleted=0 AND root.org_id=a.org_id
JOIN sys_org o ON o.id=a.org_id AND o.deleted=0
JOIN survey_project p ON p.id=t.project_id AND p.org_id=a.org_id AND p.deleted=0
SET t.org_id=a.org_id,t.version=t.version+1
WHERE t.deleted=0 AND t.status='DRAFT' AND t.org_id IS NULL
 AND EXISTS(SELECT 1 FROM project_area pa WHERE pa.project_id=t.project_id AND pa.area_id=root.id AND pa.deleted=0);
SELECT ROW_COUNT() AS repaired_drafts;
COMMIT;
SELECT id,task_no,status,work_area_id,project_id FROM field_task WHERE deleted=0 AND org_id IS NULL;
