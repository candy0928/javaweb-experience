package com.bjfu.senzhi.service.identify;
import com.bjfu.senzhi.dto.*;
import com.bjfu.senzhi.dto.identify.PendingVerification;
/** 成员2的复核入口，成员5通过Spring注入调用；不直接写verification表。 */
public interface VerificationService {
    PageResult<PendingVerification> listPending(PageQuery page);
    /** expertId可为null；非空时必须与登录人一致，持久化身份始终取CurrentUser。返回复核记录ID。 */
    Long submit(Long resultId, String decision, String remark, Long expertId);
}
