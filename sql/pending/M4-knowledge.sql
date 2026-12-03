-- =====================================================================
-- 【成员4 物种知识模块】M4-knowledge.sql（第二批：知识实体/关系/收藏/样本/样本观察）
-- 内容：knowledge_entity、knowledge_relation、species_favorite、
--       species_sample、sample_observation 五张表 DDL
-- 约定（遵循 sql/pending/README.md 与全组基线）：
--   1) 不改 ../01-schema.sql，由组长评审后统一合并
--   2) 不建库、不建物理外键；所有 *_id 均为逻辑引用（见各列注释）
--   3) 可重复执行：IF NOT EXISTS 只创建缺失表，不清空已有数据
--   4) 显式 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci
-- 组长裁定②两点落实：
--   a) knowledge_entity 同时提供 species_id / taxon_node_id 两个挂接列，
--      "都允许"，业务规则为至多填一项（见字段字典约束清单）
--   b) species_sample.species_id 逻辑引用 species.id（真值 1-30），
--      样本文件走 file_info（成员2 表，逻辑引用），file_id 唯一防重复计数
-- 配套数据脚本：M4-knowledge-data.sql（15 实体 + 20 三元组 + 收藏种子）
-- 字段字典 / 约束 / 删除策略：成员4/2026-12-02/字段字典.md
-- =====================================================================
SET NAMES utf8mb4 COLLATE utf8mb4_general_ci;
USE senzhi;

