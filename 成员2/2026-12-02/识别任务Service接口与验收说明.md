# 识别任务和识别结果Service（2026-12-02）

## 审查结论

个人分支feature/M2-identify-upload-vertical-slice已安全merge主干b782f49。音频上传成果、上一阶段任务Service文件完整保留；未修改公共配置或执行DDL。

现有identify_task通过file_id引用本人上传文件；identify_result通过task_id引用任务，score为DECIMAL(5,4)。species_id仅作逻辑关联，不JOIN物种表，名称由成员4Service提供。CurrentUser.id()提供登录人，RoleService.hasFunc()提供IDENTIFY权限，IdentifyFileMapper.findOwned()包含归属及deleted=0过滤。

verification.object_type已正式确认IDENTIFY_RESULT，具体规则及接口见同目录《专家复核Service接口与验收说明.md》，不再作为待确认项。本轮不改表，旧DDL COMMENT由组长后续维护。

成员8真实观察接口：`Long createObservation(Observation input, List<Long> fileIds, Long actorId)`，本轮保持不动。后续转存固定source_type=IDENTIFY、source_id=identify_result.id。

## 成员3可直接注入的接口

包：com.bjfu.senzhi.service.IdentifyTaskService（新增，成员2维护）。

```java
Long createTask(String taskType, String mediaType, Long fileId);
Long saveResult(Long taskId, Long speciesId, BigDecimal confidence, String source);
PageResult<IdentifyTask> pageMine(PageQuery page);
IdentifyTaskDetail detailMine(Long taskId);
void markProcessing(Long taskId);
void markFailed(Long taskId);
```

```java
// 在经LoginInterceptor认证的请求线程中，经Spring注入Service调用。
Long taskId = identifyTaskService.createTask("SOUND_ID", "AUDIO", uploadedFileId);
// 成员3自行产生真实或明确标注的模拟结果；以下knownSpeciesId不是初始化数据。
Long resultId = identifyTaskService.saveResult(taskId, knownSpeciesId,
        new BigDecimal("0.9200"), "SIMULATED");
```

未登录、无请求上下文均401；不得使用new实例替代Spring注入，否则事务代理不生效。不能给异步线程传前端用户ID来绕过CurrentUser；本接口尚未定义后台任务身份传播机制。

- createTask：ANIMAL_ID/PLANT_ID/INDIVIDUAL_MATCH/UAV_COUNT必须IMAGE；SOUND_ID必须AUDIO。文件必须本人有效记录，media_type匹配，图片MIME为image/jpeg或image/png，音频为audio/mpeg或audio/wav。服务端生成39字符任务号和提交人，初始PENDING、call_mode=SIMULATED；不重复上传、不写file_relation、不执行算法。
- saveResult：speciesId可空（未知）或正整数，不查询物种名称/存在性；confidence必填且0到1，HALF_UP保留四位保存至score；source仅SIMULATED/MODEL/EXPERT。EXPERT来源额外要求有效EXPERT角色和VERIFY功能权限，但这不等于专家复核Service或认证/分派流程。
- 当前saveResult仅保存每任务的首个候选（rank_no=1）。PENDING或PROCESSING可保存，完成后SUCCESS；SUCCESS/FAILED终态拒绝重复保存409，不覆盖既有结果。多候选批量写入、重试/幂等请求键、无人机框/计数、个体比对扩展字段不在本轮四参数契约内，后续单独确认，不能假称完整识别业务。
- pageMine复用PageQuery和PageResult，页大小10/20/50/100；极大页码收敛，所有查询包含本人和deleted=0；详情返回task与results，不包含其他用户信息，不联表物种。
- markProcessing：仅PENDING到PROCESSING；markFailed：仅PENDING/PROCESSING且无结果，保存固定脱敏错误说明，终态不可改写。未提供物理删除、重试或越权管理入口。

本轮只有Java Service，没有新增HTTP Controller或页面，也未将saveResult暴露为可由浏览器直接提交species/source的接口。其他模块须经可信Service调用，并自行遵守模拟结果显著标注要求。

## 事务和权限边界

写方法@Transactional(rollbackFor=Exception.class)，只读分页/详情readOnly。操作人全部来自CurrentUser.id()，要求RoleService.hasFunc(actor,"IDENTIFY")。任务与文件均验证本人所有权；不存在/他人任务统一404。代码不接受submitterId、createBy或其他前端操作人字段。

saveResult先SELECT本人有效任务FOR UPDATE，再验证状态与已有结果；PENDING先转PROCESSING，同一事务INSERT identify_result并转SUCCESS。任一步失败必须回滚，防止有结果无终态或有终态无结果。状态UPDATE同样包含owner、deleted及原状态条件，影响行数必须为1。数据库生成创建/更新/开始/结束时间。父任务行锁是并发保存与未来逻辑删除必须共同遵守的锁；本轮尚未真实MySQL验证锁等待和隔离行为。

错误沿用BizException：401登录失效、403权限不足、404不可见对象、409状态冲突/重复保存、415文件格式不支持、422参数无效、500生成主键异常。没有新增公共错误码。

## VerificationService已实现

成员5可注入service.identify.VerificationService，调用listPending(PageQuery)与submit(Long,String,String,Long)。SUCCESS任务下无有效复核记录的结果进入待办，不引入申请或分派；object_type=IDENTIFY_RESULT，object_id=result.id。操作人始终来自登录态并要求VERIFY权限，expertId非空且不匹配时拒绝。详见专家复核说明。

## 验证与验收限制

Java8完整mvn clean verify已BUILD SUCCESS，154项，153通过、0失败/错误、1隔离数据库测试跳过。成员2独立JUnit106项全部通过：原上传66项、任务/Mapper23项、复核/Mapper17项。主干b782f49已修复allFuncs测试替身，成员2未修改其他成员测试。

事务测试使用Mapper替身和模拟事务管理器；不代表真实MySQL锁或回滚验收。本机senzhi仍无任务/结果/复核表，没有执行DDL或真实写入，没有新增任务HTTP页面或部署WAR。后续由组长授权测试库，验收持久化、事务失败和并发防重；不能重跑含DROP的正式schema。

日志在仓库外本地开发记录/2026-12-01/构建日志下，m2-verification-clean-verify.log、m2-verification-junit.log。不提交密码、本地配置、WAR或测试素材。
