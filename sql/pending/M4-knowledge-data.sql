-- =====================================================================
-- 【成员4 物种知识模块】M4-knowledge-data.sql（第二批种子数据）
-- 内容：知识实体 15 条 + 知识关系三元组 20 条 + 物种收藏 5 条
-- 说明：
--   1) 执行顺序：先 M4-knowledge.sql 建表，且 M4-species-data.sql 已灌入
--      （三元组的 SPECIES 主体引用 species.id 真值 1-30）
--   2) 可重复执行：先 DELETE 再 INSERT；未修改会话级 autocommit
--   3) knowledge_entity.id 1-15 为全组真值：
--      1-6 HABITAT 生境、7-10 FOOD 食物、11-14 BEHAVIOR 行为、15 REGION 地区
--      其中 12(候鸟迁徙)挂 taxon_node_id=115(鸟纲)、13(悬停定翼捕食)挂
--      species_id=10(红隼)——演示两种挂接方式，其余通用实体两个挂接列均为 NULL
--   4) 2026-12-03 组长裁定：relation_type 与状态字典 KNOWLEDGE_RELATION 域对齐
--      改存英文码（HABITAT=栖息于 / FOOD=取食 / DISTRIBUTION=分布于 /
--      BEHAVIOR=行为 / OBSERVATION=关联观察），页面用 StatusDict.label() 转中文；
--      已灌中文旧值的库执行 M4-code-align.sql 一次性迁移
--   5) 样本表（species_sample / sample_observation）本轮只交结构不灌种子：
--      样本文件 file_id 属成员2 的 file_info 真实上传（一份媒体一条样本），
--      60 条样本数据待成员2/3 提供真实 file_id 清单后由成员4 汇总灌入，不伪造
--   6) 收藏种子使用公共演示账号：user01(id=3)、admin01(id=2)，不伪造专家资格
-- =====================================================================
SET NAMES utf8mb4 COLLATE utf8mb4_general_ci;
USE senzhi;

-- ---------- 清空重灌（本三张表均由成员4 维护） ----------
DELETE FROM knowledge_relation;
DELETE FROM knowledge_entity;
DELETE FROM species_favorite;

-- ---------- 1. 知识实体（15 条） ----------
INSERT INTO knowledge_entity (id, entity_type, name, intro, species_id, taxon_node_id, source) VALUES
(1,  'HABITAT', '温带落叶阔叶林', '华北典型森林生境，以栎类、椴类为主', NULL, NULL, '课程设计构造数据'),
(2,  'HABITAT', '山地针叶林', '以油松、侧柏为主的山地针叶林生境', NULL, NULL, '课程设计构造数据'),
(3,  'HABITAT', '城市湿地', '城市公园与河湖湿地生境', NULL, NULL, '课程设计构造数据'),
(4,  'HABITAT', '林缘灌丛', '林缘与荒坡以荆条、酸枣为主的灌丛生境', NULL, NULL, '课程设计构造数据'),
(5,  'HABITAT', '河湖湿地', '河流湖泊与沿岸滩涂生境', NULL, NULL, '课程设计构造数据'),
(6,  'HABITAT', '城市公园绿地', '城市公园、行道与庭院绿地生境', NULL, NULL, '课程设计构造数据'),
(7,  'FOOD', '植物种子', '鸟类与兽类常见食物来源', NULL, NULL, '课程设计构造数据'),
(8,  'FOOD', '浆果', '灌木浆果类食物，秋冬季鸟类重要食源', NULL, NULL, '课程设计构造数据'),
(9,  'FOOD', '昆虫', '鸟类、刺猬等的主要动物性食物', NULL, NULL, '课程设计构造数据'),
(10, 'FOOD', '水生植物', '雁鸭类在水域取食的沉水与挺水植物', NULL, NULL, '课程设计构造数据'),
(11, 'BEHAVIOR', '夜行性', '夜间活动、白天隐蔽的昼夜节律', NULL, NULL, '课程设计构造数据'),
(12, 'BEHAVIOR', '候鸟迁徙', '随季节长距离往返繁殖地与越冬地的行为', NULL, 115, '课程设计构造数据(挂鸟纲节点)'),
(13, 'BEHAVIOR', '悬停定翼捕食', '在空中定点悬停、锁定地面猎物后俯冲捕食', 10, NULL, '课程设计构造数据(挂红隼物种)'),
(14, 'BEHAVIOR', '蛰伏越冬', '冬季低温期蛰伏洞中、依靠储脂越冬', NULL, NULL, '课程设计构造数据'),
(15, 'REGION', '华北山地', '华北地区中低山及丘陵地带', NULL, NULL, '课程设计构造数据');

