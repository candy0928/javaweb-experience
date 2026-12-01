# 社区模块接口设计

组长评审稿。请求参数按下表拟定，登录身份与操作者从会话取得。接口统一返回 `Result<T>`（`code`、`message`、`data`），列表使用 `PageQuery` 与 `PageResult<T>`（`total`、`pageNum`、`pageSize`、`list`）。`pageNum` 从 1 开始，`pageSize` 支持 10、20、50、100，其余纠正为 10。

以下错误码沿用 `Result` 的业务码。成功 0，未登录 401，权限不足 403，目标不存在或公开查询不可见 404，状态冲突 409，参数校验失败 422，系统错误 500。统一 JSON 异常处理由成员1协调。全部功能权限通过 `RoleService.hasFunc` 校验，社区权限码由组长确认。

| 方法与路径 | 请求参数 | `data` | 权限和状态校验 | 失败场景 |
| --- | --- | --- | --- | --- |
| `POST /api/post/save` | 可选 `id`，`category`、`title`、`content`，可选 `observationId`、`fileIds`（数组） | `id`、`status` | 登录作者，新建为草稿，编辑限本人且未软删。已公开帖编辑只更新工作稿 | 403 非作者，404 帖子缺失，409 审核中或编辑冲突，422 字段或关联无效 |
| `POST /api/post/{id}/submit` | 路径 `id` | `id`、`status` | 登录作者，`DRAFT`、`REJECTED`、`PUBLISHED` 或 `OFFLINE` 可转 `REVIEW` | 403 非作者，404 不存在，409 重复提交或状态冲突，422 内容不完整 |
| `GET /api/post/list` | 分页，选填 `category`、`keyword` | 帖子摘要分页，含 `id`、标题、分类、作者展示名、发布时间 | 面向公开内容，过滤软删，按获批版本及裁定后的公开策略筛选 | 401 当前骨架要求登录，422 分类或查询参数无效 |
| `GET /api/post/{id}` | 路径 `id` | 获批的标题、正文、分类及可选观察和图片，附有效点赞数及可见评论 | 面向公开内容，校验获批版本、可见性和软删标记 | 401 当前骨架要求登录，404 不存在或不可见 |
| `POST /api/post/{id}/like` | 路径 `id`，拟议 `liked` 布尔值 | `liked`、`likeCount` | 登录且可互动，帖子可见。点赞创建或恢复原行，取消设为软删 | 403 无互动权限，404 不可见，409 并发状态冲突，422 参数无效 |
| `POST /api/post/{id}/comment` | 路径 `id`，`content` | `id`、`status` | 登录且可互动，帖子可见，评论初始为 `VISIBLE` | 403 无互动权限，404 不可见，409 提交时帖子状态变化，422 内容为空或超长 |
| `POST /api/report/submit` | `bizType`、`bizId`、`reason` | `id`、`status` | 登录且可举报，新建为 `PENDING`，按目标类型校验存在及可举报性 | 403 无举报权限，404 目标不可见，422 类型或原因无效 |
| `GET /api/admin/post/list` | 分页，选填 `status`、`category`、`keyword` | 审核候选分页，含帖子 ID、工作稿摘要及审核状态 | 管理端审核权限，筛选未软删记录，允许查询各合法状态 | 403 无审核权限，422 筛选值无效 |
| `POST /api/admin/post/review` | `postId`、`result`、`opinion`（必填，去除首尾空白后非空） | `id`、`status`、`reviewId` | 管理端审核权限。待审可通过或退回修改，已发布可下架。帖子状态、审核记录和公共业务历史同事务 | 403 无审核权限，404 不存在，409 状态变化或重复操作，422 结果或意见无效 |
| `GET /api/admin/report/list` | 分页，选填 `status`、`bizType` | 举报分页，含目标、原因、处理状态及处理摘要 | 管理端举报处理权限，过滤软删记录，按状态筛选 | 403 无处理权限，422 筛选值无效 |
| `POST /api/admin/report/handle` | `reportId`、`status`（`ACCEPTED` 或 `REJECTED`）、`opinion` | `id`、`status`、`handlerId`、`handleTime` | 管理端举报处理权限，只处理 `PENDING`。是否同时处置被举报内容待评审 | 403 无处理权限，404 不存在，409 已结案或状态冲突，422 结果或意见无效 |

## 公共接口基准 `ea955cb`

以下三个服务位于 `com.bjfu.senzhi.service`，分页类型位于 `com.bjfu.senzhi.dto`。社区复用公共组件，禁止自行实现或修改这些组件。

### RoleService 与登录态

```java
boolean hasRole(Long userId, String roleCode);
boolean hasAnyRole(Long userId, String... roleCodes);
boolean hasFunc(Long userId, String permCode);
Set<String> rolesOf(Long userId);
void grant(Long userId, String roleCode, Long operatorId);
void revoke(Long userId, String roleCode, Long operatorId, String reason);
```

