# IndividualService现场调用示例

以下为成员8待实现的服务层示意，不是对现有ObservationService的修改，也不是可直接复制编译的完整实现。contextKey的服务端生成、授权、Observation字段适配由成员8负责。

```java
// 成员8的Spring管理Service写方法
@Transactional(rollbackFor = Exception.class)
public Long saveObservedIndividual(String contextKey,
        String name, Long confirmedSpeciesId, String features) {
    ObservationIndividualInput input = new ObservationIndividualInput();
    input.setName(name);
    input.setSpeciesId(confirmedSpeciesId);
    input.setFeatures(features);
    Long individualId = individualService.createForObservation(contextKey, input);
    // 成员8在同一个事务内保存观察，org/species取经授权的服务端上下文。
    // observationMapper.insert(...) 或现有观察保存逻辑由成员8接入。
    // 保存失败必须向外抛异常，不能吞掉并局部提交。
    return individualId; // 实际对外返回观察ID或业务DTO由成员8正式契约确定。
}
```

准确成员2签名：Long createForObservation(String contextKey, ObservationIndividualInput input)。input只有name/speciesId/features，没有orgId、individualCode或操作人。单位码取sys_org.org_code，编号由服务端生成；新现场流程不得改调用旧createIndividual的手工编号入口。旧接口仅兼容历史契约，不能把兼容保留误写为现场仍可手工编号。

调用IndividualService注入Bean，不能new IndividualServiceImpl或自调用代替代理。禁止前端先独立提交个体、再另一次请求保存观察后声称可整体回滚。创建不是业务幂等接口，重放会新建档案，成员8须确认防重复提交策略。

已有个体可调用getIndividual和validateForObservation；后者检查物种及单位一致。成员8当前旧文档提出未知物种可由个体补值，而当前validateForObservation要求speciesId明确非空，属于需对齐的接口差异，不能只写双方均支持。
