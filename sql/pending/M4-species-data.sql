-- =====================================================================
-- 【成员4 物种知识模块】M4-species-data.sql（第一轮：分类树 + 10 条物种）
-- 说明：
--   1) 执行顺序：先 M4-species.sql 建表，再本脚本
--   2) 可重复执行：先 DELETE 再 INSERT（遵循 sql/pending/README.md）；
--      未修改会话级 autocommit，不影响后续脚本（见 M6 教训）
--   3) species_id 是全组真值，identify_result / observation / field_task /
--      verification 的 species_id 请按下表引用，禁止伪造：
--      植物 1-5：银杏1 侧柏2 油松3 国槐4 白蜡树5
--      动物 6-10：猕猴6 赤腹松鼠7 狗獾8 鸿雁9 红隼10
--   4) taxon_node 的 id 分段：植物 1-99，动物 100-199，中间留空便于扩展
--   5) 每条物种均含完整七级分类路径（界>门>纲>目>科>属>种）：
--      species.class_path 为快照；taxon_node 中对应链路"种"级叶节点挂 species_id
--   6) 演示口诀：30 条物种、20 条知识关系由成员4 后续批次补齐，本批先保 10 条真值
-- =====================================================================
SET NAMES utf8mb4 COLLATE utf8mb4_general_ci;
USE senzhi;

-- ---------- 清空重灌（本两张表均由成员4 维护） ----------
DELETE FROM taxon_node;
DELETE FROM species;

-- ---------- 1. 分类树：植物（id 1-99） ----------
INSERT INTO taxon_node (id, parent_id, name_cn, name_latin, rank_level, root_type, source, sort_no, species_id) VALUES
(1,  NULL, '植物界',     'Plantae',          'KINGDOM', 'PLANT', '《中国植物志》分类体系', 1, NULL),
(2,  1,    '裸子植物门', 'Gymnospermae',     'PHYLUM',  'PLANT', '《中国植物志》分类体系', 1, NULL),
(3,  2,    '银杏纲',     'Ginkgoopsida',     'CLASS',   'PLANT', '《中国植物志》分类体系', 1, NULL),
(4,  3,    '银杏目',     'Ginkgoales',       'ORDER',   'PLANT', '《中国植物志》分类体系', 1, NULL),
(5,  4,    '银杏科',     'Ginkgoaceae',      'FAMILY',  'PLANT', '《中国植物志》分类体系', 1, NULL),
(6,  5,    '银杏属',     'Ginkgo',           'GENUS',   'PLANT', '《中国植物志》分类体系', 1, NULL),
(7,  6,    '银杏',       'Ginkgo biloba',    'SPECIES', 'PLANT', '《中国植物志》分类体系', 1, 1),
(8,  2,    '松杉纲',     'Coniferopsida',    'CLASS',   'PLANT', '《中国植物志》分类体系', 2, NULL),
(9,  8,    '松柏目',     'Coniferales',      'ORDER',   'PLANT', '《中国植物志》分类体系', 1, NULL),
(10, 9,    '柏科',       'Cupressaceae',     'FAMILY',  'PLANT', '《中国植物志》分类体系', 1, NULL),
(11, 10,   '侧柏属',     'Platycladus',      'GENUS',   'PLANT', '《中国植物志》分类体系', 1, NULL),
(12, 11,   '侧柏',       'Platycladus orientalis', 'SPECIES', 'PLANT', '《中国植物志》分类体系', 1, 2),
(13, 9,    '松科',       'Pinaceae',         'FAMILY',  'PLANT', '《中国植物志》分类体系', 2, NULL),
(14, 13,   '松属',       'Pinus',            'GENUS',   'PLANT', '《中国植物志》分类体系', 1, NULL),
(15, 14,   '油松',       'Pinus tabuliformis', 'SPECIES', 'PLANT', '《中国植物志》分类体系', 1, 3),
(16, 1,    '被子植物门', 'Angiospermae',     'PHYLUM',  'PLANT', '《中国植物志》分类体系', 2, NULL),
(17, 16,   '木兰纲',     'Magnoliopsida',    'CLASS',   'PLANT', '《中国植物志》分类体系', 1, NULL),
(18, 17,   '豆目',       'Fabales',         'ORDER',   'PLANT', '《中国植物志》分类体系', 1, NULL),
(19, 18,   '豆科',       'Fabaceae',        'FAMILY',  'PLANT', '《中国植物志》分类体系', 1, NULL),
(20, 19,   '槐属',       'Sophora',         'GENUS',   'PLANT', '《中国植物志》分类体系', 1, NULL),
(21, 20,   '国槐',       'Sophora japonica', 'SPECIES', 'PLANT', '《中国植物志》分类体系', 1, 4),
(22, 17,   '玄参目',     'Scrophulariales', 'ORDER',   'PLANT', '《中国植物志》分类体系', 2, NULL),
(23, 22,   '木犀科',     'Oleaceae',        'FAMILY',  'PLANT', '《中国植物志》分类体系', 1, NULL),
(24, 23,   '梣属',       'Fraxinus',        'GENUS',   'PLANT', '《中国植物志》分类体系', 1, NULL),
(25, 24,   '白蜡树',     'Fraxinus chinensis', 'SPECIES', 'PLANT', '《中国植物志》分类体系', 1, 5);

