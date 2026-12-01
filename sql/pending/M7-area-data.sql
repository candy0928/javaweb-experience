-- =====================================================================
-- M7-area-data.sql  成员7：初始化数据（可重复执行）
--
-- 内容：
--   2 个项目、3 个有边界的作业区（多边形/矩形/圆各 1）
--   其中 1 个区域含 2 个分区
--   4 条区域版本记录、3 条项目-区域关联、2 个样点
--
-- 坐标：WGS84 十进制度、6 位小数、北京周边构造坐标（非真实保护区边界）
-- 单位：org_id = 1 / 2 为逻辑外键，指向 sys_org.id（表属成员1）
--
-- 用法：
--   mysql -uroot -p123456 --default-character-set=utf8mb4 < sql/pending/M7-area-data.sql
--   要求：先执行 M7-area.sql 建表；本脚本先 DELETE 再 INSERT，可反复跑
-- =====================================================================

SET NAMES utf8mb4 COLLATE utf8mb4_general_ci;

-- 依赖说明：sys_org 是成员1 的表，本脚本不建、也不插。
-- 约定 org_id=1 为「甲单位」、org_id=2 为「乙单位」。
-- 若你的库里 sys_org 还没有这两行，区域列表里"单位名称"一列会显示为空，
-- 但本模块的列表、地图、保存全部可以正常工作（不建物理外键，不阻塞）。
-- 等成员1 的 DDL 与单位数据合并后，这里不用改。

-- ---------------------------------------------------------------------
-- 清空（按外键顺序：子表先删）
-- ---------------------------------------------------------------------
DELETE FROM work_area_version;
DELETE FROM project_area;
DELETE FROM survey_site;
DELETE FROM work_area;
DELETE FROM survey_project;

-- ---------------------------------------------------------------------
-- 1. 调查项目（2 个，分属两个单位）
-- ---------------------------------------------------------------------
INSERT INTO survey_project
  (id, project_code, project_name, org_id, leader_id, start_date, end_date, status, description, create_by)
VALUES
  (1, 'PRJ-2026-001', '松山针叶林植物多样性调查', 1, 1, '2026-03-01', '2026-11-30', 'ACTIVE',
   '针对松山区域针叶林群落的样方调查与物种编目，含 3 个作业区。', 1),
  (2, 'PRJ-2026-002', '京西山地鸟类同步监测', 2, 2, '2026-04-01', '2026-12-15', 'ACTIVE',
   '沿固定样线开展鸟类同步监测，记录种类、数量与生境。', 2);

-- ---------------------------------------------------------------------
-- 2. 作业区：3 个区域（多边形 / 矩形 / 圆各 1）
--    id=1 的区域内再划 2 个分区（id=2、id=3）
-- ---------------------------------------------------------------------
INSERT INTO work_area
  (id, area_code, area_name, org_id, project_id, parent_id, node_type, boundary_type,
   boundary_geojson, center_lng, center_lat, radius_m, area_size, status, version_no, remark, create_by)
