# individual设计与observation关联审查

> 历史快照说明：下文保留Individual开发前的只读审查结论，不代表当前接口完成状态。Individual Service现已实现；编号手动填写，同单位所有有效成员可修改。当前接口与权限以同目录《Individual跨模块接口交付补充.md》为准，构建结果见《Individual开发与测试记录.md》。observation关联仍待成员8适配；本轮未合并主干、未执行DDL/DML。


交付批次2026-12-03；审查日期2026-12-02。本轮只新增设计/清单及个人待审DDL，不执行DDL/DML，不改其他成员代码/正式SQL，不提交或推送。

## 1. 最新代码与真实环境

origin/main=ce3c4eb，提交说明为12/2合并及46表；个人分支HEAD=ac0d48d保持不动。本轮fetch后直接读取远程Git对象，没有合并或覆盖代码。最新主干未发现individual建表、实体、Mapper或IndividualService重复实现。

已有identify_result.individual_code VARCHAR(50)和IdentifyResult.individualCode，以及INDIVIDUAL_MATCH任务类型，但没有结构化individual.id引用；不能把编号文本或任务类型误当成已存在个体库。

真实本机库仍只有10张系统表；sys_org现有0条单位记录，work_area/species/file_info/individual/observation均不存在。不能根据主干种子中单位1/2、物种30条等声明推断本机已就绪，不能用虚构单位0代替缺失真值。

## 2. 命名与审计对齐

- sys_org主键id，单位名称org_name、ACTIVE/INACTIVE、deleted；主键BIGINT自增。
- work_area主键id、org_id NOT NULL、AREA/ZONE两级node_type、ACTIVE/INACTIVE及deleted。用户要求的individual.area_id映射work_area.id，不是survey_site.id或project_id。
- species主键id、category、audit_status、deleted、maintainer_id，物种归成员4，不JOIN/写其表或硬编码ID白名单。
- 新表采用成员2现有create_by/create_time/update_by/update_time/deleted；日期由数据库默认/ON UPDATE生成。未修改其他成员审计字段不完全一致的旧表。

## 3. 字段字典与约束（审查草案）

| 字段 | 类型 | 可空 | 默认 | 说明 |
| --- | --- | --- | --- | --- |
| id | BIGINT | 否 | AUTO_INCREMENT | PK |
| individual_code | VARCHAR(50) | 否 | 无 | 单位内编号，和现有结果individual_code长度对齐 |
| individual_name | VARCHAR(100) | 是 | NULL | 展示名/别名 |
| species_id | BIGINT | 否 | 无 | 逻辑引用species.id |
| org_id | BIGINT | 否 | 无 | 逻辑引用sys_org.id |
| area_id | BIGINT | 是 | NULL | 逻辑引用work_area.id，区域未知时为空 |
| feature_description | VARCHAR(1000) | 是 | NULL | 人工辨识特征，不引入AI模型/向量服务 |
| remark | VARCHAR(500) | 是 | NULL | 补充说明 |
| create_by | BIGINT | 是 | NULL | 登录人sys_user.id |
| create_time | DATETIME | 否 | CURRENT_TIMESTAMP | 数据库创建时间 |
| update_by | BIGINT | 是 | NULL | 登录更新人 |
| update_time | DATETIME | 否 | CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP | 数据库更新时间 |
| deleted | TINYINT | 否 | 0 | 0正常1逻辑删除 |

主键id；唯一约束(org_id,individual_code)；索引(species_id,deleted)、(area_id,deleted)、(org_id,deleted,create_time,id)。InnoDB/utf8mb4/utf8mb4_general_ci，无物理FK；DDL所有字段有COMMENT。本轮不新增未经确认的个体状态枚举、性别/健康/生死字段或样本表。

### org_id为什么NOT NULL

本草案定义的是**单位个体库**：同一单位内编号唯一，不同单位可使用同一编号。若允许NULL，MySQL唯一索引不能阻止多个(NULL,同编号)，与该约束不一致。因此org_id明确NOT NULL，不用0或随便一个单位绕过。

这意味着个人无单位个体不在本草案范围；若组长希望支持个人库，需要先确认独立的所有权和唯一性模型，不能放开NULL假装已保证唯一。当前sys_org为空，不能立即创建真实个体，须先有真实单位与授权。

唯一键不含deleted，软删除后编号仍保留；不自动新建复用历史编号。utf8mb4_general_ci下大小写等价，不能将IND-001与ind-001视为两个编号。未来Service应校验非空/长度/有效ID/单位权限及区域同单位，数据库NOT NULL本身不校验真实存在或权限；不擅自创建物理FK。

### 删除和历史策略建议

不开放物理删除。已被识别结果或观察引用的个体应保留档案及可授权的历史展示；是否允许逻辑删除及恢复、是否允许改物种/编号/单位，需组长确认。保守建议单位、编号及有引用后的物种不直接改写；避免历史漂移。DDL保留deleted不代表本轮已实现删除/恢复Service。

## 4. observation真实接口与流程

