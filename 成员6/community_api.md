# 社区模块接口

第二轮最终裁定，基线为 `b782f49`。身份取会话和当前请求。JSON 返回 `Result<T>`，分页使用 `PageQuery` 和 `PageResult<T>`。每页支持 10、20、50、100 条。HTML 写入口使用表单 `csrfToken`，JSON 可使用 `X-CSRF-Token`。所有写接口均使用 POST。

| API | 请求 | 权限、状态及返回 |
| --- | --- | --- |
| `POST /api/post/save` | 可选 `id`，`category/title/content`，支持 JSON 或表单 | `POST`。无 ID 新建为 `DRAFT`，有 ID 仅编辑本人未删除的草稿。返回 `id/status`。 |
| `POST /api/post/{id}/submit` | 路径 ID | `POST`、本人、未删除。`DRAFT/REJECTED/OFFLINE → REVIEW`，只记状态历史。返回 `id/status`。 |
| `POST /api/post/{id}/delete` | 路径 ID | `POST`、本人、未删除且为 `DRAFT`。逻辑删除，保留原有历史，返回成功 Result。 |
| `GET /api/post/list` | `pageNum/pageSize`，可选 `category/keyword` | 登录可读。仅 `PUBLISHED` 且未软删。返回标题、分类、作者展示名、发布时间的分页。 |
| `GET /api/post/{id}` | 路径 ID | 与列表相同的可见性，详情另返回正文。未发布或已软删返回 404。 |
| `POST /api/post/{id}/comment` | 表单参数 `content`，trim 后 1–1000 字符 | 已登录、`POST` 权限及 CSRF。限已发布、未软删帖子。新评论为 `PUBLISHED`；同一账号跨帖共用 10 秒限制，超频返回 429。成功返回 `Result<Void>`。 |
| `POST /api/post/{id}/like` | 表单参数 `liked=true/false` | 已登录、`POST` 权限及 CSRF。限已发布、未软删帖子。重复设置幂等，取消和恢复复用原行。返回 `Result`，数据为 `liked`、`likeCount`。 |
| `POST /api/report/submit` | `bizType=POST/bizId/reason`，支持 JSON 或表单 | 复用 `POST`，限已发布、未软删目标。禁止自举报，返回 403「不能举报自己的帖子」。同一用户对同一目标有未删除的 `PENDING` 举报时返回 409，结案后允许再举报。返回 `id/status`。 |
| `GET /api/admin/post/list` | `status/category/keyword/pageNum/pageSize` | `CONTENT_AUDIT`，默认待审，可筛选其他合法状态。 |
| `POST /api/admin/post/review` | `postId/result/opinion`，支持 JSON 或表单 | `CONTENT_AUDIT`。待审可通过或驳回，已发布可下架。意见必填。返回 `id/status/reviewId`。 |
| `POST /api/admin/post/{id}/resubmit` | 路径 ID | `CONTENT_AUDIT`，仅 `OFFLINE → REVIEW`，写 POST 历史。返回 `id/status`。 |
| `GET /api/admin/report/list` | `status/bizType/pageNum/pageSize` | `CONTENT_AUDIT`，默认 `PENDING`，对象限 `POST`。返回举报分页。 |
| `POST /api/admin/report/handle` | `reportId/status/opinion`，支持 JSON 或表单 | `CONTENT_AUDIT`。仅处理 `PENDING`。成立时原子下架并追加审核和两条业务历史。不成立只结案并写 REPORT 历史。返回举报记录，含 `id/status/handlerId/handleTime`。 |

请求参数或意见不合法返回 422，未登录返回 401，缺权限或 CSRF 返回 403。越权读取他人草稿、目标不存在或公开不可见时返回 404。重复请求、状态不符或条件更新影响行数异常返回 409。所有意见与举报原因必须非空且不超过 500 个有效字符。动作、处理人和时间由服务端决定，前端传入的身份字段不参与业务写入。

## 状态、历史与通知

