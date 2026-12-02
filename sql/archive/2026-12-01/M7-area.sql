-- =====================================================================
-- M7-area.sql  成员7：调查项目 / 作业区 / 样点（第一轮竖切 DDL）
--
-- 表清单（5 张）：
--   survey_project      调查项目
--   work_area           作业区（区域 AREA / 分区 ZONE，parent_id 自关联）
--   work_area_version   作业区边界版本留痕
--   project_area        项目-区域 关联
--   survey_site         样点
--
-- 约定（全员统一口径）：
--   1. utf8mb4 / InnoDB
--   2. 主键 id BIGINT AUTO_INCREMENT
--   3. deleted TINYINT DEFAULT 0（逻辑删除）
--   4. 不建物理外键，xxx_id 为逻辑外键（见 字段字典.md 约束清单）
--   5. 状态一律字符串枚举，取值以 状态字典.md 为准
--   6. 本文件可重复执行：先 DROP 再 CREATE
--   7. **建表必须显式写 COLLATE=utf8mb4_general_ci**：
--      MySQL 8 的库默认值是 utf8mb4_0900_ai_ci，不写就跟随默认；
--      一旦和别的模块「写了 general_ci」的表做字段比较，
--      就会报 Illegal mix of collations (utf8mb4_general_ci) and (utf8mb4_0900_ai_ci)。
--      2026-12-01 合并时踩过这个坑（成员8 的种子脚本报错），全组统一显式指定。
--
-- 2026-12-01 组长裁定（已落实）：
--   a) survey_project.status = ACTIVE / INACTIVE，已登记进状态字典第 7 节
--   b) work_area.node_type = AREA / ZONE，已登记进 StatusDict（域 WORK_AREA_NODE）
--   c) project_area / work_area_version 属评审裁定的"新增 6 张"，由组长合并时统一创建；
--      本文件仍保留这两张的 CREATE，只为让单机环境能独立跑通，合并时以主干为准
--
-- 用法：
--   mysql -uroot -p123456 --default-character-set=utf8mb4 < sql/pending/M7-area.sql
--   注意：DROP 会清掉本模块已有数据，正式环境只跑一次
-- =====================================================================

SET NAMES utf8mb4;

DROP TABLE IF EXISTS work_area_version;
DROP TABLE IF EXISTS project_area;
DROP TABLE IF EXISTS survey_site;
DROP TABLE IF EXISTS work_area;
DROP TABLE IF EXISTS survey_project;