最新主干observation有species_id、org_id、work_area_id、quantity、source_type/source_id、user_id、状态及逻辑删除字段，**没有individual_id**。存在唯一键(source_type,source_id,user_id)。Observation实体也无individualId。

真实接口：Long ObservationService.createObservation(Observation input,List<Long> fileIds,Long actorId)。其实现位于成员8FieldTaskServiceImpl：从入参复制speciesId，经FieldIntegration.speciesExists校验；校验时间、数量、栖息地、描述、位置；任务观察从任务取单位/区域；无任务识别转存校验sourceId可归属，再设置source_type=IDENTIFY。最后插入观察、处理文件关联及历史。

无任务观察当前不会直接复制表单org_id，所以新增个体关联不是只加列就完成；需成员8明确由任务/可访问个体派生所属单位及一致性规则。source_id已有明确含义identify_result.id，不能改存individual.id。

## 5. 两种关联方案

| 项目 | A：observation增加individual_id | B：observation不增加individual_id |
| --- | --- | --- |
| 关系 | 一条观察可选一个个体，一个个体多次观察 | 保持物种级观察，不具备直接结构化个体引用 |
| 表结构 | 成员8新增可空BIGINT逻辑引用及查询索引，旧记录NULL | 无需变更现有observation |
| Entity/接口 | 成员8增加字段及Mapper/请求DTO；可保持现有createObservation签名，由input携带新字段 | 现有接口不变，无法直接传/存稳定的个体ID |
| 权限 | 成员8校验观察权限；成员2Service校验个体访问范围和有效性 | 当前物种/观察权限照旧，不能宣称可按个体查询历史 |
| 数据一致性 | 校验个体与观察species/org一致；区域是否必须相同需确认 | 通过描述写编号仅供展示，不能当逻辑关联 |
| 成本 | 需要成员8和组长确认迁移、回归和旧数据兼容 | 短期成本最低，但缺失个体历史和精确关联 |

**推荐A作为正式个体观察方案，B作为确认前的临时边界。** A保留可空字段支持旧数据；个体级观察建议quantity=1，群体观察不绑单个个体。若一条观察需关联多个个体，则A不足，需要另行评审关系表，当前不设计或创建新表。

A中应由成员8：验证用户能创建/修改观察；调用成员2个体只读校验取得物种/单位；对任务观察核对任务单位，对非任务观察确认是否从已授权个体派生org_id；匹配species_id，决定区域位置规则。不得接受前端伪造的单位/操作者。数据保存由成员8ObservationService及Mapper负责，成员2不直接写observation。

B不能用file_relation代替个体关系，因为那张表是文件业务关联，也不能改source_id语义。现有结果individual_code只是文本，且任务org_id并非总有值，不能可靠地拼接成跨单位个体引用。若B仍要求结构化关联，必须另行明确关系模型和owner，不能本轮暗加表。

## 6. 成员2服务职责设计（未实现）

individual由成员2拥有：创建、查询、修改、有效性/可访问性校验及任何持久化都走未来IndividualService；其他模块不能直接INSERT/UPDATE，也不能通过Mapper绕过。操作人取CurrentUser；单位级权限及管理范围的具体权限码需组长确认，不把IDENTIFY/VERIFY自动解释成全单位管理权限。

建议签名仅用于评审，当前没有这些可调用接口：

- Long create(IndividualCreateCommand input)：不允许input指定操作人，校验物种、单位、区域逻辑引用。
- IndividualView getAccessible(Long individualId)：返回当前用户可见的id/code/speciesId/orgId/areaId等最小投影。
- PageResult<IndividualView> pageAccessible(PageQuery page,Long speciesId,Long areaId)：始终限定授权单位。
- void update(Long individualId,IndividualUpdateCommand input)：只由成员2校验并更新，禁止任意改归属。

若选择A，再确认是否增加专用validateObservationLink端口；不提前修改ObservationService签名。业务观察权限由成员8负责，个体权限由成员2负责，文件权限仍由现有FileService负责，三者不能互相替代。需要同时创建个体和观察时，在owner安排的统一事务中调用各自Service，不能直接跨表写入。

## 7. 等待确认

1. org_id NOT NULL与单位个体库范围是否批准，是否需要个人无单位个体；目前不以NULL/0占位。
2. code删除后是否永不复用、是否可恢复、引用后的物种/单位能否迁移。
3. 创建/修改/查询个体的单位权限码和范围，区域是否允许AREA和ZONE，历史区域变更策略。
4. observation采用A还是B；数量=1、物种/单位一致性、非任务观察org_id派生及未来多对多需求。
5. identify_result现有individual_code是否需要以后补结构化individual_id；本轮不改旧表。
6. 40份最低文件与60条唯一file_id样本的剩余文件来源、授权范围、真实性及介质比例。

## 8. 本轮验证边界

只读审查最新主干的DDL、Service及实际库表清单；生成个人DDL草案和文档。没有执行该DDL、导入样本或创建假记录，没有修改已有接口/业务代码，也没有运行会写数据库的测试。字段字典与SQL静态检查不能当作建表或Service运行验收。