- 功能权限统一用 `hasFunc`，超管的 `*` 覆盖全部权限。角色查询可核实执行身份，`rolesOf` 只返回生效角色，`hasRole` 对空或不存在的用户返回 `false`。
- 操作人取自 `LoginInterceptor.SESSION_USER`（`loginUser`），执行身份由服务端按本次权限校验和有效角色确定。前端只提交业务参数，作者、审核人、举报人、处理人及 `execIdentity` 均由服务端确定。功能权限通过后仍须检查归属、可见性、软删标记和状态。
- 角色授权、撤销由公共模块负责。社区禁止直接读写 `sys_user_role`。授权幂等，用户或角色缺失为 `BizException(404, …)`，授予超管为 403。撤销幂等且原因必填，最后一个有效超管受 409 保护。

### BizHistoryService 与状态流转

```java
void record(String objType, Long objId, String oldStatus, String newStatus,
            String execIdentity, String reason);
void record(String objType, Long objId, String oldStatus, String newStatus);
```

- 主业务更新、该操作产生的 `content_review` 和 `record` 共用同一事务。任一写入失败则整笔回滚。公共实现从登录态取得实际操作人。新建时 `oldStatus=null`，退回、下架等操作须传原因。所有写入 `content_review` 的审核操作（通过、退回、下架）均须提供 `opinion`。Service 层拒绝缺失或去除首尾空白后为空的意见。
- 帖子使用契约已列出的 `POST`。创建草稿及提交审核时记录状态流转，提交阶段没有审核结果。审核通过记录 `REVIEW → PUBLISHED` 和 `PASS`，退回记录 `REVIEW → REJECTED` 和 `REJECT`，下架记录 `PUBLISHED → OFFLINE` 和 `OFFLINE`。下架保留评论及历史。
- 举报新建及结案调用 `record`，结案同时保存处理人、时间和意见。举报和评论的公共历史对象类型由成员1确认。若批准联动处置，在同一事务分别记录各对象的实际流转及对应的审核记录。社区禁止直接写 `biz_history`。

### NotifyService 与提交后通知

```java
boolean push(Long receiverId, String bizType, Long bizId, String title, String content);
PageResult<NotifyRow> page(Long receiverId, String readFlag, PageQuery query);
int unreadCount(Long receiverId);
int markRead(Long receiverId, List<Long> ids);
```

- 主业务事务成功提交后调用 `push`。契约要求公共实现使用 `REQUIRES_NEW`，失败只记 warn，返回 `false` 表示未实际写入，业务结果照常返回。其余方法用于公共通知查询及已读处理，`NotifyRow` 是接口的嵌套类型。社区禁止直接写 `notification`。
- 源码已有 `BIZ_TASK_ASSIGN`、`BIZ_SUPPLEMENT`、`BIZ_REPLY`、`BIZ_REVIEW_RETURN`、`BIZ_EXPERT_AUDIT`。提交、通过、退回、下架和举报处理的通知触发条件、接收人及公共类型待确认，包括退回是否适用 `BIZ_REVIEW_RETURN`（`REVIEW_RETURN`）。
- 幂等键是 `receiverId + bizType + bizId`。同一帖子若始终用 `postId`，同一接收人后续轮次的同类通知会被去重。待评审方案是使用稳定的审核事件 ID，例如该次 `content_review.id`。同一事件的重试复用 ID，各审核轮次使用不同 ID。由成员1确认能否采用事件 ID、与既有通知是否冲突以及详情如何跳转到原帖。业务侧同时校验预期状态和送审版本，避免并发或重试重复生成审核事件。

### StatusDict 与状态输入输出

`com.bjfu.senzhi.util.StatusDict` 的公共静态方法如下。

```java
public static String label(String domain, String value);
public static Map<String, String> options(String domain);
public static boolean isValid(String domain, String value);
public static boolean isUnknown(String domain, String value);
public static int domainCount();
```

参照 `SysUser.getStatusLabel()`，实体状态显示使用 `label`，下拉项使用 `options`。`label` 对空值返回 `-`，遇到未知值返回原值。`options` 保持声明顺序，对未知域返回空映射。状态、分类和审核结果入参用 `isValid` 校验，再按业务状态机和权限校验允许的操作。各域及标签见 [数据字典](community_data_dictionary.md)。

## 待评审补充

- 拟增加 `GET /api/post/mine` 和 `GET /api/post/mine/{id}`，供本人分页查询和查看自己的工作稿、状态、审核意见。管理员审核用的工作稿视图独立校验权限。
- 拟用 `POST /api/post/batchDelete`（待组长确认），接收 `ids[]`，每次最多 100 条。逐项校验登录态、`RoleService.hasFunc`、归属、状态及关联约束，允许部分成功。同一对象的软删与关联状态更新在同一事务中执行，已发布帖子走下架流程。返回 `Result<BatchDeleteResult>`，复用成员3的 `ListUI`，字段和组件事件对接后确定。
- 拟采用 `liked=true/false` 表达目标状态，同一请求重试时返回实际状态及计数。互动角色、举报条件、管理员权限映射和重复举报的处理待组长确认。
- 公开列表和详情的游客访问需组长协调现有拦截器配置。接口实现前需对齐成员1的功能权限与统一 JSON 异常约定、成员2的文件服务、成员8的观察服务。
