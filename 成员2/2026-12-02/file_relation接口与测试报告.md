# file_relation接口与测试报告

日期：2026-12-02。基于用户已确认方案实施，暂不提交、推送或创建PR。

## 接口与返回

复用com.bjfu.senzhi.service.identify.IdentifyFileService：

```java
Long bind(Long fileId, String bizType, Long bizId, Long operatorId);
void unbind(Long fileId, String bizType, Long bizId, Long operatorId);
List<FileView> listByBiz(String bizType, Long bizId);
```

bind返回file_relation.id，重复绑定与恢复绑定均为同一ID。unbind不存在/已解绑时幂等；但文件仍需本人有效。listByBiz只返回当前用户自己的有效关联和未删除文件，不放宽PUBLIC、AUTH或业务对象可见范围。返回List不是分页，当前不设隐式截断；大量附件分页需要后续另行扩展，不改变本轮契约。

bizType去首尾空格后非空、最多30字符；fileId、bizId正数。对业务对象的查看/修改权限完全由调用方负责，不调用其他成员Service、不写其他业务表。operatorId只能与CurrentUser.id()一致；未登录401、冒用403、文件不存在/他人/已删404、参数无效422、保存异常500或底层异常。

## 表结构与并发

复用file_relation现有BIGINT自增主键、(file_id,biz_type,biz_id)唯一索引及deleted=0/1。未修改或执行任何SQL脚本。

写操作由成员2内部FileRelationTransactions使用现有事务管理器执行REQUIRED事务。锁定本人有效file_info后，bind直接UPSERT；再FOR UPDATE当前读已经存在的关联，以有效状态和ID判断成功。不再对缺失关联先锁读，也不再要求影响行数等于1。主键和创建字段保留；有效重复不改审计，deleted=1时才更新操作人并恢复0。unbind直接条件UPDATE，0/1行均成功。

无外层事务时，死锁最多3次，每次事务执行及清理结束后才重开；已存在外层事务只参加一次，向外传播异常并标记回滚，不局部重试。多文件新锁须升序，逆序409使外层回滚；调用方必须先排序，单文件API不能自动重排未来调用。更多设计与SQL见《file_relation UPSERT与事务重试修复报告.md》。

## 新增与修改文件

新增：
- src/main/java/com/bjfu/senzhi/entity/identify/FileRelation.java
- src/test/java/com/bjfu/senzhi/identify/FileRelationServiceTest.java
- src/test/java/com/bjfu/senzhi/identify/FileRelationMapperTest.java
- 本报告

修改：
- src/main/java/com/bjfu/senzhi/service/identify/IdentifyFileService.java
- src/main/java/com/bjfu/senzhi/service/impl/identify/IdentifyFileServiceImpl.java
- src/main/java/com/bjfu/senzhi/mapper/identify/IdentifyFileMapper.java
- src/main/resources/mybatis/mapper/IdentifyFileMapper.xml
- src/test/java/com/bjfu/senzhi/identify/IdentifyFileServiceTest.java（扩展旧测试替身，未使用的新关联操作显式拒绝，不默认放行）
- 成员2/2026-12-02/成员2跨模块接口交付清单.md

Service/Mapper均扩展既有文件体系，没有第二套文件Service或新Spring配置，没有关联HTTP入口。

## 测试结果

最终Java8 mvn clean verify：BUILD SUCCESS；232项，231通过、失败0、错误0、跳过1，WAR生成。跳过FieldDatabaseTest隔离库测试，未改其他成员测试。

成员2测试155项全部通过；关联40项中，Service21项覆盖所要求权限、幂等、删除、查询、事务场景，并增加并发绑定、并发恢复、并发解绑三个模型测试。另17项覆盖每文件独立并发、混合绑定解绑、完整回调重试、外层失败/被吞异常回滚、升序/逆序守卫和死锁分类。Mapper2项解析真实XML，验证owner/deleted和锁语句及现有唯一索引定义。原图片20MiB、音频10MiB及任务/复核测试继续通过。

真实MySQL无写入/DDL验收：每文件独立内存锁与支持外层参与的模拟事务管理器不能证明数据库锁等待、隔离或真实回滚。本轮只生成WAR，不部署Tomcat。后续经授权的真实测试应以两连接验证相同fileId并发重复绑定只保留一行、恢复返回原ID、解绑只改一次、事务失败后没有残留；不能用重置主库的方法准备测试。

## 同步及未完成事项

同步最新origin/main=aac3ecd，产生merge提交c596431，无冲突，个人旧提交和本地配置完整保留。新功能差异保留未提交、未推送，等待人工审查；没有创建或修改PR。

成员8/5/3尚需接入关联方法并自行验证业务对象授权；成员8FieldIntegration生产适配、媒体MIME传递和成员4样本仍未完成，不能称观察附件业务已闭环。数据库实测与部署均未执行。
