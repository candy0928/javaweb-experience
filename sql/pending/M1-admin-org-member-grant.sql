-- =====================================================================
-- M1：给系统管理员（ADMIN）补 ORG_MEMBER 功能位
--
-- 背景：任务书 8(1)「系统管理员……维护单位」要求 ADMIN 能进单位管理。
--       01/02 的种子里已包含该功能位；本脚本用于**已经初始化过的库**补齐，
--       可重复执行（已含 ORG_MEMBER 时不会重复追加）。
--
-- 用法：mysql -uroot -p123456 senzhi < sql/pending/M1-admin-org-member-grant.sql
-- 说明：不改 01-schema.sql / 02-init-data.sql，只做数据补齐。
-- =====================================================================
SET NAMES utf8mb4 COLLATE utf8mb4_general_ci;

UPDATE sys_role
SET perm_flags = CONCAT(perm_flags, ',ORG_MEMBER')
WHERE role_code = 'ADMIN'
  AND perm_flags IS NOT NULL
  AND perm_flags NOT LIKE '%ORG_MEMBER%';

-- 自检：应输出 ADMIN 的完整权限串，且包含 ORG_MEMBER
SELECT role_code, perm_flags FROM sys_role WHERE role_code = 'ADMIN';
