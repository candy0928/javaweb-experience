package com.bjfu.senzhi.service.identify;
import com.bjfu.senzhi.dto.*;
import com.bjfu.senzhi.dto.identify.*;
/** 操作人统一取CurrentUser；成员8负责观察权限和observation持久化。 */
public interface IndividualService {
 /** 现场创建只接收业务上下文key和用户确认信息，禁止手工编号。 */
 Long createForObservation(String contextKey, ObservationIndividualInput input);
 Long createIndividual(IndividualCreateCommand input);
 IndividualView getIndividual(Long individualId);
 PageResult<IndividualView> listBySpecies(Long speciesId, PageQuery page);
 void updateIndividual(Long individualId, IndividualUpdateCommand input);
 /** 成员8保存观察事务内调用，物种和单位必须明确且与个体一致。 */
 IndividualView validateForObservation(Long individualId, Long speciesId, Long orgId);
}
