-- 只读查询，先选择实际验收库；按名称定位HTTP验收任务，不假定自增ID。
SELECT id,name,status,species_id,executor_id,work_area_id FROM field_task WHERE name='12月2日任务分派验收' AND deleted=0;
SELECT n.receiver_id,n.biz_type,n.biz_id,n.title,n.content FROM notification n JOIN field_task t ON t.id=n.biz_id WHERE n.biz_type='TASK_ASSIGN' AND t.name='12月2日任务分派验收';
SELECT o.id,o.task_id,o.species_id,s.name_cn,o.status FROM observation o JOIN species s ON s.id=o.species_id JOIN field_task t ON t.id=o.task_id WHERE t.name='12月2日任务分派验收';
SELECT h.obj_id,h.old_status,h.new_status,h.operator_id FROM biz_history h JOIN field_task t ON t.id=h.obj_id WHERE h.obj_type='FIELD_TASK' AND t.name='12月2日任务分派验收' ORDER BY h.id;
