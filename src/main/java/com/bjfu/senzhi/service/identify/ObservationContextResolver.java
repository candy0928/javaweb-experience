package com.bjfu.senzhi.service.identify;
/** 成员8实现：重新校验业务执行权限，从服务端草稿/任务取得上下文。不得直接回显表单orgId。 */
public interface ObservationContextResolver {
 Context resolve(String contextKey,Long currentUser);
 final class Context {
  public final Long operatorId,orgId,speciesId,areaId;
  public Context(Long user,Long org,Long species,Long area){operatorId=user;orgId=org;speciesId=species;areaId=area;}
 }
}
