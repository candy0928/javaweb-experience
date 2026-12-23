-- M4-species-cover-image.sql（成员4）
-- 目的：物种图鉴列表与详情页展示物种配图。
-- 方案（与组长确认）：图片文件不入库（不用 BLOB、不新建表），
-- 文件放服务器静态目录 static/img/species/{speciesId}.jpg，
-- species 表新增 cover_image 列只存静态资源路径，如 /static/img/species/1.jpg。
-- 幂等性：列已存在时 ALTER 会报 Duplicate column，属正常可跳过。

ALTER TABLE species
    ADD COLUMN cover_image VARCHAR(200) NULL COMMENT '封面配图路径（静态资源，仅存路径不存文件）' AFTER source;

-- 为现有 30 个物种回填配图路径（文件已随工程打包在 static/img/species/ 下）
UPDATE species SET cover_image = '/static/img/species/1.jpg'  WHERE id = 1;
UPDATE species SET cover_image = '/static/img/species/2.jpg'  WHERE id = 2;
UPDATE species SET cover_image = '/static/img/species/3.jpg'  WHERE id = 3;
UPDATE species SET cover_image = '/static/img/species/4.jpg'  WHERE id = 4;
UPDATE species SET cover_image = '/static/img/species/5.jpg'  WHERE id = 5;
UPDATE species SET cover_image = '/static/img/species/6.jpg'  WHERE id = 6;
UPDATE species SET cover_image = '/static/img/species/7.jpg'  WHERE id = 7;
UPDATE species SET cover_image = '/static/img/species/8.jpg'  WHERE id = 8;
UPDATE species SET cover_image = '/static/img/species/9.jpg'  WHERE id = 9;
UPDATE species SET cover_image = '/static/img/species/10.jpg' WHERE id = 10;
UPDATE species SET cover_image = '/static/img/species/11.jpg' WHERE id = 11;
UPDATE species SET cover_image = '/static/img/species/12.jpg' WHERE id = 12;
UPDATE species SET cover_image = '/static/img/species/13.jpg' WHERE id = 13;
UPDATE species SET cover_image = '/static/img/species/14.jpg' WHERE id = 14;
UPDATE species SET cover_image = '/static/img/species/15.jpg' WHERE id = 15;
UPDATE species SET cover_image = '/static/img/species/16.jpg' WHERE id = 16;
UPDATE species SET cover_image = '/static/img/species/17.jpg' WHERE id = 17;
UPDATE species SET cover_image = '/static/img/species/18.jpg' WHERE id = 18;
UPDATE species SET cover_image = '/static/img/species/19.jpg' WHERE id = 19;
UPDATE species SET cover_image = '/static/img/species/20.jpg' WHERE id = 20;
UPDATE species SET cover_image = '/static/img/species/21.jpg' WHERE id = 21;
UPDATE species SET cover_image = '/static/img/species/22.jpg' WHERE id = 22;
UPDATE species SET cover_image = '/static/img/species/23.jpg' WHERE id = 23;
UPDATE species SET cover_image = '/static/img/species/24.jpg' WHERE id = 24;
UPDATE species SET cover_image = '/static/img/species/25.jpg' WHERE id = 25;
UPDATE species SET cover_image = '/static/img/species/26.jpg' WHERE id = 26;
UPDATE species SET cover_image = '/static/img/species/27.jpg' WHERE id = 27;
UPDATE species SET cover_image = '/static/img/species/28.jpg' WHERE id = 28;
UPDATE species SET cover_image = '/static/img/species/29.jpg' WHERE id = 29;
UPDATE species SET cover_image = '/static/img/species/30.jpg' WHERE id = 30;

-- 回滚：ALTER TABLE species DROP COLUMN cover_image;
-- 说明：后续新增物种若暂无图，cover_image 保持 NULL，页面自动不显示图片，不会报错。
