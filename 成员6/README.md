# 成员6 · 社区交流与内容审核

阶段一数据库和接口评审材料已就绪。成员6本人已通过数据库基础测试和新版初始化脚本验证，并在 Eclipse、Tomcat 与 MySQL 上跑通第一轮草稿提审竖切。第一轮 SSM 竖切分支为 `feature/M6-community-draft-submit`，拟用 PR 标题为「【成员6】社区交流 第一轮竖切」。`sql/pending` 中的成员6 SQL 为最终待合并评审版本，由组长评审并决定合并。

| 文件 | 用途 |
| --- | --- |
| [community_schema.sql](community_schema.sql) | 帖子、评论、点赞、举报及审核历史五张表 |
| [community_init_data.sql](community_init_data.sql) | 10 条虚构演示帖子及配套互动、举报和审核记录 |
| [community_data_dictionary.md](community_data_dictionary.md) | 字段、约束、状态、逻辑引用与删除登记 |
| [2026-12-01/字段字典.md](2026-12-01/字段字典.md) | 按交付日期提交的同版完整副本，原版保留 |
| [community_api.md](community_api.md) | 11 条指定接口及个人管理等补充提案 |
| [community_design_review.md](community_design_review.md) | 阶段性检查、实测结果与待组长裁定事项 |
| [Test-CommunityInitialization.ps1](Test-CommunityInitialization.ps1) | Windows PowerShell 5.1 隔离库初始化、数据保护与回滚测试 |

组长合并时使用 [M6-community.sql](../sql/pending/M6-community.sql) 和 [M6-community-data.sql](../sql/pending/M6-community-data.sql)。前者与已实测的原始 DDL 逐字节一致。成员6已确定新版采用完整重置，在同一事务内按依赖顺序删除可精确识别的五表演示记录，再根据本次实际生成的 ID 重建。预检发现非演示关联、记录被修改、标识冲突或待核实的跨模块引用风险时阻止整批重置。成员6目录内的原始 SQL 作为历史验证版本保留，部署时只选组长批准的合并版本，避免重复部署。

新版初始化脚本仅用于初始化部署和课程演示测试。执行时需在应用停写窗口使用新的 `mysql --batch` 连接，禁用 `--force` 和自动重连，成功以客户端正常结束并输出 `COMMITTED` 为准。删除范围、风险及待组长确认事项见 [阶段性评审记录](community_design_review.md#待合并-sql-适配)。

## 最终待合并版实测

成员6本人在 MySQL 8.0.46（端口 `3307`）和 Windows PowerShell 5.1 环境验证新版数据脚本。完整重置和重复执行均成功，`post`、`post_comment`、`post_like`、`report_record`、`content_review` 的数量保持为 **10、5、6、3、9**，重建后的核心逻辑关联检查均为 0。自动化测试的空库首次初始化、非演示数据保护、异常事务回滚三项均为 `PASS`。详细记录见 [最终待合并版实测](community_design_review.md#最终待合并版实测)。

## 第一轮 SSM 草稿提审

运行依赖现有 Java 8、Tomcat 和 MySQL。演示前先确认服务连接的数据库已安装公共骨架和社区 DDL。独立测试库 `senzhi_community_test` 中的建表结果只覆盖该库，应用若连接 `senzhi`，须由部署方确认 `senzhi` 已安装社区表。课程演示数据由组长批准的待合并版本提供。

以应用部署地址 `http://localhost:8080/senzhi` 为例，端口和上下文以本机部署为准。

1. 打开 `/senzhi/login` 登录，再打开 `/senzhi/community/post/new` 选择分类、填写标题和正文，保存草稿。
2. 保存后跳转到 `/senzhi/community/post/list`。检查新帖子位于本人列表，状态显示「草稿」。
3. 点击该行「提交审核」。列表应显示「待审核」，该行提审入口随即隐藏。页面通过普通 POST 提交，和 JSON 接口共用同一 Service。

保留 `POST /api/post/save` 与 `POST /api/post/{id}/submit`。本轮保存接口支持 JSON 或普通表单的 `category`、`title`、`content` 入参，返回标准 `Result` 和帖子 ID、状态。本轮范围为新建草稿及 `DRAFT → REVIEW`，本人分页由 JSP 页面提供。图片、观察关联、评论、点赞、举报、管理员审核、公开帖重审和批量删除留待后续。

本轮通过现有拦截器确认登录态，并校验作者归属、软删标记及状态。写入仅使用成员6的 `post` 表。完整 L2 功能权限、公共业务历史、提交后通知及其他模块 Service 留待对应实现可用后对接。社区接口的业务错误和 JSON 解析错误已在本模块返回 `Result`，意外系统异常等仍走公共处理器，待统一 JSON 错误处理联调。

### 人工运行验收

成员6本人更新 Eclipse 工程并部署至 Tomcat，登录后打开新建帖子页面，填写分类、标题和正文并保存。本人帖子列表显示「草稿」，提交审核后显示「待审核」，该行提交按钮消失。MySQL 中已确认同一条帖子更新为 `REVIEW`，正文和页面输入一致，中文显示正常。

| 实测字段 | 值 |
| --- | --- |
| `id` | `16` |
| `title` | 校园银杏观察记录 |
| `category` | `OBSERVATION_NOTE` |
| `status` | `REVIEW` |
| `create_time` | `2026-12-01 15:04:35` |
| `update_time` | `2026-12-01 15:05:02` |
| `deleted` | `0` |

已有构建检查包括 JDK 8、Maven 离线 WAR 打包、两份 JSP 的 Jasper 预编译和 MyBatis Mapper 绑定核对。跨账号提审、重复提审、非法分类、空白及超长输入、未登录跳转、分页边界和表单输出转义仍待专项验收。

## 原始 SQL 基础测试与导入

成员6在 MySQL 8.0.46（端口 `3307`）的独立测试库 `senzhi_community_test` 中复制公共基础表及账号，原 `senzhi` 库未修改。社区五表建表和初始化均成功，帖子、评论、点赞、举报、审核记录分别为 10、5、6、3、9 条，重跑初始化后数量未增加。重复点赞、非法帖子状态、空白审核意见均被相应约束拒绝，五项核心逻辑关联检查结果均为 0，事务回滚使有效点赞数从 5 降到 4 后恢复为 5。状态、分类和点赞分布见 [阶段性评审记录](community_design_review.md#原始-sql-人工-mysql-基础测试)。

首次导入中文数据出现 `ERROR 1366`，执行 `SET NAMES utf8mb4` 后重新导入成功。后续应在导入前将客户端连接字符集设为 `utf8mb4`，并按公共骨架、骨架账号、社区 DDL、社区初始化的顺序在隔离库执行。

初始化脚本只提供社区五表的静态演示数据，复用骨架的 `superadmin`、`admin01`、`user01` 三个账号，观察和附件留空。通知和公共业务历史通过后续应用层流程验证。

后续公共组件对接按评审稿执行。功能权限通过 `RoleService.hasFunc`，公共状态流转通过 `BizHistoryService.record` 同事务记录，通知在提交成功后调用 `NotifyService.push`。操作者与执行身份由服务端确定。状态展示、下拉和分类入参校验使用 `StatusDict`。

待确认事项包括公开帖重审及旧版展示、审核历史粒度、删除及互动权限、举报联动、评论隐藏与审核结果的映射、`demo_key` 的必要性、具体权限码与公共历史对象类型，以及通知类型、接收人和审核事件 ID 去重方案。其他社区业务与跨模块联调均待后续阶段。
