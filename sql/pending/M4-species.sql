-- =====================================================================
-- 【成员4 物种知识模块】M4-species.sql（第二轮同步：maintainer_id）
-- 内容：分类树 taxon_node + 物种档案 species 两张表 DDL
-- 2026-12-02 变更：按组长裁定①在 species 中加回 maintainer_id，
--   与主干 01-schema.sql（b7213e7 合并版）保持一致，其余字段不变
-- 约定（遵循 sql/pending/README.md 与全组基线）：
--   1) 不改 ../01-schema.sql，由组长评审后统一合并
--   2) 不建库、不建物理外键；species_id / taxon_node_id 均为逻辑引用
--   3) 可重复执行：IF NOT EXISTS 只创建缺失表，不清空已有数据；
--      结构不符时须人工评审迁移，不做自动升级
--   4) 显式 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci
--      （避免与库默认 0900 规则混排，见 2026-12-01 组长合并说明）
-- 被引用方（本表是全组 species_id 真值来源）：
--   identify_result.species_id / observation.species_id /
--   field_task.species_id / verification.species_id -> species.id
-- 配套数据脚本：M4-species-data.sql（分类树 + 10 条物种：动物 5 + 植物 5）
-- 字段字典 / 约束 / 删除策略：成员4/2026-12-02/字段字典.md
-- =====================================================================
SET NAMES utf8mb4 COLLATE utf8mb4_general_ci;
USE senzhi;

-- 1. 生物分类树节点（界-门-纲-目-科-属-种 七级；"种"级叶节点挂 species.id）
--    防成环：不建物理外键，新增/移动节点时 Service 层向上遍历 parent_id，
--    命中自身则拒绝；删除时存在子节点或关联物种则拒绝（见字段字典删除策略）
CREATE TABLE IF NOT EXISTS taxon_node (
  id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  parent_id   BIGINT       NULL DEFAULT NULL COMMENT '父节点ID(taxon_node.id)；NULL=根节点(界)',
  name_cn     VARCHAR(100) NOT NULL COMMENT '中文分类名',
  name_latin  VARCHAR(150) NULL DEFAULT NULL COMMENT '拉丁名',
  rank_level  VARCHAR(20)  NOT NULL COMMENT '分类等级：KINGDOM/PHYLUM/CLASS/ORDER/FAMILY/GENUS/SPECIES',
  root_type   VARCHAR(10)  NOT NULL COMMENT '所属大树：ANIMAL/PLANT',
  source      VARCHAR(200) NULL DEFAULT NULL COMMENT '分类体系来源(如《中国植物志》)',
  sort_no     INT          NOT NULL DEFAULT 0 COMMENT '同级排序号，小在前',
  species_id  BIGINT       NULL DEFAULT NULL COMMENT '种级叶节点挂接的物种ID(species.id)；非叶节点为NULL',
  create_by   BIGINT       NULL DEFAULT NULL COMMENT '创建人(sys_user.id)',
  create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by   BIGINT       NULL DEFAULT NULL COMMENT '更新人(sys_user.id)',
  update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted     TINYINT      NOT NULL DEFAULT 0 COMMENT '0正常 1逻辑删除',
  PRIMARY KEY (id),
  KEY idx_m4_taxon_parent (parent_id, deleted),
  KEY idx_m4_taxon_name (name_cn),
  KEY idx_m4_taxon_root (root_type, rank_level),
  KEY idx_m4_taxon_species (species_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='生物分类树节点(界-门-纲-目-科-属-种)';

-- 2. 物种档案（13 个业务字段[组长裁定①加回 maintainer_id] + 5 个通用审计字段，审计字段为全组约定必带）
--    identify_result / observation / field_task / verification 的
--    species_id 逻辑引用本表 id；有历史关联的物种只允许逻辑删除或下架(OFFLINE)
CREATE TABLE IF NOT EXISTS species (
  id               BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键；识别结果/观察/任务/复核等 species_id 的引用目标',
  taxon_node_id    BIGINT       NULL DEFAULT NULL COMMENT '分类树种级叶节点ID(taxon_node.id)，逻辑引用',
  name_cn          VARCHAR(100) NOT NULL COMMENT '中文名',
  name_latin       VARCHAR(150) NULL DEFAULT NULL COMMENT '拉丁学名',
  category         VARCHAR(10)  NOT NULL COMMENT '物种类别：ANIMAL/PLANT/OTHER(状态字典§2)',
  class_path       VARCHAR(300) NULL DEFAULT NULL COMMENT '完整分类路径快照：界>门>纲>目>科>属>种，用>分隔',
  habitat          VARCHAR(500) NULL DEFAULT NULL COMMENT '生境',
  morphology       TEXT         NULL COMMENT '形态特征',
  intro            TEXT         NULL COMMENT '简介',
  protection_level VARCHAR(50)  NULL DEFAULT NULL COMMENT '保护等级(状态字典PROTECTION_LEVEL域)：NATIONAL_1国家一级/NATIONAL_2国家二级/THREE_BENEFICIAL三有名录；无来源不录入',
  source           VARCHAR(300) NULL DEFAULT NULL COMMENT '资料来源',
  maintainer_id    BIGINT       NULL DEFAULT NULL COMMENT '维护专家(sys_user.id，逻辑引用)；NULL 表示暂无指定维护人',
  audit_status     VARCHAR(20)  NOT NULL DEFAULT 'APPROVED' COMMENT '审核状态：PENDING/APPROVED/REJECTED/OFFLINE(状态字典§2)',
  create_by        BIGINT       NULL DEFAULT NULL COMMENT '创建人(sys_user.id)',
  create_time      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by        BIGINT       NULL DEFAULT NULL COMMENT '更新人(sys_user.id)',
  update_time      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted          TINYINT      NOT NULL DEFAULT 0 COMMENT '0正常 1逻辑删除',
  PRIMARY KEY (id),
  KEY idx_m4_species_taxon (taxon_node_id),
  KEY idx_m4_species_name (name_cn),
  KEY idx_m4_species_latin (name_latin),
  KEY idx_m4_species_cat (category, audit_status, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='物种档案';
