# 成员4 物种知识模块

负责人：成员4。范围：分类树、物种档案、收藏、知识关系图谱、样本管理。

## 交付索引

| 日期 | 内容 | 位置 | 状态 |
| --- | --- | --- | --- |
| 2026-12-02 | 第一轮：species / taxon_node 两表 DDL + 10 条物种 + 字段字典 | `sql/pending/M4-species.sql`、`M4-species-data.sql`、`2026-12-02/字段字典.md` | 已合并（PR #6，b7213e7） |
| 2026-12-02 | 第二批：species 同步 maintainer_id（裁定①）；知识实体/关系/收藏/样本/样本观察五表 DDL；物种补齐 30 条（动15/植15）；实体15 + 三元组20 + 收藏种子 | `sql/pending/M4-species.sql`（更新）、`M4-knowledge.sql`、`M4-knowledge-data.sql`、`2026-12-02/字段字典.md` | PR 待评审 |

## 全组引用须知

- `species_id` 真值：植物 1-5、11-20；动物 6-10、21-30（第一轮 1-10 编号不变，明细见 `2026-12-02/字段字典.md` 第 8 节）。
- 识别结果 / 观察记录 / 野外任务 / 专家复核中的 `species_id` 一律逻辑引用 `species.id`，不伪造。
- 知识引用（成员5）：`answer_reference.ref_type='KNOWLEDGE'` 时 `ref_id` = `knowledge_entity.id`（1-15）；`=SPECIES'` 时 = `species.id`。
- 样本（species_sample）file_id 走成员2 的 file_info 真实上传；60 条样本种子待成员2/3 提供 file_id 清单后由成员4 汇总，不伪造。

## 待办

- 物种模块竖切：列表/详情/分类树接口 + 图鉴页面（套 L3 三栏布局），`SpeciesService.search/getById` 接口签名随竖切先行
- 样本 60 条种子数据（待成员2/3 的 file_id 清单）
- 状态字典登记：knowledge_entity.entity_type / knowledge_relation.relation_type 两域
