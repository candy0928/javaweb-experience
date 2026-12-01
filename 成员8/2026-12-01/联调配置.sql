-- 在目标数据库连接中执行；仅查询外部表和设置当前连接变量，不修改任何表。
-- 紧接着在同一连接执行 sql/pending/M8-field-data.sql。
-- 数据脚本 USE senzhi；独立数据库复测需统一替换该数据库名。
SET NAMES utf8mb4;
SET @m8_area_id=(SELECT id FROM work_area WHERE area_code='WA-001' AND node_type='AREA' AND deleted=0 AND status='ACTIVE');
SET @m8_project_id=(SELECT id FROM survey_project WHERE project_code='PRJ-2026-001' AND deleted=0 AND status='ACTIVE');
SET @m8_org_id=(SELECT org_id FROM work_area WHERE id=@m8_area_id);
-- 以下账号只用于首轮演示数据。user01 是基线注册用户，不是已授权作业人员。
-- 完整流程联调时改为成员1实际授予角色及单位关系的账号；不得据此绕过发布权限。
SET @m8_manager_id=(SELECT id FROM sys_user WHERE account='superadmin' AND deleted=0 AND status='ENABLED');
SET @m8_worker_id=(SELECT id FROM sys_user WHERE account='user01' AND deleted=0 AND status='ENABLED');
SELECT @m8_area_id AS work_area_id,@m8_project_id AS project_id,@m8_org_id AS org_id,
       @m8_manager_id AS manager_id,@m8_worker_id AS demo_worker_id;
SELECT id,area_code,area_name,org_id,project_id,boundary_geojson,version_no
FROM work_area WHERE id=@m8_area_id;
