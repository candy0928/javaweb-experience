-- =====================================================================
-- M1：给系统管理员补「基础资料维护」两个功能位
--   SPECIES_MANAGE  → 物种资料 / 分类目录 / 知识关系
--   CONTENT_PUBLISH → 科普内容 / 公告
-- 任务书 8(1)：系统管理员维护分类、物种资料、知识关系、科普内容和公告。
-- 可重复执行。用法：mysql -uroot -p123456 senzhi < sql/pending/M1-admin-species-content-perm.sql
-- =====================================================================
SET NAMES utf8mb4 COLLATE utf8mb4_general_ci;

UPDATE sys_role
   SET perm_flags = CONCAT(perm_flags, ',SPECIES_MANAGE,CONTENT_PUBLISH')
 WHERE role_code = 'ADMIN'
   AND perm_flags NOT LIKE '%SPECIES_MANAGE%';

UPDATE sys_role
   SET perm_flags = CONCAT(perm_flags, ',CONTENT_PUBLISH')
 WHERE role_code = 'ADMIN'
   AND perm_flags LIKE '%SPECIES_MANAGE%'
   AND perm_flags NOT LIKE '%CONTENT_PUBLISH%';

SELECT role_code, perm_flags FROM sys_role WHERE role_code IN ('ADMIN', 'SUPER_ADMIN');
