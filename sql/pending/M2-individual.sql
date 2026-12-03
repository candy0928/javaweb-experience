-- 成员2 individual 个体库 DDL 审查草案，交付批次2026-12-03。
-- 本轮只生成文件，未执行DDL/DML。正式schema不改，由组长评审后安排迁移。
-- 基于origin/main ce3c4eb核对；无物理外键，不创建/修改observation。
-- 单位内管理：org_id NOT NULL，不接受NULL/0代替真实单位；个人无单位个体暂不支持。
-- UNIQUE(org_id,individual_code)不含deleted，逻辑删除后编号仍保留。
-- IF NOT EXISTS只防止重复建表，不自动升级或修复已存在表。
USE senzhi;

CREATE TABLE IF NOT EXISTS individual (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '个体主键',
  individual_code VARCHAR(50) NOT NULL COMMENT '单位内个体编号；与org_id组合唯一，逻辑删除后保留编号',
  individual_name VARCHAR(100) NULL DEFAULT NULL COMMENT '个体名称或展示别名，可空',
  species_id BIGINT NOT NULL COMMENT '物种逻辑引用species.id，由成员4维护真值',
  org_id BIGINT NOT NULL COMMENT '所属单位逻辑引用sys_org.id，不允许NULL或虚构单位',
  area_id BIGINT NULL DEFAULT NULL COMMENT '所在区域逻辑引用work_area.id；未知区域为空，同单位校验由Service执行',
  feature_description VARCHAR(1000) NULL DEFAULT NULL COMMENT '人工记录的个体辨识特征，不表示真实AI特征模型',
  remark VARCHAR(500) NULL DEFAULT NULL COMMENT '个体档案补充说明',
  create_by BIGINT NULL DEFAULT NULL COMMENT '创建人逻辑引用sys_user.id，由登录态取得',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '数据库生成创建时间',
  update_by BIGINT NULL DEFAULT NULL COMMENT '更新人逻辑引用sys_user.id，由登录态取得',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '数据库生成更新时间',
  deleted TINYINT NOT NULL DEFAULT 0 COMMENT '0正常1逻辑删除；不提供物理删除，保留历史编号',
  PRIMARY KEY (id),
  UNIQUE KEY uk_m2_individual_org_code (org_id, individual_code),
  KEY idx_m2_individual_species (species_id, deleted),
  KEY idx_m2_individual_area (area_id, deleted),
  KEY idx_m2_individual_org_list (org_id, deleted, create_time, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='成员2单位内动物个体库（设计草案）';
