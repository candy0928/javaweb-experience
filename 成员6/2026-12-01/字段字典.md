# 社区模块数据字典

组长评审稿。主键和用户逻辑引用均使用有符号 `BIGINT`。索引栏列出字段参与的索引，组合顺序见各表索引清单。`—` 表示没有显式默认值或没有索引。

## `post`

保存社区帖子工作稿及当前审核状态。

| 字段 | 类型 | 可空 | 默认值 | 说明 | 索引 |
| --- | --- | --- | --- | --- | --- |
| `id` | `BIGINT` | 否 | 自增 | 自增主键 | PRIMARY、idx_post_status_publish、idx_post_author |
| `author_id` | `BIGINT` | 否 | — | 作者用户 ID | idx_post_author |
| `category` | `VARCHAR(20)` | 否 | — | 帖子分类 | — |
| `title` | `VARCHAR(200)` | 否 | — | 帖子标题 | — |
| `content` | `TEXT` | 否 | — | 帖子正文 | — |
| `status` | `VARCHAR(20)` | 否 | `'DRAFT'` | 帖子状态 | idx_post_status_publish |
| `observation_id` | `BIGINT` | 是 | `NULL` | 关联观察记录 ID | — |
| `publish_time` | `DATETIME` | 是 | `NULL` | 最近批准发布的时间 | idx_post_status_publish |
| `review_opinion` | `VARCHAR(500)` | 是 | `NULL` | 最近审核意见 | — |
| `demo_key` | `VARCHAR(64)` | 是 | `NULL` | 课程演示数据的固定标识，待评审 | uk_post_demo_key |
| `create_by` | `BIGINT` | 是 | `NULL` | 创建人 ID | — |
| `create_time` | `DATETIME` | 否 | `CURRENT_TIMESTAMP` | 创建时间 | — |
| `update_by` | `BIGINT` | 是 | `NULL` | 最后修改人 ID | — |
| `update_time` | `DATETIME` | 是 | `NULL`，更新时取当前时间 | 最后修改时间 | — |
| `deleted` | `TINYINT` | 否 | `0` | 逻辑删除标记，0 正常、1 删除 | idx_post_status_publish、idx_post_author |

- 主键 `id`
- 唯一索引 `uk_post_demo_key(demo_key)`
- 普通索引 `idx_post_status_publish(status, deleted, publish_time, id)`
- 普通索引 `idx_post_author(author_id, deleted, id)`
- CHECK `deleted IN (0, 1)`
- CHECK `ck_post_category` 约束 `category IN ('OBSERVATION_NOTE', 'SCIENCE', 'ASK_ID')`
- CHECK `ck_post_status` 约束 `status IN ('DRAFT', 'REVIEW', 'PUBLISHED', 'REJECTED', 'OFFLINE')`
- CHECK `ck_post_publish_time` 约束 `status NOT IN ('PUBLISHED', 'OFFLINE') OR publish_time IS NOT NULL`

## `post_comment`

保存帖子评论及可见状态。

| 字段 | 类型 | 可空 | 默认值 | 说明 | 索引 |
| --- | --- | --- | --- | --- | --- |
| `id` | `BIGINT` | 否 | 自增 | 自增主键 | PRIMARY、idx_comment_post |
| `post_id` | `BIGINT` | 否 | — | 所属帖子 ID | idx_comment_post |
| `user_id` | `BIGINT` | 否 | — | 评论人用户 ID | — |
| `content` | `VARCHAR(1000)` | 否 | — | 评论正文 | — |
| `status` | `VARCHAR(20)` | 否 | `'VISIBLE'` | 评论状态 | idx_comment_post |
| `create_by` | `BIGINT` | 是 | `NULL` | 创建人 ID | — |
| `create_time` | `DATETIME` | 否 | `CURRENT_TIMESTAMP` | 创建时间 | — |
| `update_by` | `BIGINT` | 是 | `NULL` | 最后修改人 ID | — |
| `update_time` | `DATETIME` | 是 | `NULL`，更新时取当前时间 | 最后修改时间 | — |
| `deleted` | `TINYINT` | 否 | `0` | 逻辑删除标记，0 正常、1 删除 | idx_comment_post |

