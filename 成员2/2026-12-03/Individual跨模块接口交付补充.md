# Individual跨模块接口交付补充

实际开发日期2026-12-02，沿用12-03交付批次。本文件补充此前跨模块接口清单中的Individual接口设计，不覆盖历史文件。当前已实现Entity/DTO/Mapper/Service，无独立页面、后台、批量编号或观察业务实现。

## Service契约

位置：com.bjfu.senzhi.service.identify.IndividualService。

```java
Long createIndividual(IndividualCreateCommand input);
IndividualView getIndividual(Long individualId);
PageResult<IndividualView> listBySpecies(Long speciesId, PageQuery page);
void updateIndividual(Long individualId, IndividualUpdateCommand input);
IndividualView validateForObservation(Long individualId, Long speciesId, Long orgId);
```

创建参数：speciesId、orgId、individualCode必填；areaId、individualName、featureDescription、remark可空。DTO不含actorId/createBy/updateBy/deleted/审计时间；创建人只取CurrentUser。返回数据库主键individualId。

个体编号（已确认）：由用户在观察页面手动填写，不自动生成。接口只接受显式填写的非空编号，trim并校验最大50字符和控制字符，利用UNIQUE(org_id,individual_code)最终防重。不随机、不固定、不用MAX+1。该规则已确认，不再列为待确认事项。冲突包括已逻辑删除档案，返回409；general_ci下大小写等价。

修改参数仅areaId、individualName、featureDescription、remark，完整替换，null表示清空；不修改物种、单位、编号。同一单位的所有有效成员均可修改，不再限制创建人。Service从锁定档案取得orgId并校验有效成员，SQL再次校验档案单位、成员、用户和逻辑删除状态；UpdateCommand不接受orgId或操作人作为授权依据。创建人及创建时间保持原值，update_by取CurrentUser，update_time由数据库CURRENT_TIMESTAMP生成。

查询仅返回未删除且当前用户仍有有效单位成员关系的个体，按speciesId分页，无跨单位/超管自动豁免。没有个体删除或恢复接口；本轮只落实逻辑删除字段和查询过滤，不额外增加功能。

## 关联校验和依赖

org_id NOT NULL且必须真实存在、ACTIVE、deleted=0；调用人必须是ENABLED且未删除的用户，sys_org_member有效、ACTIVE。拒绝NULL/0或无成员关系的单位。

areaId可空；提供时须为同单位、ACTIVE、未删除work_area。当前接受AREA/ZONE，是否只允许AREA仍待确认；不替代成员8观察/项目/作业区执行权限。

有效物种复用既有FieldIntegration.speciesExists；不JOIN species、不复制物种Service。最新主干FieldReferenceIntegration验证deleted=0且audit_status=APPROVED。旧分支尚无该生产适配，Optional依赖缺失时相关操作返回503，不能默认放行。getIndividual读取已有单位档案不依赖物种适配；create/list/update/关联校验需要该适配。

异常均BizException：401未登录，403无成员/修改权限，404个体不可访问或已删除，422无效字段或关联不一致，409编号冲突/并发状态变化，503物种适配未就绪。

## 成员8调用流程

已有个体：ObservationService写事务内调用validateForObservation(individualId, speciesId, resolvedOrgId)，通过后由成员8保存observation.individual_id。校验方法检查有效个体访问权限及物种/单位精确一致，避免猕猴观察关联红隼个体。

新个体：在同一个观察写事务内先createIndividual，再validateForObservation，再保存观察。成员2方法REQUIRED参与外层事务，观察写入失败时个体创建一并回滚。两次独立HTTP请求不是同一事务，可能留下未引用档案，不得声称自动补偿回滚。

成员8负责观察页面、选择/创建入口、观察权限和individual_id持久化；成员2只写individual。当前最新ObservationService仍为createObservation(Observation input,List<Long> fileIds,Long actorId)，其DDL/实体还无individual_id；本轮未改，真实联调尚不能完成。非任务观察的orgId来源仍需成员8适配，不能直接相信前端值。source_type=IDENTIFY时source_id继续保存identify_result.id。

文件权限独立：附件仍须既有IdentifyFileService登录/文件本人归属校验。单位个体可见不意味着可读其他人的私有文件；本轮未新增附件bizType或自动关联附件。

其他模块只能调用成员2Service，不得直接INSERT/UPDATE individual。成员4继续拥有物种数据，成员2不重复物种查询能力。

## 事务与交付边界

create/update/validate为REQUIRED，rollbackFor=Exception；get/list只读。update先行锁，再用Service与SQL有效单位成员/deleted条件防越权；无变化不无意义更新。validate锁定个体行，只有参与成员8同一写事务才能覆盖其观察写入；单独调用返回后锁释放。

DDL继续使用M2-individual.sql的13字段设计，不执行；BIGINT自增、单位编号唯一、逻辑关联、审计/逻辑删除、InnoDB/utf8mb4_general_ci均保留。未改正式SQL及其他成员代码。

fetch已完成，origin/main=ce3c4eb，HEAD仍ac0d48d。本轮按用户要求只检查差异，不执行合并，未执行merge/commit/push。此前4份未提交文件已备份并校验SHA-256，旧上传/文件关联/事务重试实现未改动。

仍待联调确认：成员8 individual_id的DDL/Entity/Mapper适配、观察单位来源、同一外层事务调用及AREA/ZONE接纳范围。手工编号和本单位有效成员均可修改已确认，不再列为待确认。主干未合并，物种适配生产可用性和真实MySQL验收仍未完成。
