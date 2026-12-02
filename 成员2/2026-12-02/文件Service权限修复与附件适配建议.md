# 文件Service权限修复与附件适配建议

日期：2026-12-02；个人分支feature/M2-identify-upload-vertical-slice。基线8100599，已包含主干b782f49。保留上一轮跨模块审查文件，不修改其他成员代码。

## A. 身份边界修复

修复前IdentifyFileServiceImpl.login只检查actorId是否为正数，调用方可传其他用户ID访问其文件。现保留所有public方法签名，在上传、分页、元数据入口执行authenticatedActor；openMine经metadataMine执行同样校验：

1. CurrentUser.id()缺失/非法，或传入actorId为空/非法，抛BizException(401)。
2. 已登录且actorId与登录人不同，抛BizException(403)，在流读取、落盘及Mapper查询前拒绝。
3. 后续操作身份使用验证得到的当前登录人，不以调用参数决定归属。
4. Mapper原有uploader_id/deleted=0过滤完整保留；用本人ID访问他人fileId仍404。

文件Service签名不变，未改公共CurrentUser、RoleService、上传Controller或SQL；无新增系统账号绕过入口。maxImageBytes只返回公共大小常量，没有文件或用户数据，不要求登录。

生产调用排查：当前只有IdentifyFileController注入文件Service，Controller从有效loginUser取actor，兼容本次校验；没有发现成员3、5、8生产代码直接调用。其他模块应经Spring注入并在同一已认证请求上下文中调用，例如upload(CurrentUser.id(),name,mime,stream,size)，不得绑定浏览器userId。后台/异步无请求身份时401，若以后确需系统代操作，应另行明确身份和授权契约，不能传一个ID当作登录。

调用方输入流及openMine输出流仍需自行关闭。上传事务和失败/外层回滚文件补偿不变；原JPG/JPEG/PNG 20MiB、MP3/WAV 10MiB校验、CSRF和UUID均未降低。

## B. 权限回归

新增IdentifyFileIdentityTest共9项：上传冒用403且不读流/落盘；分页冒用403；元数据冒用403；原文件读取冒用403；无请求上下文的四种文件操作401；匿名请求不能靠actor参数登录；合法同身份内部调用可上传/分页/元数据/原件读取；现有Session登录回退可用；用户A以本人身份仍不能读取B的文件（404且列表隔离）。

既有成员2Service/Controller/音频测试现在显式建立认证请求上下文，并在模拟不同用户时先切换真实上下文，再断言原有隔离行为。未修改/删除旧安全断言，没有改其他成员测试。用于身份验证的请求和Mapper仍是测试替身，不宣称真实HTTP部署或MySQL验收。

## C. 全项目构建

Java Temurin1.8.0_504、Maven3.9.11，执行mvn clean verify：BUILD SUCCESS。

- 总数163，通过162，失败0，错误0，跳过1。
- 跳过项：FieldDatabaseTest未指定隔离测试库；未通过删除/修改该测试绕过。
- 成员2共115项，全部通过（原106项+新增9项）。
- target/senzhi.war已生成，未部署Tomcat。
- MySQL Connector/J旧Maven坐标迁移提示仍存在，没有修改pom。

构建日志在仓库外本地开发记录/2026-12-01/构建日志/m2-file-identity-clean-verify.log；密码、本地JDBC、日志、WAR及素材不提交。测试验证身份/真实磁盘/框架与替身行为，不是MySQL真实写入与并发验收。本轮未执行DDL、正式SQL或数据库重建。

## D. file_relation现状

现有字段：id BIGINT AUTO_INCREMENT、file_id、biz_type VARCHAR(30)、biz_id、create_by/create_time、update_by/update_time、deleted。唯一键(file_id,biz_type,biz_id)，业务查询索引(biz_type,biz_id,deleted)，无物理外键，InnoDB/utf8mb4_general_ci。

- 当前没有绑定/解绑Service或Mapper，没有生产file_relation写入。
- 唯一键防止同一三元组重复行，但没有应用层幂等处理；不能声称重复绑定已经幂等成功。
- 唯一键不含deleted，因此解绑后直接INSERT同一组合仍会冲突。可在授权确认后恢复原行deleted=0，但当前没有实现或验证。
- 未有绑定接口，因此不存在已实现的“文件归属+业务对象授权”闭环；上传归属检查不能代替业务对象访问权限。

以下仅建议，未创建接口或代码，待组长与成员8确认：

```java
// 建议归成员2新建FileRelationService，业务类型/返回语义须先签收。
void bindFiles(String bizType, Long bizId, List<Long> fileIds);
void unbindFiles(String bizType, Long bizId, List<Long> fileIds);
```

操作人内部取CurrentUser，不新增前端actorId。参数应校验业务类型白名单、正数bizId、非空正数fileIds并去重；数量上限与成员8现有100个附件约束对齐，仍待正式确认。先验证全部文件本人有效，再由业务对象owner Service/受控授权端口验证对象存在、访问范围及允许编辑状态；不得让前端传canAccess=true，不能由成员2直查/更新observation冒充成员8授权。owner端口未接入时拒绝，不能默认放行。

建议绑定/解绑与调用方业务写入共用REQUIRED事务。有效关联重复绑定幂等；已解绑记录重新绑定时恢复原行并更新审计字段；解绑只置deleted=1，不删file_info或磁盘文件。并发处理需锁/唯一冲突回读并再次授权；这些都是建议，不是本轮已确认或已实现规则。

## E. 成员8适配

当前FieldIntegration定义attach(Observation,List<Long>,Long actorId)、upload(Observation,InputStream,long,String filename,String mediaType,Long actorId)、media及maySaveIdentification等端口，但没有生产适配实现。FieldTaskServiceImpl缺适配时409，未发现直接写file_info/file_relation。当前可以调用成员2上传Service取得fileId，但**不能通过已存在的成员2Service完成观察附件关联**。

具体缺口：

1. FieldIntegration.upload的mediaType是IMAGE/AUDIO；IdentifyFileService.upload的contentType是image/png、audio/mpeg等MIME，不能原样转传。现有成员8原始请求流入口也没有把Content-Type元数据传到该端口；不能伪造MIME跳过双重校验。
2. 成员8uploadMedia前置条件对图片和音频统一使用20MiB，成员2音频上限10MiB。后续适配必须执行成员2最终10/20MiB限制，并协调对外错误状态，不得放宽音频。
3. 建议优先统一multipart上传得到fileId，再由经授权的关联Service绑定；绑定入口尚缺，不能把这个建议说成当前已打通。若保留成员8直传原始流路径，需要owner先确认增加Content-Type传递的方式，不能在本轮自行改其签名。
4. FileRelationService将来只提供文件关联能力，不自动创建species_sample，也不替代FieldIntegration的区域/单位权限部分。成员4样本和成员8业务对象权限仍各由其owner实现。
5. 未来适配中的actorId也须与CurrentUser核对，不能借内部调用绕过本轮修复。maySaveIdentification应经成员2结果/任务授权能力验证sourceId为identify_result.id，不直接查写成员2表。

本轮没有新增关联方法、实现FieldIntegration或修改成员8文件。

## F. Git和交付范围

生产修改仅IdentifyFileService接口注释、IdentifyFileServiceImpl身份守卫；测试修改仅成员2原测试上下文和新增身份测试；文档说明本轮修复与关联建议。上一轮跨模块清单作为8100599审查快照保留，并加本轮状态提示，避免旧风险描述误读为修复后状态。

不修改主干公共类、公共配置、其他成员业务/测试或正式SQL；不执行reset/force push，不合并main。提交/远程SHA及PR状态以本轮最终回报为准。