-- ---------- 2. 分类树：动物（id 100-199） ----------
INSERT INTO taxon_node (id, parent_id, name_cn, name_latin, rank_level, root_type, source, sort_no, species_id) VALUES
(100, NULL, '动物界',     'Animalia',              'KINGDOM', 'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(101, 100,  '脊索动物门', 'Chordata',              'PHYLUM',  'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(102, 101,  '哺乳纲',     'Mammalia',              'CLASS',   'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(103, 102,  '灵长目',     'Primates',              'ORDER',   'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(104, 103,  '猴科',       'Cercopithecidae',       'FAMILY',  'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(105, 104,  '猕猴属',     'Macaca',                'GENUS',   'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(106, 105,  '猕猴',       'Macaca mulatta',        'SPECIES', 'ANIMAL', '《中国动物志》分类体系', 1, 6),
(107, 102,  '啮齿目',     'Rodentia',              'ORDER',   'ANIMAL', '《中国动物志》分类体系', 2, NULL),
(108, 107,  '松鼠科',     'Sciuridae',             'FAMILY',  'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(109, 108,  '丽松鼠属',   'Callosciurus',          'GENUS',   'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(110, 109,  '赤腹松鼠',   'Callosciurus erythraeus', 'SPECIES', 'ANIMAL', '《中国动物志》分类体系', 1, 7),
(111, 102,  '食肉目',     'Carnivora',             'ORDER',   'ANIMAL', '《中国动物志》分类体系', 3, NULL),
(112, 111,  '鼬科',       'Mustelidae',            'FAMILY',  'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(113, 112,  '獾属',       'Meles',                 'GENUS',   'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(114, 113,  '狗獾',       'Meles meles',           'SPECIES', 'ANIMAL', '《中国动物志》分类体系', 1, 8),
(115, 101,  '鸟纲',       'Aves',                  'CLASS',   'ANIMAL', '《中国动物志》分类体系', 2, NULL),
(116, 115,  '雁形目',     'Anseriformes',          'ORDER',   'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(117, 116,  '鸭科',       'Anatidae',              'FAMILY',  'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(118, 117,  '雁属',       'Anser',                 'GENUS',   'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(119, 118,  '鸿雁',       'Anser cygnoides',       'SPECIES', 'ANIMAL', '《中国动物志》分类体系', 1, 9),
(120, 115,  '隼形目',     'Falconiformes',         'ORDER',   'ANIMAL', '《中国动物志》分类体系', 2, NULL),
(121, 120,  '隼科',       'Falconidae',            'FAMILY',  'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(122, 121,  '隼属',       'Falco',                 'GENUS',   'ANIMAL', '《中国动物志》分类体系', 1, NULL),
(123, 122,  '红隼',       'Falco tinnunculus',     'SPECIES', 'ANIMAL', '《中国动物志》分类体系', 1, 10);

-- ---------- 3. 物种档案：植物 5 条（id 1-5） ----------
INSERT INTO species (id, taxon_node_id, name_cn, name_latin, category, class_path, habitat, morphology, intro, protection_level, source, audit_status) VALUES
(1, 7,  '银杏', 'Ginkgo biloba', 'PLANT',
 '植物界>裸子植物门>银杏纲>银杏目>银杏科>银杏属>银杏',
 '温带落叶阔叶林、城市绿化带',
 '落叶乔木；叶扇形，先端二裂，秋季转金黄；种子核果状，外种皮肉质有异味',
 '中国特有孑遗植物，被誉为"活化石"，华北城市绿化常见',
 NULL, '《中国植物志》第七卷', 'APPROVED'),
(2, 12, '侧柏', 'Platycladus orientalis', 'PLANT',
 '植物界>裸子植物门>松杉纲>松柏目>柏科>侧柏属>侧柏',
 '山地阳坡、石灰岩山地、城市绿化',
 '常绿乔木；小枝扁平，鳞叶交互对生；球果种鳞木质，成熟时开裂',
 '华北地区主要常绿造林与绿化树种，耐旱耐瘠薄',
 NULL, '《中国植物志》第七卷', 'APPROVED'),
(3, 15, '油松', 'Pinus tabuliformis', 'PLANT',
 '植物界>裸子植物门>松杉纲>松柏目>松科>松属>油松',
 '山地针叶林、阳坡',
 '常绿乔木；针叶两针一束，粗硬深绿；球果卵球形，宿存数年',
 '华北山地代表性针叶树种，主要造林树种之一',
 NULL, '《中国植物志》第七卷', 'APPROVED'),
(4, 21, '国槐', 'Sophora japonica', 'PLANT',
 '植物界>被子植物门>木兰纲>豆目>豆科>槐属>国槐',
 '华北平原、城市行道树',
 '落叶乔木；奇数羽状复叶；圆锥花序顶生，花黄白色；荚果念珠状',
 '北京市市树之一，常见乡土行道树种，栽培历史悠久',
 NULL, '《中国植物志》第四十卷', 'APPROVED'),
(5, 25, '白蜡树', 'Fraxinus chinensis', 'PLANT',
 '植物界>被子植物门>木兰纲>玄参目>木犀科>梣属>白蜡树',
 '河岸滩地、平原绿化',
 '落叶乔木；奇数羽状复叶，小叶对生；圆锥花序无花瓣；翅果倒披针形',
 '耐水湿，常用作护岸与庭荫绿化树种',
 NULL, '《中国植物志》第六十一卷', 'APPROVED');

-- ---------- 4. 物种档案：动物 5 条（id 6-10） ----------
INSERT INTO species (id, taxon_node_id, name_cn, name_latin, category, class_path, habitat, morphology, intro, protection_level, source, audit_status) VALUES
(6, 106, '猕猴', 'Macaca mulatta', 'ANIMAL',
 '动物界>脊索动物门>哺乳纲>灵长目>猴科>猕猴属>猕猴',
 '山地阔叶林、多岩山地',
 '体型中等；毛色灰褐，背部毛较长；面部裸露呈肉红色；尾长约为体长之半',
 '群居性灵长类，我国常见猴类',
 '国家二级', '《中国动物志》兽纲·灵长目卷', 'APPROVED'),
(7, 110, '赤腹松鼠', 'Callosciurus erythraeus', 'ANIMAL',
 '动物界>脊索动物门>哺乳纲>啮齿目>松鼠科>丽松鼠属>赤腹松鼠',
 '阔叶林、城市公园',
 '中小型松鼠；背部橄榄灰褐色，腹部及四肢内侧赤红色；尾蓬松',
 '树栖性啮齿类，常见于城市绿地与林缘',
 '三有名录', '《中国动物志》兽纲·啮齿目卷', 'APPROVED'),
(8, 114, '狗獾', 'Meles meles', 'ANIMAL',
 '动物界>脊索动物门>哺乳纲>食肉目>鼬科>獾属>狗獾',
 '林缘、灌丛、田野',
 '体形粗壮；头尖吻长，面部具黑白相间条纹；背部灰褐，四肢黑棕色',
 '夜行性鼬科动物，善于掘土穴居，华北丘陵常见',
 '三有名录', '《中国动物志》兽纲·食肉目卷', 'APPROVED'),
(9, 119, '鸿雁', 'Anser cygnoides', 'ANIMAL',
 '动物界>脊索动物门>鸟纲>雁形目>鸭科>雁属>鸿雁',
 '湖泊、湿地、稻田',
 '体型大，颈较长；嘴黑色，额基具白色细带；体羽灰褐色，下腹及尾下白色',
 '候鸟，家鹅的祖先之一，迁徙季结群见于华北湿地',
 '国家二级', '《中国动物志》鸟纲·雁形目卷', 'APPROVED'),
(10, 123, '红隼', 'Falco tinnunculus', 'ANIMAL',
 '动物界>脊索动物门>鸟纲>隼形目>隼科>隼属>红隼',
 '山地、旷野、城市上空',
 '小型猛禽；雄鸟头灰色、背砖红色具黑斑；雌鸟通体棕褐带纵纹；尾羽末端黑色宽带',
 '常见于城市上空，常悬停定翼捕食',
 '国家二级', '《中国动物志》鸟纲·隼形目卷', 'APPROVED');

-- ---------- 5. 自检 ----------
SELECT 'taxon_node' AS t, COUNT(*) AS c FROM taxon_node UNION ALL
SELECT 'species', COUNT(*) FROM species UNION ALL
SELECT 'species_plant', COUNT(*) FROM species WHERE category='PLANT' UNION ALL
SELECT 'species_animal', COUNT(*) FROM species WHERE category='ANIMAL' UNION ALL
SELECT 'species_full_path', COUNT(*) FROM species WHERE class_path IS NOT NULL AND taxon_node_id IS NOT NULL;
-- 预期：taxon_node=49(植物25+动物24), species=10, species_plant=5, species_animal=5, species_full_path=10
