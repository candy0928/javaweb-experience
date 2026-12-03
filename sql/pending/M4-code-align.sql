-- =====================================================================
-- 【成员4 物种知识模块】M4-code-align.sql（2026-12-03 状态码对齐迁移）
-- 背景：组长裁定 knowledge_relation.relation_type / species.protection_level
--       与状态字典对齐改存英文码（StatusDict 已加 KNOWLEDGE_RELATION /
--       PROTECTION_LEVEL / KNOWLEDGE_ENTITY_TYPE 三域）。
-- 用途：只针对"已按旧版中文值灌过数据"的库做一次性迁移；
--       新库直接跑更新后的 M4-species-data.sql / M4-knowledge-data.sql 即可，
--       本脚本可重复执行（已经是英文码的行不会被改动）。
-- 约定：不改 01-schema.sql / 02-init-data.sql，由组长评审后统一合并。
-- =====================================================================
SET NAMES utf8mb4 COLLATE utf8mb4_general_ci;
USE senzhi;

-- 1) species.protection_level 中文 → 英文码（PROTECTION_LEVEL 域）
UPDATE species
SET protection_level = CASE protection_level
    WHEN '国家一级'   THEN 'NATIONAL_1'
    WHEN '国家二级'   THEN 'NATIONAL_2'
    WHEN '三有名录'   THEN 'THREE_BENEFICIAL'
    ELSE protection_level
  END
WHERE deleted = 0
  AND protection_level IN ('国家一级', '国家二级', '三有名录');

-- 2) knowledge_relation.relation_type 中文 → 英文码（KNOWLEDGE_RELATION 域）
UPDATE knowledge_relation
SET relation_type = CASE relation_type
    WHEN '栖息于' THEN 'HABITAT'
    WHEN '取食'   THEN 'FOOD'
    WHEN '分布于' THEN 'DISTRIBUTION'
    WHEN '行为'   THEN 'BEHAVIOR'
    WHEN '关联观察' THEN 'OBSERVATION'
    ELSE relation_type
  END
WHERE deleted = 0
  AND relation_type IN ('栖息于', '取食', '分布于', '行为', '关联观察');

-- 3) 自检：全部应为 0（不存在中文残留）
SELECT 'protection_level_cn_left' AS t, COUNT(*) AS c
FROM species WHERE protection_level IN ('国家一级', '国家二级', '三有名录')
UNION ALL
SELECT 'relation_type_cn_left', COUNT(*)
FROM knowledge_relation WHERE relation_type IN ('栖息于', '取食', '分布于', '行为', '关联观察');
