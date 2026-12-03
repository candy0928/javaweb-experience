# Individual开发与测试记录

新增生产文件8个：Individual；IndividualCreateCommand、IndividualUpdateCommand、IndividualView；IndividualMapper及XML；IndividualService及实现。新增测试2个，接口补充及本记录2份。原有DDL设计文件保持不变。

独立测试25项（Service24、Mapper1）全通过，无失败/错误/跳过。首次编译误用了项目未安装的spring-test；已仅修改新增测试，复用现有请求替身与Java反射，不修改pom和其他成员测试。

覆盖正常创建、重复编号（含大小写和已删除编号）、无效物种/单位/区域、无物种适配时拒绝、空单位、未登录、跨单位读取/修改、同单位非创建人修改拒绝、创建人基础修改、无变化更新、逻辑删除过滤、成员撤销、按物种分页、观察物种/单位一致性、DTO无操作者字段、创建失败及外层事务回滚。

Mapper测试真实MyBatis XML解析与BoundSql参数检查；Service使用Mapper替身及Spring事务代理。没有执行MySQL DDL/DML，不能代替MySQL唯一索引、排序规则、并发锁、真实回滚或观察联调验收。没有删除API，删除测试指预置deleted记录的过滤。

全项目Java8 clean verify结果待本轮结束追加。既有MySQL驱动坐标迁移及FieldController unchecked警告保留，不修改公共配置或其他成员代码。

## 最终构建结果

Java8执行mvn clean verify：BUILD SUCCESS。全项目261项，260通过、失败0、错误0、跳过1。成员2包内合计184项，失败0、错误0、跳过0；本轮Individual新增25项全通过。target/senzhi.war成功生成。FieldDatabaseTest未提供独立测试库，按既有机制跳过。未执行任何真实数据库验收。

原有4份未提交交付文件与备份SHA-256一致；生产/公共已跟踪文件无改动。旧跨模块清单保留，本轮接口详见Individual跨模块接口交付补充.md。未合并主干、未提交、未推送、未部署。

## 交付前最终修正（2026-12-02）

以上为上一轮历史结果；本节和接口补充中的最终规则取代上一轮“仅创建人可修改”和“手工编号待确认”的描述。用户现已明确：本单位所有有效成员均可修改；编号用户手工填写，不自动生成。

本轮修改6文件：IndividualServiceImpl.java、IndividualMapper.xml、IndividualServiceTest.java、IndividualMapperTest.java、本记录、Individual跨模块接口交付补充.md。未修改DDL、其他成员代码、公共配置或既有成员2上传/识别/复核/file_relation实现。所有16份未跟踪文件已先备份并校验哈希。

Service锁定现有档案，从档案orgId检查有效单位成员。SQL移除创建人限制，保留有效成员/单位/用户/deleted约束，update_by绑定登录人，update_time由数据库生成，create_by/create_time及org/species/code不可改。无变化更新保持幂等，不刷新审计时间。

新增测试验证：同单位其他成员修改并保留创建信息、外单位用户即使是档案原创建人也不可修改、撤销成员资格后拒绝修改、Service锁定后再次检查成员关系、写入时权限变化拒绝及UpdateCommand不能传单位/操作人/审计字段。SQL绑定测试确认不再按创建人授权且审计由服务端生成。该权限变化测试使用替身，不表示验证了MySQL RR隔离级别下的成员变更并发可见性。

主干兼容性：origin/main仍ce3c4eb，HEAD仍ac0d48d，CurrentUser和RoleService无差异；主干新增物种/保护等级等字典，与个体无新增状态要求。有效成员条件与FieldReferenceMapper一致，APPROVED物种校验复用speciesExists。尚无独立成员4SpeciesService；现有主干提供FieldReferenceIntegration适配，个人分支未合并因此物种依赖仍可能503。主干只新增FieldIntegration默认方法及Media可用性字段，speciesExists签名未变，源代码调用兼容；未构建已合并主干版本，不能声称完成合并后构建。

DDL静态核对13字段COMMENT、唯一索引、InnoDB/utf8mb4_general_ci、审计和deleted、无物理外键全部通过，文件保持不变；未执行DDL/DML。成员8当前DDL/实体仍无individual_id；需成员8适配并确认观察org来源和同事务调用。

本轮clean verify结果待追加。

### 本轮最终构建与差异确认

Java8 mvn clean verify：BUILD SUCCESS，全项目266项、通过265、失败0、错误0、跳过1；成员2共189项全部通过，其中Individual30项全部通过。FieldDatabaseTest因未指定独立库按原机制跳过；没有真实MySQL写入/并发或观察页面验收。WAR已生成且保持Git忽略。

逐文件对照本轮备份确认只有上述6份文件变化，其余10份个人未提交交付文件哈希一致，已跟踪业务代码和公共文件无修改。没有提交/推送/合并/部署/执行DDL或DML。

## 正式本地交付整理（2026-12-02）

提交前再次使用Java8 1.8.0_504执行mvn clean verify，BUILD SUCCESS；266项、265通过、失败0、错误0、跳过1。成员2共189项全部通过，Individual30项全部通过。WAR已生成且不纳入Git。独立数据库测试未启用，无真实MySQL/观察页面验收。

file_relation UPSERT及事务重试已在ac0d48d提交，不存在未提交同类修改；图片/音频上传、任务与结果及Verification Service均保留已有提交。本次新增交付16个文件（DDL1、生产Java7、Mapper XML1、测试Java2、文档5），只做本地commit，不push、不合并、不创建PR。两份早期审查材料已明确标记历史快照并指向最新接口说明。
