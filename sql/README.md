# 数据库脚本说明

数据库：MySQL 8.0+（开发验收使用 8.4.13），字符集 `utf8mb4`、排序规则 `utf8mb4_general_ci`、引擎 InnoDB。

## 方式一：一键重置并初始化（推荐）

```bash
mysql -uroot -p123456 < sql/init-all.sql
```

`init-all.sql` = `00-reset.sql`（删除并重建 `senzhi` 库）+ `01-schema.sql`（建 54 张表）+ `02-init-data.sql`（写入演示数据）。
注意：会清空现有 `senzhi` 库，请勿在生产数据上执行。

## 方式二：分步执行

```bash
mysql -uroot -p123456 < sql/00-reset.sql       # 可选：清空重建 senzhi
mysql -uroot -p123456 < sql/01-schema.sql      # 54 张表（完整，可重复执行）
mysql -uroot -p123456 < sql/02-init-data.sql   # 初始数据（8 个演示账号等）
```

## 口令与账号

- 应用连接配置在 `src/main/resources/jdbc.properties`，默认 `root / 123456`；本机口令不同时只改 `jdbc.password`。
- 初始化脚本写入 8 个演示账号，口令统一为 `123456`，密码摘要为 `SHA-256(明文 + "senzhi2026")`。

## 关于 sql/pending

`sql/pending` 是开发过程中的增量脚本归档。原先缺少的 4 张表（`post_image`、`post_revision`、`species_suggestion`、`audio_list_removal`）以及 `api_config.model_name`、`expert_question.source_type` 两列已并入 `01-schema.sql`，新环境不需要再执行这些增量脚本。
