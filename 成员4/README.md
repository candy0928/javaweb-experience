# 成员4 物种知识模块

负责人：成员4。范围：分类树、物种档案、收藏、知识关系图谱、样本管理。

## 交付索引

| 日期 | 内容 | 位置 |
| --- | --- | --- |
| 2026-12-02 | 第一轮：species / taxon_node 两表 DDL + 10 条物种数据（动物5+植物5，含完整七级分类路径）+ 字段字典 | `sql/pending/M4-species.sql`、`sql/pending/M4-species-data.sql`、`2026-12-02/字段字典.md` |

## 全组引用须知

- `species_id` 真值：植物 1-5（银杏/侧柏/油松/国槐/白蜡树），动物 6-10（猕猴/赤腹松鼠/狗獾/鸿雁/红隼）。
- 识别结果 / 观察记录 / 野外任务 / 专家复核中的 `species_id` 一律逻辑引用 `species.id`，不伪造。
- 排序规则、口径、删除策略见 `2026-12-02/字段字典.md`。

## 待办（下批）

- knowledge_entity / knowledge_relation / species_favorite / species_sample / sample_observation 五表 DDL 与数据
- 物种 30 条补齐至任务书门槛（当前 10 条）、知识三元组 20 条
- 物种模块竖切（列表 + 分类树展开 + 档案详情）