- 主键 `id`
- 普通索引 `idx_comment_post(post_id, deleted, status, id)`
- CHECK `deleted IN (0, 1)`
- CHECK `ck_post_comment_status` 约束 `status IN ('VISIBLE', 'HIDDEN')`

## `post_like`

保存帖子点赞关系。

| 字段 | 类型 | 可空 | 默认值 | 说明 | 索引 |
| --- | --- | --- | --- | --- | --- |
| `id` | `BIGINT` | 否 | 自增 | 自增主键 | PRIMARY |
| `post_id` | `BIGINT` | 否 | — | 帖子 ID | uk_post_like、idx_like_post_active |
| `user_id` | `BIGINT` | 否 | — | 点赞用户 ID | uk_post_like |
| `create_by` | `BIGINT` | 是 | `NULL` | 创建人 ID | — |
| `create_time` | `DATETIME` | 否 | `CURRENT_TIMESTAMP` | 创建时间 | — |
| `update_by` | `BIGINT` | 是 | `NULL` | 最后修改人 ID | — |
| `update_time` | `DATETIME` | 是 | `NULL`，更新时取当前时间 | 最后修改时间 | — |
| `deleted` | `TINYINT` | 否 | `0` | 逻辑删除标记，0 正常、1 删除 | idx_like_post_active |

- 主键 `id`
- 唯一索引 `uk_post_like(post_id, user_id)`
- 普通索引 `idx_like_post_active(post_id, deleted)`
- CHECK `deleted IN (0, 1)`

## `report_record`

保存举报及处理结果。

| 字段 | 类型 | 可空 | 默认值 | 说明 | 索引 |
| --- | --- | --- | --- | --- | --- |
| `id` | `BIGINT` | 否 | 自增 | 自增主键 | PRIMARY、idx_report_status |
| `biz_type` | `VARCHAR(20)` | 否 | — | 举报对象类型，POST 或 COMMENT | idx_report_target |
| `biz_id` | `BIGINT` | 否 | — | 举报对象 ID | idx_report_target |
| `reporter_id` | `BIGINT` | 否 | — | 举报人用户 ID | — |
| `reason` | `VARCHAR(500)` | 否 | — | 举报原因 | — |
| `status` | `VARCHAR(20)` | 否 | `'PENDING'` | 举报处理状态 | idx_report_status |
| `handler_id` | `BIGINT` | 是 | `NULL` | 处理人用户 ID | — |
| `handle_opinion` | `VARCHAR(500)` | 是 | `NULL` | 处理意见 | — |
| `handle_time` | `DATETIME` | 是 | `NULL` | 处理时间 | — |
| `create_by` | `BIGINT` | 是 | `NULL` | 创建人 ID | — |
| `create_time` | `DATETIME` | 否 | `CURRENT_TIMESTAMP` | 创建时间 | — |
| `update_by` | `BIGINT` | 是 | `NULL` | 最后修改人 ID | — |
| `update_time` | `DATETIME` | 是 | `NULL`，更新时取当前时间 | 最后修改时间 | — |
| `deleted` | `TINYINT` | 否 | `0` | 逻辑删除标记，0 正常、1 删除 | idx_report_status |

- 主键 `id`
- 普通索引 `idx_report_status(status, deleted, id)`
- 普通索引 `idx_report_target(biz_type, biz_id)`
- CHECK `deleted IN (0, 1)`
- CHECK `ck_report_record_target` 约束 `biz_type IN ('POST', 'COMMENT')`
- CHECK `ck_report_record_status` 约束 `status IN ('PENDING', 'ACCEPTED', 'REJECTED')`
- CHECK `ck_report_record_handling` 约束 `(status = 'PENDING' AND handler_id IS NULL AND handle_opinion IS NULL AND handle_time IS NULL) OR (status IN ('ACCEPTED', 'REJECTED') AND handler_id IS NOT NULL AND handle_opinion IS NOT NULL AND CHAR_LENGTH(TRIM(handle_opinion)) > 0 AND handle_time IS NOT NULL)`