VALUES
  -- 区域 1：多边形（松山核心调查区）
  (1, 'WA-001', '松山核心调查区', 1, 1, NULL, 'AREA', 'POLYGON',
   '{"type":"Polygon","coordinates":[[[115.490100,40.510200],[115.512300,40.510200],[115.512300,40.527800],[115.490100,40.527800],[115.490100,40.510200]]]}',
   115.501200, 40.519000, NULL, 3679000.00, 'ACTIVE', 1, '构造坐标，用于演示多边形边界', 1),

  -- 分区 1-1：矩形（区域 1 内的东半部）
  (2, 'WA-001-Z1', '东侧针叶林分区', 1, 1, 1, 'ZONE', 'RECTANGLE',
   '{"type":"Polygon","coordinates":[[[115.503000,40.518000],[115.510500,40.518000],[115.510500,40.526000],[115.503000,40.526000],[115.503000,40.518000]]]}',
   115.506750, 40.522000, NULL, 565000.00, 'ACTIVE', 1, '分区必须落在父区域内', 1),

  -- 分区 1-2：矩形（区域 1 内的西南部）
  (3, 'WA-001-Z2', '西南灌丛分区', 1, 1, 1, 'ZONE', 'RECTANGLE',
   '{"type":"Polygon","coordinates":[[[115.492000,40.512000],[115.500000,40.512000],[115.500000,40.520000],[115.492000,40.520000],[115.492000,40.512000]]]}',
   115.496000, 40.516000, NULL, 603000.00, 'ACTIVE', 1, '分区必须落在父区域内', 1),

  -- 区域 2：矩形（百花山样带）
  (4, 'WA-002', '百花山固定样带', 2, 1, NULL, 'AREA', 'RECTANGLE',
   '{"type":"Polygon","coordinates":[[[115.560000,39.840000],[115.580000,39.840000],[115.580000,39.855000],[115.560000,39.855000],[115.560000,39.840000]]]}',
   115.570000, 39.847500, NULL, 2869000.00, 'ACTIVE', 1, '构造坐标，用于演示矩形边界', 2),

  -- 区域 3：圆（昌平试验林场，用中心点 + 半径表达）
  (5, 'WA-003', '昌平试验林场监测圈', 2, 2, NULL, 'AREA', 'CIRCLE',
   NULL, 116.350000, 40.420000, 800.00, 2010619.00, 'ACTIVE', 1,
   '构造坐标；圆形区域用 center_lng/center_lat/radius_m 渲染', 2);

-- ---------------------------------------------------------------------
-- 3. 边界版本（每个作业区/分区各一条 v1，作为初始留痕）
-- ---------------------------------------------------------------------
INSERT INTO work_area_version
  (area_id, version_no, boundary_type, boundary_geojson, center_lng, center_lat, radius_m, area_size, change_reason, create_by)
SELECT id, version_no, boundary_type, boundary_geojson, center_lng, center_lat, radius_m, area_size,
       '初始化版本', create_by
FROM work_area
WHERE deleted = 0;

-- ---------------------------------------------------------------------
-- 4. 项目-区域 关联
--    项目1（松山）覆盖区域1、区域2；项目2（鸟类监测）覆盖区域3
-- ---------------------------------------------------------------------
INSERT INTO project_area (project_id, area_id, create_by) VALUES
  (1, 1, 1),
  (1, 4, 1),
  (2, 5, 2);

-- ---------------------------------------------------------------------
-- 5. 样点（2 个）
-- ---------------------------------------------------------------------
INSERT INTO survey_site
  (id, site_code, site_name, area_id, org_id, lng, lat, location_source, elevation, habitat, remark, create_by)
VALUES
  (1, 'SS-001', '松山主峰样点', 1, 1, 115.501200, 40.519000, 'MAP_PICK', 1180.00,
   '针阔混交林，郁闭度 0.7', '地图选点；成员8 的任务可引用该样点', 1),
  (2, 'SS-002', '百花山样带起点', 4, 2, 115.562300, 39.842100, 'GPS', 1420.00,
   '山地草甸与灌丛交错带', 'GPS 实地采集（构造值）', 2);

-- =====================================================================
-- 自检：应看到 2 项目 / 5 作业区（含 2 分区）/ 3 关联 / 5 版本 / 2 样点
-- =====================================================================
SELECT '项目' AS 对象, COUNT(*) AS 条数 FROM survey_project WHERE deleted = 0
UNION ALL SELECT '作业区-区域', COUNT(*) FROM work_area WHERE node_type = 'AREA' AND deleted = 0
UNION ALL SELECT '作业区-分区', COUNT(*) FROM work_area WHERE node_type = 'ZONE' AND deleted = 0
UNION ALL SELECT '项目区域关联', COUNT(*) FROM project_area WHERE deleted = 0
UNION ALL SELECT '边界版本', COUNT(*) FROM work_area_version
UNION ALL SELECT '样点', COUNT(*) FROM survey_site WHERE deleted = 0;