-- 1. 知识实体（生境/食物/行为/地区等非分类实体；可挂接物种或分类节点）
CREATE TABLE IF NOT EXISTS knowledge_entity (
  id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  entity_type   VARCHAR(30)  NOT NULL COMMENT '实体类型：HABITAT/FOOD/BEHAVIOR/REGION/OTHER',
  name          VARCHAR(100) NOT NULL COMMENT '实体名称',
  intro         TEXT         NULL COMMENT '实体简介',
  species_id    BIGINT       NULL DEFAULT NULL COMMENT '挂接物种(species.id逻辑引用)；与taxon_node_id至多填一项',
  taxon_node_id BIGINT       NULL DEFAULT NULL COMMENT '挂接分类节点(taxon_node.id逻辑引用)；与species_id至多填一项',
  source        VARCHAR(200)  NULL DEFAULT NULL COMMENT '资料来源',
  create_by     BIGINT       NULL DEFAULT NULL COMMENT '创建人(sys_user.id)',
  create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by     BIGINT       NULL DEFAULT NULL COMMENT '更新人(sys_user.id)',
  update_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted       TINYINT      NOT NULL DEFAULT 0 COMMENT '0正常 1逻辑删除',
  PRIMARY KEY (id),
  KEY idx_m4_ke_type (entity_type, deleted),
  KEY idx_m4_ke_name (name),
  KEY idx_m4_ke_species (species_id),
  KEY idx_m4_ke_taxon (taxon_node_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='知识实体(生境/食物/行为/地区等)';

-- 2. 知识关系三元组（主体-关系-客体，两侧均可回溯到真实 ID）
--    主体/客体类型三选一：SPECIES(species.id) / ENTITY(knowledge_entity.id) / OBSERVATION(observation.id,成员8)
CREATE TABLE IF NOT EXISTS knowledge_relation (
  id             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  subject_type   VARCHAR(20)  NOT NULL COMMENT '主体类型：SPECIES/ENTITY/OBSERVATION',
  subject_ref_id BIGINT       NOT NULL COMMENT '主体对象真实ID(按subject_type解释)',
  relation_type  VARCHAR(30)  NOT NULL COMMENT '关系类型(状态字典KNOWLEDGE_RELATION域)：HABITAT栖息于/FOOD取食/DISTRIBUTION分布于/BEHAVIOR行为/OBSERVATION关联观察',
  object_type    VARCHAR(20)  NOT NULL COMMENT '客体类型：SPECIES/ENTITY/OBSERVATION',
  object_ref_id  BIGINT       NOT NULL COMMENT '客体对象真实ID(按object_type解释)',
  relation_desc  VARCHAR(300) NULL DEFAULT NULL COMMENT '关系补充说明',
  source         VARCHAR(200) NULL DEFAULT NULL COMMENT '资料来源',
  audit_status   VARCHAR(20)  NOT NULL DEFAULT 'APPROVED' COMMENT 'PENDING/APPROVED/REJECTED',
  create_by      BIGINT       NULL DEFAULT NULL COMMENT '创建人(sys_user.id)',
  create_time    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by      BIGINT       NULL DEFAULT NULL COMMENT '更新人(sys_user.id)',
  update_time    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted        TINYINT      NOT NULL DEFAULT 0 COMMENT '0正常 1逻辑删除',
  PRIMARY KEY (id),
  KEY idx_m4_kr_subject (subject_type, subject_ref_id, deleted),
  KEY idx_m4_kr_object (object_type, object_ref_id, deleted),
  KEY idx_m4_kr_type (relation_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='知识关系三元组(主体-关系-客体)';

-- 3. 物种收藏（重复收藏返回已收藏；取消收藏置 deleted=1，重新收藏时恢复 deleted=0）
CREATE TABLE IF NOT EXISTS species_favorite (
  id          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
  user_id     BIGINT   NOT NULL COMMENT '收藏人(sys_user.id逻辑引用)',
  species_id  BIGINT   NOT NULL COMMENT '物种(species.id逻辑引用，真值1-30)',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '收藏时间',
  deleted     TINYINT  NOT NULL DEFAULT 0 COMMENT '0有效 1已取消；重新收藏走恢复而非新插',
  PRIMARY KEY (id),
  UNIQUE KEY uk_m4_fav_user_species (user_id, species_id),
  KEY idx_m4_fav_species (species_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='物种收藏';

-- 4. 物种样本（一份媒体一条样本，file_id 唯一，防止重复计数）
--    删除策略：有鉴定/观察/任务关联的样本禁止物理删除，只允许逻辑删除
CREATE TABLE IF NOT EXISTS species_sample (
  id             BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  file_id        BIGINT      NOT NULL COMMENT '媒体文件(file_info.id逻辑引用，成员2)；一份媒体仅一条样本',
  species_id     BIGINT      NULL DEFAULT NULL COMMENT '关联物种(species.id逻辑引用，真值1-30)；NULL=待鉴定',
  media_type     VARCHAR(10) NOT NULL COMMENT '样本介质：IMAGE/AUDIO/VIDEO(状态字典§2)',
  sample_status  VARCHAR(20) NOT NULL DEFAULT 'UNIDENTIFIED' COMMENT 'UNIDENTIFIED/IDENTIFIED(状态字典§2)',
  source_type    VARCHAR(20) NOT NULL DEFAULT 'MANUAL' COMMENT '样本来源：IDENTIFY/OBSERVATION/MANUAL/UAV',
  observation_id BIGINT      NULL DEFAULT NULL COMMENT '来源观察记录(observation.id逻辑引用，成员8)',
  task_id        BIGINT      NULL DEFAULT NULL COMMENT '来源野外任务(field_task.id逻辑引用，成员8)',
  work_area_id   BIGINT      NULL DEFAULT NULL COMMENT '采集作业区(work_area.id逻辑引用，成员7)',
  org_id         BIGINT      NULL DEFAULT NULL COMMENT '所属单位(sys_org.id逻辑引用)',
  collect_time   DATETIME    NULL DEFAULT NULL COMMENT '采集时间',
  audit_status   VARCHAR(20) NOT NULL DEFAULT 'APPROVED' COMMENT 'PENDING/APPROVED/REJECTED(状态字典§2)',
  creator_id     BIGINT      NOT NULL COMMENT '创建人(sys_user.id)',
  create_by      BIGINT      NULL DEFAULT NULL COMMENT '创建人(sys_user.id)',
  create_time    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by      BIGINT      NULL DEFAULT NULL COMMENT '更新人(sys_user.id)',
  update_time    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted        TINYINT     NOT NULL DEFAULT 0 COMMENT '0正常 1逻辑删除；有历史关联禁止物理删除',
  PRIMARY KEY (id),
  UNIQUE KEY uk_m4_sample_file (file_id),
  KEY idx_m4_ss_species (species_id, media_type, deleted),
  KEY idx_m4_ss_obs (observation_id),
  KEY idx_m4_ss_task (task_id),
  KEY idx_m4_ss_area (work_area_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='物种样本(一份媒体一条样本)';

-- 5. 样本观察（对同一样本的多次观察/复听标注留痕）
--    语义：一条 sample_observation = 某人某时刻对某样本的一次观察记录；
--    可选关联 observation(成员8) 表示该标注来自哪条观察记录，独立复听标注可为 NULL。
--    用途：音频样本多次复听标注、图像样本多次复核意见留痕（与 verification 分开：
--    verification 是专家对观察/识别任务的正式复核，本表是样本维度的过程记录）
CREATE TABLE IF NOT EXISTS sample_observation (
  id             BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
  sample_id      BIGINT        NOT NULL COMMENT '样本(species_sample.id逻辑引用)',
  observation_id BIGINT        NULL DEFAULT NULL COMMENT '关联观察记录(observation.id逻辑引用，成员8)；独立标注可为NULL',
  user_id        BIGINT        NOT NULL COMMENT '观察人(sys_user.id)',
  observed_at    DATETIME      NOT NULL COMMENT '观察时间',
  content        VARCHAR(1000) NOT NULL COMMENT '观察内容/标注说明',
  create_by      BIGINT        NULL DEFAULT NULL COMMENT '创建人(sys_user.id)',
  create_time    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by      BIGINT        NULL DEFAULT NULL COMMENT '更新人(sys_user.id)',
  update_time    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted        TINYINT       NOT NULL DEFAULT 0 COMMENT '0正常 1逻辑删除',
  PRIMARY KEY (id),
  KEY idx_m4_so_sample (sample_id, observed_at),
  KEY idx_m4_so_user (user_id),
  KEY idx_m4_so_obs (observation_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='样本观察记录(同一样本多次观察留痕)';
