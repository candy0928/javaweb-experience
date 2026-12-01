# 成员6 · 社区交流与内容审核

阶段一数据库与接口评审稿已落盘，社区数据库基础测试已由成员6本人操作通过。分支为 `feature/member6-community`，公共接口基准为 `ea955cb`。组长审核后统一合并公共建表与初始化脚本。

| 文件 | 用途 |
| --- | --- |
| [community_schema.sql](community_schema.sql) | 帖子、评论、点赞、举报及审核历史五张表 |
| [community_init_data.sql](community_init_data.sql) | 10 条虚构演示帖子及配套互动、举报和审核记录 |
| [community_data_dictionary.md](community_data_dictionary.md) | 字段、约束、状态、逻辑引用与删除登记 |
| [community_api.md](community_api.md) | 11 条指定接口及个人管理等补充提案 |
| [community_design_review.md](community_design_review.md) | 阶段性合规检查、重审快照方案与待组长裁定事项 |

## 数据库基础测试与导入

成员6在 MySQL 8.0.46（端口 `3307`）的独立测试库 `senzhi_community_test` 中复制公共基础表及账号，原 `senzhi` 库未修改。社区五表建表和初始化均成功，帖子、评论、点赞、举报、审核记录分别为 10、5、6、3、9 条，重跑初始化后数量未增加。重复点赞、非法帖子状态、空白审核意见均被相应约束拒绝，五项核心逻辑关联检查结果均为 0，事务回滚使有效点赞数从 5 降到 4 后恢复为 5。状态、分类和点赞分布见 [阶段性评审记录](community_design_review.md#人工-mysql-基础测试)。

首次导入中文数据出现 `ERROR 1366`，执行 `SET NAMES utf8mb4` 后重新导入成功。后续应在导入前将客户端连接字符集设为 `utf8mb4`，并按公共骨架、骨架账号、社区 DDL、社区初始化的顺序在隔离库执行。

初始化脚本只提供社区五表的静态演示数据，复用骨架的 `superadmin`、`admin01`、`user01` 三个账号，观察和附件留空。通知和公共业务历史通过后续应用层流程验证。

功能权限通过 `RoleService.hasFunc`。操作者与执行身份由服务端确定，状态流转通过 `BizHistoryService.record` 同事务记录，通知在提交成功后调用 `NotifyService.push`。状态展示、下拉和入参校验使用 `StatusDict`。

待确认事项包括公开帖重审及旧版展示、审核历史粒度、删除及互动权限、举报联动、评论隐藏与审核结果的映射、`demo_key` 的必要性、具体权限码与公共历史对象类型，以及通知类型、接收人和审核事件 ID 去重方案。Java 业务与页面实现、跨模块联调均待后续阶段。
