# 成员8：9态任务状态机与数据关系

依据：仓库《状态字典》第7节，优先于群记录中的早期六态说明。数据库及界面均使用公共 `StatusDict`。

```mermaid
stateDiagram-v2
    state "草稿 DRAFT" as DRAFT
    state "待分派 UNASSIGNED" as UNASSIGNED
    state "待接收 PUBLISHED" as PUBLISHED
    state "待开始 STARTED" as STARTED
    state "进行中 EXECUTING" as EXECUTING
    state "待验收 SUBMITTED" as SUBMITTED
    state "需补正 CORRECTING" as CORRECTING
    state "已完成 COMPLETED" as COMPLETED
    state "已取消 CANCELLED" as CANCELLED
    [*] --> DRAFT: 创建草稿
    DRAFT --> UNASSIGNED: 管理者发布并冻结计划
    UNASSIGNED --> PUBLISHED: 分派授权执行人
    PUBLISHED --> STARTED: 执行人接收
    PUBLISHED --> UNASSIGNED: 拒收并记录原因
    STARTED --> EXECUTING: 开始执行
    EXECUTING --> SUBMITTED: 全部必到点及材料检查通过
    SUBMITTED --> CORRECTING: 验收退回及具体意见
    CORRECTING --> SUBMITTED: 补正后重新检查并提交
    SUBMITTED --> COMPLETED: 独立管理者复核通过
    DRAFT --> CANCELLED: 取消并记录原因
    UNASSIGNED --> CANCELLED: 取消并记录原因
    PUBLISHED --> CANCELLED: 取消并记录原因
    STARTED --> CANCELLED: 取消并记录原因
    UNASSIGNED --> DRAFT: 无执行记录时重开并增版本
    PUBLISHED --> DRAFT: 无执行记录时重开并增版本
    STARTED --> DRAFT: 无执行记录时重开并增版本
```

观察独立使用 `DRAFT → SUBMITTED → APPROVED`；任务退回时为 `SUBMITTED → CORRECTING → SUBMITTED`。无人机架次为 `PLANNED → FLYING → FINISHED / ABORTED`。两者均不占用任务的9态。

```mermaid
erDiagram
    field_task ||--o{ task_plan_point : "task_id + plan_version"
    field_task ||--o{ task_plan_line : "task_id + plan_version"
    field_task ||--o{ task_flight_log : "task_id + plan_version"
    field_task ||--o{ task_acceptance : "task_id + plan_version"
    field_task ||--o{ observation : "task_id 可空"
    task_plan_point ||--o{ point_check : point_id
    task_plan_point o|--o{ observation : point_id
    task_flight_log o|--o{ observation : flight_id
    work_area ||--o{ field_task : "只读外部关联"
    sys_user ||--o{ field_task : "创建/管理/执行"
    species o|--o{ observation : "species_id 可空"
    observation ||--o{ species_sample : "由成员4的关联服务维护"
```

图中 `work_area / sys_user / species / species_sample` 仅表示逻辑关系，**不由成员8建表或写入**。实际样本多对多关系使用成员4的关联表；成员8不持有另一套附件或样本表。

发布快照保存在 `field_task.plan_snapshot` 的版本数组中，包括区域版本、原始区域边界、任务边界、点位、样线、材料与精度要求。重开复制点位/样线到下一版本，旧行及旧快照保留。已有任何观察、定位或架次时拒绝重开。

任务写入先 `SELECT … FOR UPDATE` 锁父任务；动作另比较 `version`。观察写入遵循“先任务后观察”的锁顺序。验收结论和证据快照、任务状态、观察状态、公共业务历史在同一事务中保存。通知在提交后调用，避免回滚后留下虚假通知。

完成后的修订不改变原任务的COMPLETED状态：管理者另建DRAFT任务，`revision_of`指向原任务，复制计划但不复制执行记录；重新走发布/分派/采集/验收流程。
