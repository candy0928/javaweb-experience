# file_relation UPSERT与事务重试修复报告

日期：2026-12-02；HEAD仍c596431。本轮仅修改成员2生产代码、测试及文档，所有功能保留未提交、未推送，未创建或修改PR。

## 1. 原子UPSERT

保留本人file_info归属行锁，bind不再先锁不存在的file_relation。MyBatis XML实际语句：

```sql
INSERT INTO file_relation(file_id,biz_type,biz_id,create_by)
VALUES(#{fileId},#{bizType},#{bizId},#{createBy})
ON DUPLICATE KEY UPDATE
  update_by=IF(deleted=1,#{createBy},update_by),
  deleted=IF(deleted=1,0,deleted)
```

唯一键仍为(file_id,biz_type,biz_id)，没有新增DDL。插入不由调用方设置主键；冲突更新部分不修改id、create_by、create_time。有效重复的deleted、update_by均维持原值，因而不会无意义改变审计；deleted=1才恢复并记录当前人。若数据存在非法deleted值，不自动修复为0，后续当前读校验失败并回滚。

UPSERT返回0/1/2均可能成功；不再调用旧的影响行数必须为1检查。执行后通过三元组SELECT ... FOR UPDATE当前读，必须取得非空id及deleted=0，否则失败回滚。避免依赖JDBC getGeneratedKeys对重复更新返回原ID的行为；自增序列允许有空洞，但关联行ID不变。没有使用REPLACE、INSERT IGNORE或已弃用的VALUES(column)更新引用。

unbind不再预先查关联；锁本人文件后按三元组UPDATE deleted=1及update_by，保留EXISTS文件归属保护，影响0/1行均幂等。没有物理删除。listByBiz签名及本人有效文件过滤不变。

## 2. 事务及重试

新增内部组件service.identify.FileRelationTransactions，注入现有transactionManager；没有修改公共Spring XML。绑定/解绑通过它执行事务模板，因此重试循环不位于一个覆盖全部尝试的@Transactional方法内。原上传事务和文件失败补偿保持不变。

- 无实际外层事务：执行完整关联事务，遇到DeadlockLoserDataAccessException或因果/nextException链上的MySQL 1213且SQLState=40001才重试。最多3次尝试、等待20/40ms；每次execute已完成回滚/资源清理才开始下一次新事务。提交阶段抛出的明确死锁亦按完整边界处理。
- 已有实际外层事务：只执行一次REQUIRED参与操作，失败标记外层回滚并原样向外传播；不在rollback-only事务中重试。即使调用方吞掉异常，事务仍不能正常提交。
- 不把1205超时、1062重复键、普通数据库错误、权限参数异常当死锁重试。中断时恢复线程中断标志并终止重试。
- 执行器可在无外层事务的入口接收整个可重放的数据库动作回调，此时会重做整个回调；测试覆盖第一文件成功、第二文件死锁时整批回滚重来。但既有其他成员的@Transactional入口不会自动改造成这种模式。

**当前Service无法安全地自动重试它没有拥有的外层完整业务事务。** 本轮明确保留这一边界，未使用REQUIRES_NEW来私自提交文件关联。其他模块若需自动重试，应由拥有完整业务动作的入口接入；回调中的外部通知/文件流等非数据库副作用也必须可重放或另行处理，不能盲目重复。

## 3. 多文件顺序

使用事务绑定资源记录已请求的文件锁，注册同步回调清理，支持事务挂起/恢复。尚未锁过的fileId须不小于已锁最大值；逆序在获取新文件锁前抛409并回滚。重访已锁的较小文件允许。不同事务的顺序状态独立，提交或回滚后移除。

原单文件方法签名无法提前获知调用方未来的所有fileId，因此没有擅自新增批量公共接口，也不能自动把已经执行的bind(2)、bind(1)重新排序。调用方应先排序；Service守卫统一执行规则。只约束经本Service获取的文件锁，不解决其他模块业务表的反向锁定。

## 4. 修改前后行为

