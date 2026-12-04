# 成员6 · 社区交流与内容审核

## 第四轮 PR 交付

成员 6 已在本机浏览器复验登录回跳，`status`、`pageNum` 均保留。公开社区主从视图、统一导航、搜索布局及内容审核和举报处理表单均有改善。完整验收结果、前序自动化记录和合规检查见 [第四轮最终交付与验收](community_design_review.md#第四轮最终交付与验收)。

本轮交付包括事务内权限并发保护、退回补正、草稿批量软删、本人和举报列表筛选、社区导航及页面优化。草稿批量删除暂按组长批准的方案 B 防护，待公共列表支持 `data-csrf` 后统一改用标准 CSRF Token。[社区接口](community_api.md)记录路由与安全约定。

后续由公共组件协调分类切换的滚动遮挡、工作台列表在 360/390 像素宽度下的横向溢出及静态资源版本号。社区下轮移除新建帖表单下方重复的「返回我的帖子」，并另行安排已发布帖版本管理、图片附件、观察记录关联及评论治理。

## 第三轮本机实际验收

成员 6 已完成 `3307/senzhi` 评论表原地迁移，状态为 4 条 `PUBLISHED`、1 条 `OFFLINE`，`unexpected_changes=0`，下一自增值保持 6。Eclipse Tomcat 部署成功。浏览器实测通过游客访问、科普分类、公开详情与片段、非公开帖访问限制，以及普通用户评论、10 秒防刷、点赞取消恢复和刷新回显。

前序社区自动化专项 21 项、独立 MySQL 专项 6 项均通过。第三轮当时尚待公共主从组件接线，第四轮已接入。第三轮浏览器异常写请求的未测范围见 [第三轮联调验收](第三轮联调验收.md)。

## 第二轮实际验收

成员 6 已在 Eclipse、Tomcat 和 MySQL 完成本人列表与草稿软删、帖子审核、举报结案与下架，以及两种重新送审路径的实际验收。退回通知已确认入库，通知页面展示待联调。实测记录和自动化测试边界见 [本轮交付与验收](2026-12-02/帖子审核与个人管理.md)。

第三轮复核确认原本人列表已共用带 CSRF 字段的提审表单。

第二轮完整闭环的接口、成员 3 接线和验收见 [帖子审核与个人管理](2026-12-02/帖子审核与个人管理.md)。

成员6本人在第一轮通过数据库基础测试和新版初始化脚本验证，并在 Eclipse、Tomcat 与 MySQL 上跑通草稿提审竖切。第一轮 SSM 竖切分支为 `feature/M6-community-draft-submit`，当时的 PR 标题为「【成员6】社区交流 第一轮竖切」，两份 SQL 经 `sql/pending` 提交组长评审。

| 文件 | 用途 |
| --- | --- |
| [community_schema.sql](community_schema.sql) | 帖子、评论、点赞、举报及审核历史五张表 |
| [community_init_data.sql](community_init_data.sql) | 10 条虚构演示帖子及配套互动、举报和审核记录 |
| [community_data_dictionary.md](community_data_dictionary.md) | 字段、约束、状态、逻辑引用与删除登记 |
| [2026-12-01/字段字典.md](2026-12-01/字段字典.md) | 按交付日期提交的同版完整副本，原版保留 |
| [community_api.md](community_api.md) | 社区接口、个人管理及公开互动约定 |
| [community_design_review.md](community_design_review.md) | 阶段性检查、实测结果与待组长裁定事项 |
| [Test-CommunityInitialization.ps1](Test-CommunityInitialization.ps1) | Windows PowerShell 5.1 隔离库初始化、数据保护与回滚参考脚本 |

第一轮提交的待合并脚本为 `M6-community.sql` 和 `M6-community-data.sql`，社区五表及种子现已进入公共 `sql/01-schema.sql`、`sql/02-init-data.sql`。社区演示数据初始化在同一事务内按依赖顺序删除可精确识别的五表演示记录，再根据本次实际生成的 ID 重建。预检发现非演示关联、记录被修改、标识冲突或待核实的跨模块引用风险时阻止整批重置。成员6目录内的原始 SQL 作为历史验证版本保留。

新版初始化脚本仅用于初始化部署和课程演示测试。执行时需在应用停写窗口使用新的 `mysql --batch` 连接，禁用 `--force` 和自动重连，成功以客户端正常结束并输出 `COMMITTED` 为准。删除范围、风险及待组长确认事项见 [阶段性评审记录](community_design_review.md#待合并-sql-适配)。

完整系统需重新初始化时，只有在允许清空数据的开发或演示环境，才按团队规定先执行 `sql/00-reset.sql`。该脚本删除固定名称的整个 `senzhi` 库，执行前须确认目标实例。然后依次执行 `sql/01-schema.sql`、`sql/02-init-data.sql`。社区脚本尚未合入公共 SQL 时，再对同一库执行待合并 DDL、待合并数据脚本。已合并的内容只导入一次。`CROSS_MODULE_REVIEW_REQUIRED` 表示保护性跳过，客户端退出码为 0 仍须检查最终结果是否为 `COMMITTED`。需要保留真实业务数据的环境禁止执行清库流程。

`Test-CommunityInitialization.ps1` 针对 Windows PowerShell 5.1 编写，仅供参考，不保证 macOS 或 Linux 兼容性，也不作为跨平台运行项目的依赖。脚本仍严格校验 SQL 字节哈希。已确认新版数据脚本只增加头部注释，执行内容一致，测试哈希基准已同步。下方初始化自动化结果对应原验收版本，本次未重新执行该测试脚本。

## 最终待合并版实测

成员6本人在 MySQL 8.0.46（端口 `3307`）和 Windows PowerShell 5.1 环境验证了新增重置说明前的原验收版数据脚本。完整重置和重复执行均成功，`post`、`post_comment`、`post_like`、`report_record`、`content_review` 的数量保持为 **10、5、6、3、9**，重建后的核心逻辑关联检查均为 0。自动化测试的空库首次初始化、非演示数据保护、异常事务回滚三项均为 `PASS`。详细记录见 [最终待合并版实测](community_design_review.md#最终待合并版实测)。

## 第一轮 SSM 草稿提审

运行依赖现有 Java 8、Tomcat 和 MySQL。演示前先确认服务连接的数据库已安装公共骨架和社区 DDL。独立测试库 `senzhi_community_test` 中的建表结果只覆盖该库，应用若连接 `senzhi`，须由部署方确认 `senzhi` 已安装社区表。课程演示数据由组长批准的待合并版本提供。

以应用部署地址 `http://localhost:8080/senzhi` 为例，端口和上下文以本机部署为准。

1. 打开 `/senzhi/login` 登录，再打开 `/senzhi/community/post/new` 选择分类、填写标题和正文，保存草稿。
2. 保存后跳转到 `/senzhi/community/post/list`。检查新帖子位于本人列表，状态显示「草稿」。
3. 点击该行「提交审核」。列表应显示「待审核」，该行提审入口随即隐藏。页面通过普通 POST 提交，和 JSON 接口共用同一 Service。

保留 `POST /api/post/save` 与 `POST /api/post/{id}/submit`。本轮保存接口支持 JSON 或普通表单的 `category`、`title`、`content` 入参，返回标准 `Result` 和帖子 ID、状态。本轮范围为新建草稿及 `DRAFT → REVIEW`，本人分页由 JSP 页面提供。图片、观察关联、评论、点赞、举报、管理员审核、公开帖重审和批量删除留待后续。

本轮通过现有拦截器确认登录态，并校验作者归属、软删标记及状态。提审成功更新一条帖子后，通过 `BizHistoryService.record` 在同一事务记录 `POST` 从 `DRAFT` 到 `REVIEW` 的变化，以 `USER` 身份执行。社区 Mapper 直接写入仅涉及 `post` 表。本地功能分支已合入 `origin/main` 的 `0444756`，其中包含成员1在 `0695f54` 提供的公共历史实现及配套结构。部署时须确认应用连接的本地 `senzhi` 库已有主干定义的 `biz_history` 表。本轮保留可选注入和服务未就绪时的提审保护，待团队统一公共依赖后可改为必需注入。完整 L2 功能权限、提交后通知及其他模块 Service 待联调。社区接口的业务错误和 JSON 解析错误已在本模块返回 `Result`，意外系统异常等仍走公共处理器，待统一 JSON 错误处理联调。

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

组长第一轮 PR 评审已通过 Java 编译（0 error）、SSM 规范、五表 DDL、演示数据和状态分布。已有构建检查包括 JDK 8、Maven 离线 WAR 打包、两份 JSP 的 Jasper 预编译和 MyBatis Mapper 绑定核对。上述人工运行验收发生于历史服务接入前。跨账号提审、重复提审、非法分类、空白及超长输入、未登录跳转、分页边界和表单输出转义仍待专项验收。

### 提审历史真实数据库验收

成员6本人已完成 `BizHistoryService` 正常提审联调。帖子及对应历史均在真实数据库中核验，时间均为 `2026-12-01 18:46:55`。

- 帖子 `post.id=17`，`author_id=1`，`status=REVIEW`，`update_by=1`。该时间对应 `update_time`。
- 历史 `biz_history.id=1`，`obj_type=POST`，`obj_id=17`，`old_status=DRAFT`，`new_status=REVIEW`，`operator_id=1`，`exec_identity=USER`，`reason=NULL`。该时间对应 `operate_time`。

此前列出的应用层异常场景仍未实测，历史写入失败时的真实数据库事务回滚也尚未实测。

## 原始 SQL 基础测试与导入

成员6在 MySQL 8.0.46（端口 `3307`）的独立测试库 `senzhi_community_test` 中复制公共基础表及账号，原 `senzhi` 库未修改。社区五表建表和初始化均成功，帖子、评论、点赞、举报、审核记录分别为 10、5、6、3、9 条，重跑初始化后数量未增加。重复点赞、非法帖子状态、空白审核意见均被相应约束拒绝，五项核心逻辑关联检查结果均为 0，事务回滚使有效点赞数从 5 降到 4 后恢复为 5。状态、分类和点赞分布见 [阶段性评审记录](community_design_review.md#原始-sql-人工-mysql-基础测试)。

首次导入中文数据出现 `ERROR 1366`，执行 `SET NAMES utf8mb4` 后重新导入成功。后续应在导入前将客户端连接字符集设为 `utf8mb4`，并按公共骨架、骨架账号、社区 DDL、社区初始化的顺序在隔离库执行。

初始化脚本只提供社区五表的静态演示数据，复用骨架的 `superadmin`、`admin01`、`user01` 三个账号，观察和附件留空。通知和公共业务历史通过后续应用层流程验证。

后续公共组件对接按评审稿执行。功能权限通过 `RoleService.hasFunc`，本次提审已接入 `BizHistoryService.record` 同事务记录，通知在提交成功后调用 `NotifyService.push` 的方案待后续联调。操作者与执行身份由服务端确定。状态展示、下拉和分类入参校验使用 `StatusDict`。

待确认事项包括公开帖重审及旧版展示、审核历史粒度、删除及互动权限、举报联动、评论隐藏与审核结果的映射、`demo_key` 的必要性、具体权限码与公共历史对象类型，以及通知类型、接收人和审核事件 ID 去重方案。其他社区业务与跨模块联调均待后续阶段。
