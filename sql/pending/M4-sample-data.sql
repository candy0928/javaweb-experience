-- =====================================================================
-- 【成员4 物种知识模块】M4-sample-data.sql（2026-12-04 样本种子 · 第一批图片 20 条）
-- 背景：成员2 已交付 20 张真实图片（10 植物 + 10 动物，许可/来源齐全），
--       见《图片file_id交付清单.md》。本机 file_id 1-20 不可跨环境引用，
--       组长裁定统一绑定键 = 原始文件名（file_info.original_name），
--       各环境用重传包经真实 API 上传后，本脚本按文件名回填 species_sample。
-- 写法说明（与 pending 目录"先 DELETE 再 INSERT"惯例的差异）：
--   1) file_id 跨环境不同，无法用固定 ID 重灌；改为 INSERT ... SELECT +
--      NOT EXISTS 幂等追加，重复执行不会产生重复样本（file_id 唯一键兜底）
--   2) 只按本脚本维护的 20 个文件名追加，不动其他来源的样本数据
--   3) creator/create_by 取 file_info.uploader_id（真实上传人，不伪造）；
--      collect_time 留 NULL（真实采集时间未知，不造）
--   4) 当前 20 条全部已鉴定（IDENTIFIED）并关联物种（19 种，≥10 达标）；
--      待鉴定样本（species_id=NULL、UNIDENTIFIED）随剩余 20 条媒体一起灌
-- 执行顺序：01/02 基线 + M4-knowledge.sql 建表后执行；重传完成后随时可跑
-- 60 条总分配方案（待组长/成员2/成员3 确认）：
--   图 30 = 已交付 20（已鉴定）+ 待补 10（其中 4 条待鉴定）
--   音 30 = 协调中 20 + 待补 10（其中 4 条待鉴定）
-- =====================================================================
SET NAMES utf8mb4 COLLATE utf8mb4_general_ci;
USE senzhi;

-- ---------- 1. 按文件名幂等追加（文件未上传则自动跳过该条） ----------
INSERT INTO species_sample
    (file_id, species_id, media_type, sample_status, source_type,
     audit_status, creator_id, create_by)
SELECT f.id, m.sid, 'IMAGE', 'IDENTIFIED', 'MANUAL', 'APPROVED',
       f.uploader_id, f.uploader_id
FROM (
    SELECT '01_Ginkgo_biloba_living.jpg'          AS fname, 1  AS sid
    UNION ALL SELECT '02_Platycladus_orientalis_living.jpg', 2
    UNION ALL SELECT '03_Pinus_tabuliformis.jpg',            3
    UNION ALL SELECT '04_Sophora_japonica.jpg',             4
    UNION ALL SELECT '05_Fraxinus_chinensis.jpg',           5
    UNION ALL SELECT '06_Macaca_mulatta.jpg',               6
    UNION ALL SELECT '07_Callosciurus_erythraeus.jpg',      7
    UNION ALL SELECT '08_Meles_meles.jpg',                  8
    UNION ALL SELECT '10_Falco_tinnunculus.jpg',            10
    UNION ALL SELECT '11_Pinus_bungeana.jpg',               11
    UNION ALL SELECT '14_Quercus_variabilis.jpg',           14
    UNION ALL SELECT '17_Orychophragmus_violaceus.jpg',     17
    UNION ALL SELECT '19_Forsythia_suspensa_living.jpg',    19
    UNION ALL SELECT '20_Lagerstroemia_indica_living.jpg',  20
    UNION ALL SELECT '21_Prionailurus_bengalensis.jpg',     21
    UNION ALL SELECT '24_Cyanopica_cyanus.jpg',             24
    UNION ALL SELECT '25_Spilopelia_chinensis.jpg',         25
    UNION ALL SELECT '26_Pycnonotus_sinensis.jpg',          26
    UNION ALL SELECT '30_Phasianus_colchicus_living.jpg',   30
    UNION ALL SELECT '28_Pelophylax_nigromaculatus.jpg',    28
) m
JOIN file_info f
  ON f.original_name = m.fname
 AND f.media_type = 'IMAGE'
 AND f.deleted = 0
WHERE NOT EXISTS (
    SELECT 1 FROM species_sample s WHERE s.file_id = f.id
);

-- ---------- 2. 自检：应补齐 20 条、覆盖 19 个物种 ----------
-- 2.1 本批 20 个文件名中，尚未匹配到 file_info 的（应为空；非空=该环境未重传）
SELECT m.fname AS missing_file
FROM (
    SELECT '01_Ginkgo_biloba_living.jpg'          AS fname
    UNION ALL SELECT '02_Platycladus_orientalis_living.jpg'
    UNION ALL SELECT '03_Pinus_tabuliformis.jpg'
    UNION ALL SELECT '04_Sophora_japonica.jpg'
    UNION ALL SELECT '05_Fraxinus_chinensis.jpg'
    UNION ALL SELECT '06_Macaca_mulatta.jpg'
    UNION ALL SELECT '07_Callosciurus_erythraeus.jpg'
    UNION ALL SELECT '08_Meles_meles.jpg'
    UNION ALL SELECT '10_Falco_tinnunculus.jpg'
    UNION ALL SELECT '11_Pinus_bungeana.jpg'
    UNION ALL SELECT '14_Quercus_variabilis.jpg'
    UNION ALL SELECT '17_Orychophragmus_violaceus.jpg'
    UNION ALL SELECT '19_Forsythia_suspensa_living.jpg'
    UNION ALL SELECT '20_Lagerstroemia_indica_living.jpg'
    UNION ALL SELECT '21_Prionailurus_bengalensis.jpg'
    UNION ALL SELECT '24_Cyanopica_cyanus.jpg'
    UNION ALL SELECT '25_Spilopelia_chinensis.jpg'
    UNION ALL SELECT '26_Pycnonotus_sinensis.jpg'
    UNION ALL SELECT '30_Phasianus_colchicus_living.jpg'
    UNION ALL SELECT '28_Pelophylax_nigromaculatus.jpg'
) m
WHERE NOT EXISTS (
    SELECT 1 FROM file_info f
    WHERE f.original_name = m.fname AND f.media_type = 'IMAGE' AND f.deleted = 0
);

-- 2.2 样本总量统计（本批执行后 image_identified 应=20）
SELECT media_type, sample_status, COUNT(*) AS cnt
FROM species_sample
WHERE deleted = 0
GROUP BY media_type, sample_status;

-- 2.3 详情页口径抽查：银杏（species_id=1）应显示 图像 1 份 / 音频 0 份
SELECT s.id, s.name_cn,
       (SELECT COUNT(*) FROM species_sample ss
         WHERE ss.species_id = s.id AND ss.media_type = 'IMAGE' AND ss.deleted = 0) AS image_count,
       (SELECT COUNT(*) FROM species_sample ss
         WHERE ss.species_id = s.id AND ss.media_type = 'AUDIO' AND ss.deleted = 0) AS audio_count
FROM species s
WHERE s.id = 1;
