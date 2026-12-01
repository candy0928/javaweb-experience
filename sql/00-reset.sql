-- =====================================================================
-- 00-reset.sql  —— 一键清库重来（演示前救命用）
-- 作用：删除整个 senzhi 库。之后重新执行 01-schema.sql、02-init-data.sql
-- 用法：mysql -uroot -p123456 < sql/00-reset.sql
--
-- 注意：建库时显式指定 COLLATE=utf8mb4_general_ci。
--       MySQL 8 默认是 utf8mb4_0900_ai_ci，若库默认与建表语句不一致，
--       跨模块比较字段会报 Illegal mix of collations（2026-12-01 已踩）。
-- =====================================================================
DROP DATABASE IF EXISTS senzhi;
CREATE DATABASE senzhi
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_general_ci;