-- ---------- 2. 知识关系三元组（20 条，主体-关系-客体均可回溯真实ID） ----------
INSERT INTO knowledge_relation (id, subject_type, subject_ref_id, relation_type, object_type, object_ref_id, relation_desc, source) VALUES
(1,  'SPECIES', 1,  'HABITAT', 'ENTITY', 1, '银杏常见于温带落叶阔叶林与城市绿化', '课程设计构造数据'),
(2,  'SPECIES', 4,  'HABITAT', 'ENTITY', 1, '国槐为城市行道与落叶阔叶林常见种', '课程设计构造数据'),
(3,  'SPECIES', 3,  'HABITAT', 'ENTITY', 2, '油松是华北山地针叶林的建群种', '课程设计构造数据'),
(4,  'SPECIES', 2,  'HABITAT', 'ENTITY', 2, '侧柏多见于干旱阳坡与石灰岩山地', '课程设计构造数据'),
(5,  'SPECIES', 15, 'HABITAT', 'ENTITY', 4, '荆条是林缘灌丛的优势种', '课程设计构造数据'),
(6,  'SPECIES', 16, 'HABITAT', 'ENTITY', 4, '酸枣常与荆条组成灌丛', '课程设计构造数据'),
(7,  'SPECIES', 9,  'HABITAT', 'ENTITY', 3, '鸿雁迁徙季见于城市湿地', '课程设计构造数据'),
(8,  'SPECIES', 30, 'HABITAT', 'ENTITY', 4, '环颈雉偏好草灌丛边缘', '课程设计构造数据'),
(9,  'SPECIES', 6,  'FOOD',   'ENTITY', 7, '猕猴取食植物种子与果实', '课程设计构造数据'),
(10, 'SPECIES', 7,  'FOOD',   'ENTITY', 7, '赤腹松鼠以种子为主食', '课程设计构造数据'),
(11, 'SPECIES', 7,  'FOOD',   'ENTITY', 8, '赤腹松鼠秋冬季大量取食浆果', '课程设计构造数据'),
(12, 'SPECIES', 24, 'FOOD',   'ENTITY', 9, '灰喜鹊繁殖季捕食大量昆虫', '课程设计构造数据'),
(13, 'SPECIES', 26, 'FOOD',   'ENTITY', 8, '白头鹎秋冬以浆果为主食', '课程设计构造数据'),
(14, 'SPECIES', 10, 'FOOD',   'ENTITY', 9, '红隼捕食昆虫、鼠类等', '课程设计构造数据'),
(15, 'SPECIES', 9,  'FOOD',   'ENTITY', 10, '鸿雁在浅水区取食水生植物', '课程设计构造数据'),
(16, 'SPECIES', 8,  'BEHAVIOR', 'ENTITY', 11, '狗獾夜间外出觅食', '课程设计构造数据'),
(17, 'SPECIES', 22, 'BEHAVIOR', 'ENTITY', 11, '猪獾与狗獾同为夜行性', '课程设计构造数据'),
(18, 'SPECIES', 29, 'BEHAVIOR', 'ENTITY', 14, '东北刺猬冬季蛰伏越冬', '课程设计构造数据'),
(19, 'SPECIES', 9,  'BEHAVIOR', 'ENTITY', 12, '鸿雁春秋两季沿湿地迁徙', '课程设计构造数据'),
(20, 'SPECIES', 10, 'BEHAVIOR', 'ENTITY', 13, '红隼典型捕食行为为悬停定翼', '课程设计构造数据');

-- ---------- 3. 物种收藏种子（5 条；user01=3、admin01=2 为公共演示账号） ----------
INSERT INTO species_favorite (id, user_id, species_id) VALUES
(1, 3, 1),   -- user01 收藏 银杏
(2, 3, 9),   -- user01 收藏 鸿雁
(3, 3, 10),  -- user01 收藏 红隼
(4, 3, 24),  -- user01 收藏 灰喜鹊
(5, 2, 6);   -- admin01 收藏 猕猴

-- ---------- 4. 自检 ----------
SELECT 'knowledge_entity' AS t, COUNT(*) AS c FROM knowledge_entity UNION ALL
SELECT 'knowledge_relation', COUNT(*) FROM knowledge_relation UNION ALL
SELECT 'entity_species_linked', COUNT(*) FROM knowledge_entity WHERE species_id IS NOT NULL UNION ALL
SELECT 'entity_taxon_linked', COUNT(*) FROM knowledge_entity WHERE taxon_node_id IS NOT NULL UNION ALL
SELECT 'relation_species_subject', COUNT(*) FROM knowledge_relation WHERE subject_type='SPECIES' UNION ALL
SELECT 'species_favorite', COUNT(*) FROM species_favorite;
-- 预期：knowledge_entity=15, knowledge_relation=20, entity_species_linked=1,
--       entity_taxon_linked=1, relation_species_subject=20, species_favorite=5