## `content_review`

保存内容审核和下架操作历史。

| 字段 | 类型 | 可空 | 默认值 | 说明 | 索引 |
| --- | --- | --- | --- | --- | --- |
| `id` | `BIGINT` | 否 | 自增 | 自增主键 | PRIMARY、idx_review_target |
| `biz_type` | `VARCHAR(20)` | 否 | — | 审核对象类型，POST 或 COMMENT | idx_review_target |
| `biz_id` | `BIGINT` | 否 | — | 审核对象 ID | idx_review_target |
| `operator_id` | `BIGINT` | 否 | — | 审核人用户 ID | — |
| `result` | `VARCHAR(20)` | 否 | — | 审核结果 | — |
| `opinion` | `VARCHAR(500)` | 否 | — | 审核意见，去除首尾空白后须非空 | — |
| `review_time` | `DATETIME` | 否 | `CURRENT_TIMESTAMP` | 审核时间 | idx_review_target |
| `create_by` | `BIGINT` | 是 | `NULL` | 创建人 ID | — |
| `create_time` | `DATETIME` | 否 | `CURRENT_TIMESTAMP` | 创建时间 | — |
| `update_by` | `BIGINT` | 是 | `NULL` | 最后修改人 ID | — |
| `update_time` | `DATETIME` | 是 | `NULL`，更新时取当前时间 | 最后修改时间 | — |
| `deleted` | `TINYINT` | 否 | `0` | 逻辑删除标记，0 正常、1 删除 | — |

- 主键 `id`
- 普通索引 `idx_review_target(biz_type, biz_id, review_time, id)`
- CHECK `deleted IN (0, 1)`
- CHECK `ck_content_review_target` 约束 `biz_type IN ('POST', 'COMMENT')`
- CHECK `ck_content_review_result` 约束 `result IN ('PASS', 'REJECT', 'OFFLINE')`
- CHECK `ck_content_review_opinion` 约束 `CHAR_LENGTH(TRIM(opinion)) > 0`。`opinion` 必填且无默认值。

## 状态与逻辑引用

下表对齐 `ea955cb` 的 `StatusDict`。数据库和接口使用英文值，页面使用字典标签。

| 字段 | 字典域 | 取值及中文标签 |
| --- | --- | --- |
| `post.category` | `POST_CATEGORY` | `OBSERVATION_NOTE` 观察笔记、`SCIENCE` 科普分享、`ASK_ID` 求鉴定 |
| `post.status` | `POST` | `DRAFT` 草稿、`REVIEW` 待审核、`PUBLISHED` 已发布、`REJECTED` 退回修改、`OFFLINE` 已下架 |
| `post_comment.status` | `COMMENT` | `VISIBLE` 正常、`HIDDEN` 已隐藏 |
| `report_record.status` | `REPORT` | `PENDING` 待处理、`ACCEPTED` 成立、`REJECTED` 不成立 |
| `content_review.result` | `REVIEW_RESULT` | `PASS` 通过、`REJECT` 退回、`OFFLINE` 下架 |

参照 `SysUser.getStatusLabel()`，例如帖子状态 getter 返回 `StatusDict.label(StatusDict.POST, status)`。下拉项取自 `StatusDict.options(domain)`，入参经 `StatusDict.isValid(domain, value)` 后再校验业务流转。