- 通过为 `REVIEW → PUBLISHED`，写审核结果 `PASS` 和当前发布时间。驳回为 `REVIEW → REJECTED`，写 `REJECT`。管理员主动下架及举报联动下架均为 `PUBLISHED → OFFLINE`，写 `OFFLINE`。
- 作者和管理员均可按各自权限让下架帖进入 `REVIEW`。此操作只记 POST 历史，审核通过后才产生新的 PASS 和公开内容。草稿软删只更新删除标记，草稿状态和历史记录保留。
- 举报创建、结案使用 `BizHistoryService.OBJ_REPORT`。成立时写举报结案、帖子状态、审核记录、REPORT 与 POST 历史，全部处于同一事务。不成立不会生成下架审核记录。
- 举报写操作按帖子行再到举报行的顺序锁定。目标已下架或不可用时，不再允许联动下架并返回 409，保留原举报为待处理。原有不成立路径仍按举报证据裁定。重复下架举报的专门结案方式待组长裁定。
- 审核驳回在事务提交后使用 `NotifyService.BIZ_REVIEW_RETURN` 通知作者。按 `REVIEW_RETURN#帖子ID#R轮次` 调六参数 `push`，轮次取已写入的 REJECT 审核记录数。通知由公共独立事务发送，失败不改变已提交的审核结果。

## 页面

`/community/post/mine`、`/community/post/drafts` 与兼容入口 `/community/post/list` 使用 L2 布局及共用正文。管理端使用 `/admin/community/post/list`、`/admin/community/post/{id}`、`/admin/community/report/list`、`/admin/community/report/{id}`。

游客可以读取 `GET /community/posts` 和 `GET /community/posts/{id}`。带 `fragment=1` 的成功响应仅渲染 `list_fragment.jsp` 或 `detail_fragment.jsp`。两种渲染方式均按未软删的 `PUBLISHED` 过滤。列表保留 `category`、`keyword`、`pageNum`、`pageSize`，详情链接使用独立 URL，列表筛选历史由公共脚本接入后恢复。科普使用 `/community/posts?category=SCIENCE`。

详情评论独立使用 `commentPageNum`、`commentPageSize`，按创建时间、ID 倒序，以 `PUBLISHED AND deleted=0` 统一过滤展示和总数。留言经 JSP 转义。点赞按钮使用服务端返回的状态和计数，发表评论成功后刷新当前详情页并保留评论分页。

分类由 `category_fragment.jsp` 和 `StatusDict.POST_CATEGORY` 提供。当前 L1 内容区依次展示分类与正文，普通链接可直接访问。已对照主从交互规范预留 `data-md-open`、`data-md-back`，公共侧栏、分页局部切换和列表历史恢复待成员 3 交付 `publicAside`、`master-detail.js`、`.sz-master-detail` 后联调。公开 JSON 读取接口继续要求登录。举报表单仅对有 `POST` 权限的非作者展示，提交仍经过登录态、权限及 CSRF 校验。

## 联调状态

本人验收确认草稿软删、审核、举报不成立及重复举报、举报成立下架、作者和管理员重新送审均可走通。下架后公开详情返回 404，退回通知真实入库。按本次验收记录，通知页面展示仍待联调。

主干 `d4d84da` 已包含本人列表的 L2 布局和 CSRF 接线。兼容入口与我的帖子、草稿箱共用表单，Controller 提供会话令牌。第二轮实测范围见 [验收记录](2026-12-02/帖子审核与个人管理.md)。

列表按当页帖子批量查询有效评论与点赞数，详情显示同口径计数。有效点赞为 `deleted=0`。公共提交 `bf21dbb` 已统一评论 DDL、种子与字典为 `PUBLISHED/OFFLINE`，社区真实 MySQL 隔离验收通过。成员 6 已完成本机 `3307/senzhi` 评论状态迁移，并在浏览器验证游客读取、普通用户评论及限频、点赞取消恢复与刷新回显。实际覆盖及待复验的异常请求见 [第三轮联调验收](第三轮联调验收.md)。评论删除、隐藏和举报、帖子批量删除、已发布帖版本编辑、附件及观察关联留待后续。