| 行为 | 修改前 | 修改后 |
| --- | --- | --- |
| 新建/重复/恢复绑定 | 先锁读关联，分支INSERT或UPDATE | 原子UPSERT，再当前读ID |
| 返回ID | 新建ID或原ID | 不变，重复/恢复仍为原ID |
| 有效重复审计 | 不更新 | 不变，UPSERT无意义更新被避免 |
| 逻辑解绑 | 查关联再UPDATE | 文件锁后直接条件UPDATE，0/1均幂等 |
| 并发缺失关联 | 先锁缺失记录的间隙风险 | 去掉此预先锁读步骤，但UPSERT/UPDATE仍可能有数据库锁竞争 |
| 死锁 | 直接失败 | 独立完整事务最多3次；外层事务不局部重试 |
| 多文件 | 不限制顺序 | 升序守卫，无序409整事务回滚 |
| 登录/归属/业务对象权限 | 登录及文件归属，业务权限由调用方负责 | 完全保留 |

不宣称零死锁，不修改数据库全局隔离级别、其他表、公共配置或原三个方法签名。

## 5. 测试与真实数据库限制

Java8 mvn clean verify：BUILD SUCCESS，232项，231通过，0失败/错误，1隔离数据库测试跳过。成员2共155项，其中原权限/上传/任务/复核115项，关联原23项保留并适配UPSERT，新增17项重试/并发测试。原先“0影响行数必失败”测试改为“没有有效存储记录才失败”，另补0/1无变化返回值均成功，符合新语义，没有删除权限断言。

并发模型已由全局锁改成每文件独立锁，两个不同文件必须能同时进入UPSERT；回滚只恢复当前事务锁住文件的变化，不覆盖其他文件提交。模拟事务管理器支持参与外层事务及rollback-only，使用Spring真实事务拦截器/模板。覆盖3次上限、失败事务cleanup先于下一次begin、提交失败重开、非死锁不重试、因果和SQL nextException链识别、外层异常/吞异常回滚、全回调重试、逆序拦截、升序及重访、混合并发绑定解绑、不同文件并发。

**本轮没有获批独立MySQL测试库，且明确禁止执行DDL/DML，故未做真实MySQL并发或写入测试。** 模型和XML断言不证明MySQL执行计划、唯一索引锁等待、排序规则、UPSERT真实影响行数或回滚已经验收。

后续经单独授权需在MySQL8.4 RR隔离库验证：UPSERT新建/重复/恢复与审计字段、同文件及不同文件并发、bind/unbind混合、外层批量失败、真实1213/1205/1062识别、两连接锁等待、重试后只有一行且ID正确、无部分提交。不得重跑含DROP的正式schema，不修改全局隔离。

## 6. 文件清单（相对当前HEAD的全部未提交功能）

修改：
- src/main/java/com/bjfu/senzhi/service/identify/IdentifyFileService.java
- src/main/java/com/bjfu/senzhi/service/impl/identify/IdentifyFileServiceImpl.java
- src/main/java/com/bjfu/senzhi/mapper/identify/IdentifyFileMapper.java
- src/main/resources/mybatis/mapper/IdentifyFileMapper.xml
- src/test/java/com/bjfu/senzhi/identify/IdentifyFileServiceTest.java
- 成员2/2026-12-02/成员2跨模块接口交付清单.md

新增（含上轮保留未提交文件）：
- src/main/java/com/bjfu/senzhi/entity/identify/FileRelation.java
- src/main/java/com/bjfu/senzhi/service/identify/FileRelationTransactions.java
- src/test/java/com/bjfu/senzhi/identify/FileRelationMapperTest.java
- src/test/java/com/bjfu/senzhi/identify/FileRelationServiceTest.java
- src/test/java/com/bjfu/senzhi/identify/FileRelationRetryTest.java
- src/test/java/com/bjfu/senzhi/identify/FileRelationTestSupport.java
- 成员2/2026-12-02/file_relation接口与测试报告.md
- 本报告

日志在仓库外本地开发记录/2026-12-01/构建日志/m2-relation-upsert-*；不提交密码、配置、日志、WAR或素材。未部署Tomcat，未提交、推送或更新PR。
