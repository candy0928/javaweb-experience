package com.bjfu.senzhi.service.identify;
/** 业务owner提供Spring Bean；按当前对象状态授权，不能只判断角色。 */
public interface BizAccessPolicy {
    boolean supports(String bizType);
    boolean canRead(Long actorId, String bizType, Long bizId);
}
