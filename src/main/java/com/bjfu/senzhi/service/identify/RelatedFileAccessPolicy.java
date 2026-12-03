package com.bjfu.senzhi.service.identify;
/** 由业务owner实现并注册Spring Bean。authorize必须按当前身份校验具体对象/文件，不仅判断角色。
 * 返回该业务附件合法提交者ID；拒绝抛403。禁止把此策略或返回值作为前端参数传给读取入口。 */
public interface RelatedFileAccessPolicy {
 boolean supports(String bizType);
 Long authorize(String bizType,Long bizId,Long fileId,Long currentUser);
}