- 草稿、退回修改、已发布或已下架的帖子可提交审核，即 `DRAFT → REVIEW`、`REJECTED → REVIEW`、`PUBLISHED → REVIEW`、`OFFLINE → REVIEW`。
- 管理员审核待审帖走 `REVIEW → PUBLISHED` 或 `REVIEW → REJECTED`，对已发布内容执行下架走 `PUBLISHED → OFFLINE`。
- 评论隐藏时使用评论状态 `HIDDEN`。是否用 `content_review.biz_type=COMMENT` 与现有 `REVIEW_RESULT` 的 `OFFLINE` 记录该操作，待组长确认。

| 来源 | 逻辑目标 | 校验 |
| --- | --- | --- |
| 五表的 `create_by`、`update_by` | `sys_user.id` | 非空时须能追溯用户 |
| `post.author_id`、`post_comment.user_id`、`post_like.user_id` | `sys_user.id` | 从会话取得操作者，写入时校验账号 |
| `report_record.reporter_id`、`handler_id`、`content_review.operator_id` | `sys_user.id` | 校验操作者及其权限，待处理时处理人为空 |
| `post_comment.post_id`、`post_like.post_id` | `post.id` | 新增互动须校验帖子可见性与删除标记 |
| `report_record`、`content_review` 的 `biz_type + biz_id` | `POST → post.id`，`COMMENT → post_comment.id` | 按类型分派，处理与审计允许追溯软删记录 |
| `post.observation_id`、拟议已批准快照内的观察 ID | 成员8观察记录 ID | 可空，校验可见范围和关联资格，待对接 |
| 拟议工作稿和已批准快照内的有序图片 ID | 成员2文件 ID | 可无图片，校验类型、归属和访问权限，待对接 |

## Service 层业务校验

- 从登录态取操作人，通过 `RoleService.hasFunc` 校验全部功能权限，并在服务端核实执行身份、对象归属、软删标记和业务状态。校验必填内容、长度、可选关联和状态流转，公开查询只返回获批且按裁定允许公开的版本。
- 编辑提交、审批、下架和举报结案按预期状态更新，结合事务或行锁处理并发。状态更新、该操作产生的 `content_review` 和 `BizHistoryService.record` 同事务。`content_review` 保存社区审核结果与意见，公共历史记录状态流转。通知由 `NotifyService.push` 在提交后发送。
- 所有写入 `content_review` 的审核操作（通过、退回、下架）均须提供 `opinion`，Service 层拒绝缺失或去除首尾空白后为空的意见。
- 点赞依赖 `uk_post_like` 处理并发。取消标为已删除，再点赞恢复同一行。计数只统计有效记录。
- 举报处理校验对象、处理权限及待处理状态。结案记录处理人、时间和意见。结案能否联动下架或隐藏待评审。
- 评论隐藏与逻辑删除分别保留状态和历史。公开详情和列表查询过滤已删除或按策略隐藏的内容。

## 删除登记

| 表 | 物理删 | 可删条件 | 不可删怎么办 | 关联影响 | owner |
| --- | --- | --- | --- | --- | --- |
| post | 禁止 | 本人满足组长确认的条件时软删 | 已发布走下架流程 | 保留评论、点赞、举报与审核记录 | 成员6 |
| post_comment | 建议禁止，待裁定 | 建议逻辑删除，具体权限待裁定 | 管理员可隐藏违规评论，待裁定 | 保留举报和审核历史 | 成员6 |
| post_like | 建议禁止，待裁定 | 取消点赞时设 `deleted=1`，待裁定 | 再次点赞恢复原行 | 只影响有效点赞计数 | 成员6 |
| report_record | 建议禁止，待裁定 | 建议无常规删除入口 | 按举报处理流程结案 | 保留举报处理记录 | 成员6 |
| content_review | 建议禁止，待裁定 | 建议无常规删除入口 | 追加后续审核记录 | 保留审核历史 | 成员6 |

历史记录禁止级联物理删除。DDL 中的 `post.demo_key` 仅用于演示数据重跑，空值允许普通帖子共存。是否合并该列及唯一索引由组长裁定。已批准快照和附件字段的提案见 [阶段性评审记录](community_design_review.md)。