-- ---------------------------------------------------------------------
-- 1. 调查项目
-- ---------------------------------------------------------------------
CREATE TABLE survey_project (
  id            BIGINT       NOT NULL AUTO_INCREMENT              COMMENT '主键',
  project_code  VARCHAR(32)  NOT NULL                             COMMENT '项目编号，如 PRJ-2026-001',
  project_name  VARCHAR(100) NOT NULL                             COMMENT '项目名称',
  org_id        BIGINT       NOT NULL                             COMMENT '承担单位（逻辑外键 sys_org.id）',
  leader_id     BIGINT       NULL                                 COMMENT '项目负责人（逻辑外键 sys_user.id）',
  start_date    DATE         NULL                                 COMMENT '开始日期',
  end_date      DATE         NULL                                 COMMENT '结束日期',
  status        VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE'            COMMENT 'ACTIVE 启用 / INACTIVE 停用（状态字典第 7 节，2026-12-01 已裁定）',
  description   VARCHAR(500) NULL                                 COMMENT '项目简介',
  create_by     BIGINT       NULL                                 COMMENT '创建人（逻辑外键 sys_user.id）',
  create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP   COMMENT '创建时间',
  update_by     BIGINT       NULL                                 COMMENT '更新人',
  update_time   DATETIME     NULL DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted       TINYINT      NOT NULL DEFAULT 0                   COMMENT '0 正常 / 1 逻辑删除',
  PRIMARY KEY (id),
  UNIQUE KEY uk_project_code (project_code),
  KEY idx_project_org (org_id),
  KEY idx_project_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='调查项目';

-- ---------------------------------------------------------------------
-- 2. 作业区（区域 + 分区，自关联）
--    node_type = AREA 时 parent_id 为 NULL；ZONE 时 parent_id 指向父区域
--    boundary_type = CIRCLE 时用 center_lng/center_lat/radius_m 表达，
--                    boundary_geojson 可空；POLYGON/RECTANGLE 用 boundary_geojson
-- ---------------------------------------------------------------------
CREATE TABLE work_area (
  id                BIGINT        NOT NULL AUTO_INCREMENT            COMMENT '主键',
  area_code         VARCHAR(32)   NOT NULL                           COMMENT '区域/分区编码，如 WA-001、WA-001-Z1',
  area_name         VARCHAR(100)  NOT NULL                           COMMENT '区域/分区名称',
  org_id            BIGINT        NOT NULL                           COMMENT '所属单位（逻辑外键 sys_org.id）',
  project_id        BIGINT        NULL                               COMMENT '所属项目（逻辑外键 survey_project.id）',
  parent_id         BIGINT        NULL                               COMMENT '父区域（逻辑外键 work_area.id）；NULL=区域，非NULL=分区',
  node_type         VARCHAR(10)   NOT NULL DEFAULT 'AREA'            COMMENT 'AREA 区域 / ZONE 分区（状态字典域 WORK_AREA_NODE）',
  boundary_type     VARCHAR(10)   NOT NULL                           COMMENT 'POLYGON 多边形 / RECTANGLE 矩形 / CIRCLE 圆形',
  boundary_geojson  LONGTEXT      NULL                               COMMENT '边界 GeoJSON；坐标顺序 [经度,纬度]',
  center_lng        DECIMAL(10,6) NULL                               COMMENT '中心点经度（WGS84）',
  center_lat        DECIMAL(10,6) NULL                               COMMENT '中心点纬度（WGS84）',
  radius_m          DECIMAL(10,2) NULL                               COMMENT '半径（米）；boundary_type=CIRCLE 时必填',
  area_size         DECIMAL(14,2) NULL                               COMMENT '面积（平方米），服务端按坐标计算后回写',
  status            VARCHAR(20)   NOT NULL DEFAULT 'ACTIVE'          COMMENT 'ACTIVE 启用 / INACTIVE 停用',
  version_no        INT           NOT NULL DEFAULT 1                 COMMENT '当前边界版本号，每次改边界 +1',
  remark            VARCHAR(500)  NULL                               COMMENT '备注',
  create_by         BIGINT        NULL                               COMMENT '创建人（逻辑外键 sys_user.id）',
  create_time       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by         BIGINT        NULL                               COMMENT '更新人',
  update_time       DATETIME      NULL DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted           TINYINT       NOT NULL DEFAULT 0                 COMMENT '0 正常 / 1 逻辑删除',
  PRIMARY KEY (id),
  UNIQUE KEY uk_area_code (area_code),
  KEY idx_area_org (org_id),
  KEY idx_area_project (project_id),
  KEY idx_area_parent (parent_id),
  KEY idx_area_status (status),
  KEY idx_area_type (node_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='作业区（区域/分区）';

-- ---------------------------------------------------------------------
-- 3. 作业区边界版本（只增不改，用于留痕与回溯）
-- ---------------------------------------------------------------------
CREATE TABLE work_area_version (
  id                BIGINT        NOT NULL AUTO_INCREMENT            COMMENT '主键',
  area_id           BIGINT        NOT NULL                           COMMENT '所属作业区（逻辑外键 work_area.id）',
  version_no        INT           NOT NULL                           COMMENT '版本号，与 work_area.version_no 对应',
  boundary_type     VARCHAR(10)   NOT NULL                           COMMENT 'POLYGON / RECTANGLE / CIRCLE（同 work_area）',
  boundary_geojson  LONGTEXT      NULL                               COMMENT '该版本的边界 GeoJSON',
  center_lng        DECIMAL(10,6) NULL                               COMMENT '该版本中心点经度',
  center_lat        DECIMAL(10,6) NULL                               COMMENT '该版本中心点纬度',
  radius_m          DECIMAL(10,2) NULL                               COMMENT '该版本半径（米）',
  area_size         DECIMAL(14,2) NULL                               COMMENT '该版本面积（平方米）',
  change_reason     VARCHAR(200)  NULL                               COMMENT '变更原因（如：现场复核后修正边界）',
  create_by         BIGINT        NULL                               COMMENT '操作人（逻辑外键 sys_user.id）',
  create_time       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '记录时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_area_version (area_id, version_no),
  KEY idx_ver_area (area_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='作业区边界版本';

-- ---------------------------------------------------------------------
-- 4. 项目-区域 关联（一个项目覆盖多个区域，一个区域可被多个项目复用）
-- ---------------------------------------------------------------------
CREATE TABLE project_area (
  id            BIGINT   NOT NULL AUTO_INCREMENT              COMMENT '主键',
  project_id    BIGINT   NOT NULL                             COMMENT '项目（逻辑外键 survey_project.id）',
  area_id       BIGINT   NOT NULL                             COMMENT '作业区（逻辑外键 work_area.id）',
  create_by     BIGINT   NULL                                 COMMENT '创建人',
  create_time   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP   COMMENT '创建时间',
  deleted       TINYINT  NOT NULL DEFAULT 0                   COMMENT '0 正常 / 1 逻辑删除',
  PRIMARY KEY (id),
  UNIQUE KEY uk_project_area (project_id, area_id),
  KEY idx_pa_project (project_id),
  KEY idx_pa_area (area_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='项目-作业区关联';

-- ---------------------------------------------------------------------
-- 5. 样点（区域内的具体采样/观察位置）
-- ---------------------------------------------------------------------
CREATE TABLE survey_site (
  id               BIGINT        NOT NULL AUTO_INCREMENT            COMMENT '主键',
  site_code        VARCHAR(32)   NOT NULL                           COMMENT '样点编号，如 SS-001',
  site_name        VARCHAR(100)  NOT NULL                           COMMENT '样点名称',
  area_id          BIGINT        NOT NULL                           COMMENT '所属作业区（逻辑外键 work_area.id）',
  org_id           BIGINT        NOT NULL                           COMMENT '所属单位（逻辑外键 sys_org.id）',
  lng              DECIMAL(10,6) NOT NULL                           COMMENT '经度（WGS84，6 位小数）',
  lat              DECIMAL(10,6) NOT NULL                           COMMENT '纬度（WGS84，6 位小数）',
  location_source  VARCHAR(20)   NOT NULL DEFAULT 'MANUAL'          COMMENT 'GPS / MAP_PICK / MANUAL / SIMULATED',
  elevation        DECIMAL(8,2)  NULL                               COMMENT '海拔（米）',
  habitat          VARCHAR(100)  NULL                               COMMENT '生境描述',
  remark           VARCHAR(500)  NULL                               COMMENT '备注',
  create_by        BIGINT        NULL                               COMMENT '创建人',
  create_time      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by        BIGINT        NULL                               COMMENT '更新人',
  update_time      DATETIME      NULL DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted          TINYINT       NOT NULL DEFAULT 0                 COMMENT '0 正常 / 1 逻辑删除',
  PRIMARY KEY (id),
  UNIQUE KEY uk_site_code (site_code),
  KEY idx_site_area (area_id),
  KEY idx_site_org (org_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='样点';

-- =====================================================================
-- 自检：建完后应看到 5 张表
--   SHOW TABLES LIKE '%area%';
--   SHOW TABLES LIKE 'survey%';
-- =====================================================================
