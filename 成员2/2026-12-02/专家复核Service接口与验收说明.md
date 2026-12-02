# 结果专家复核Service交付（2026-12-02）

## 同步与DDL核对

origin/main=b782f49已安全merge到个人分支。此前任务/结果10个新增文件先备份至仓库外本地开发记录/2026-12-02/同步备份，再合并，无冲突无覆盖。PR #4仍open/draft且未合并，不重复合并音频PR。主干已修复FieldDatabaseTest的allFuncs替身，成员2未修改该文件。

正式verification字段：id、object_type VARCHAR(20)、object_id、expert_id、conclusion、opinion VARCHAR(1000)、species_id、before_snapshot TEXT、verify_time、create_by/create_time、update_by/update_time、deleted。InnoDB、utf8mb4_general_ci、无物理FK；仅对象/专家普通索引，没有对象唯一约束。正式SQL旧COMMENT仍写IDENTIFY_TASK，但最新状态字典已明确IDENTIFY_RESULT，VARCHAR能容纳，无需改字段或执行DDL。

RoleService.hasFunc(Long,String)、CurrentUser.id()沿用公共实现。StatusDict.VERIFICATION包含CONFIRMED/NEED_SUPPLEMENT/UNCERTAIN；不新增状态。IdentifyTaskService已提供任务创建、事务化结果保存、本人分页/详情及状态管理，所有原成果保留。

## 成员5调用接口

Spring注入 `com.bjfu.senzhi.service.identify.VerificationService`：

```java
PageResult<PendingVerification> listPending(PageQuery page);
Long submit(Long resultId, String decision, String remark, Long expertId);
```

示例：`verificationService.submit(resultId, "CONFIRMED", "已确认", null);`。expertId可省略为null由Service取当前登录人；若非空且不等于当前登录人，403，数据库保存的expert_id/create_by仍只取CurrentUser.id()。必须通过Spring代理调用；不能直接new实现或在未传播认证上下文的后台线程调用。

两入口先校验登录人（401）及hasFunc(actor,"VERIFY")（403）。按正式规则，仅要求VERIFY，不擅自添加额外EXPERT角色、认证状态、申请或分派条件。Service抛BizException(403)，现有GlobalExceptionHandler设置真实HTTP403；测试检查现有异常处理器状态。本轮没有新增HTTP路由或修改成员5页面，未来Controller如自行捕获异常必须保留HTTP状态及CSRF防护。

待办DTO：resultId、taskId、speciesId、taskNo、taskType、mediaType、resultSource、confidence、createTime。没有物种名称、用户密码、文件磁盘路径；物种名由成员4Service提供，不JOIN species。

## 查询和持久化

listPending：identify_result r INNER JOIN identify_task t，r.deleted=0、t.deleted=0、t.status=SUCCESS；NOT EXISTS有效verification，条件object_type=IDENTIFY_RESULT、object_id=r.id、deleted=0。查询所有结果，不按本人或专家分派过滤。任一有效结论均使结果退出待办。计数和分页共用过滤片段，按结果创建时间/id升序，使用PageQuery统一页大小和越界收敛。

submit：校验编号、结论枚举、意见最多1000字符；NEED_SUPPLEMENT必须有非空意见。FOR UPDATE锁定成功任务关联的有效结果，不存在/未成功404；FOR UPDATE当前读检查已有有效结论，重复409。两次锁读与INSERT处于同一@Transactional(rollbackFor=Exception.class)事务中，异常回滚。现有表没有唯一约束，防重依赖所有写入方必须调用本Service；真实MySQL并发尚未验收，不能以替身测试代替锁验证。

写入object_type固定IDENTIFY_RESULT、object_id=result.id，expert_id/create_by来自登录态，conclusion/opinion为校验后的结论意见；CONFIRMED时复制原species_id，其余结论不填写确认物种；before_snapshot保存复核前结果JSON与任务SUCCESS状态，verify_time/create_time/update_time由数据库生成。生成主键或影响行数异常500。复核不修改原identify_result、不改任务状态、不写observation、不调用其他成员表的Mapper。

## 文件与测试

新增VerificationService及Impl、VerificationMapper及XML、Verification实体、PendingVerification DTO、Service和Mapper测试。上一阶段任务/结果文件一同保留交付。只修改成员2文档以更新已确认规则；正式SQL、公共Service/XML与其他成员业务保持不变。

Java8 mvn clean verify：BUILD SUCCESS；154项，153通过、0失败/错误、1跳过（FieldDatabaseTest未指定隔离库）。target/senzhi.war生成。MySQL驱动旧Maven坐标有迁移提示，未修改pom。

成员2独立JUnit：原上传66项+任务23项+复核17项=106项全部通过，0失败/错误、0跳过（以最终独立JUnit日志为准）。复核覆盖VERIFY查询和403映射、SUCCESS/有效记录筛选、已删除对象、正常提交、缺失ID、重复、越权/伪造expertId、意见和枚举、分页、失败回滚及真实XML锁语句。事务管理器和Mapper为替身；不代表真实MySQL持久化/并发验收。

本机senzhi三张任务/结果/复核表未创建，未执行DDL、重建、初始化或真实业务写入；WAR未部署，专家页面未接入。需要组长授权隔离库并建表后，验收两专家并发提交同一结果只能一人成功、回滚不留结论、有效记录排除和只读账号权限。成员5后续调用本Service，不直接写表；声音识别仍属于成员3。

日志位于仓库外本地开发记录/2026-12-01/构建日志：m2-verification-clean-verify.log、m2-verification-junit.log，不提交。密码、本地JDBC、WAR、上传文件均不提交。
