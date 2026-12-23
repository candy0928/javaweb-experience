# sql/pending —— 各成员待合并的 DDL

命名：M<编号>-<模块>.sql / M<编号>-<模块>-data.sql
规矩：不改 ../01-schema.sql；数据脚本先 DELETE 再 INSERT；文件名用英文数字

## 2026-12-23 合并说明

以下 4 张表已并入 `sql/01-schema.sql`，新环境不再需要执行对应增量脚本（文件保留作历史记录）：

- M3-audio-list-removal.sql → audio_list_removal
- M6-post-image.sql → post_image
- M6-post-revision.sql → post_revision（含 post.status 的 REVISION_REVIEW 约束）
- M6-species-suggestion.sql → species_suggestion

另外 `api_config.model_name`、`expert_question.source_type` 两列也已并入 01-schema。
