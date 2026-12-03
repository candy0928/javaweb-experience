package com.bjfu.senzhi.service.identify;
import com.bjfu.senzhi.dto.identify.ObservationIndividualInput;
import com.bjfu.senzhi.entity.identify.Individual;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.identify.*;
import com.bjfu.senzhi.service.*;
import com.bjfu.senzhi.util.CurrentUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.dao.DuplicateKeyException;
import java.math.BigInteger;
/** 内部事务组件；由IndividualService的Spring代理入口调用。 */
@Service
public class ObservationIndividualCreation {
 private final IndividualMapper db; private final ObservationIndividualMapper numbers; private final RoleService roles;
 @Autowired(required=false) private ObservationContextResolver contexts;
 @Autowired(required=false) private FieldIntegration references;
 @Autowired public ObservationIndividualCreation(IndividualMapper d,ObservationIndividualMapper n,RoleService r){db=d;numbers=n;roles=r;}
 private BizException fail(int code,String s){return new BizException(code,s);}
 private String text(String v,int max){String s=v==null?"":v.trim();if(s.length()>max||s.chars().anyMatch(Character::isISOControl))throw fail(422,"个体信息不合法");return s;}
 @Transactional(propagation=Propagation.REQUIRED,rollbackFor=Exception.class)
 public Long create(String key,ObservationIndividualInput input){
  Long user=CurrentUser.id();if(user==null||user<1)throw fail(401,"请先登录");
  if(!roles.hasFunc(user,"TASK_EXEC"))throw fail(403,"没有现场执行权限");
  if(input==null||key==null||key.trim().isEmpty()||key.length()>200)throw fail(422,"观察上下文或个体信息不合法");
  if(contexts==null)throw fail(503,"观察上下文授权适配尚未就绪");
  ObservationContextResolver.Context c=contexts.resolve(key,user);
  if(c==null||!user.equals(c.operatorId))throw fail(403,"观察上下文无权访问");
  if(c.orgId==null||c.orgId<1)throw fail(422,"观察上下文缺少单位");
  if(db.member(c.orgId,user)<1)throw fail(403,"不是该单位有效成员");
  if(input.getSpeciesId()==null||input.getSpeciesId()<1||!input.getSpeciesId().equals(c.speciesId))throw fail(422,"确认物种与观察物种不一致");
  if(references==null)throw fail(503,"有效物种服务尚未就绪");
  if(!references.speciesExists(c.speciesId))throw fail(422,"物种无效");
  if(c.areaId!=null&&(c.areaId<1||!references.mayExecute(user,c.orgId,c.areaId)))throw fail(422,"观察作业区无效");
  String name=text(input.getName(),100),features=text(input.getFeatures(),1000);
  if(name.isEmpty())throw fail(422,"请填写个体名称");
  String orgCode=numbers.lockOrganizationCode(c.orgId);
  if(orgCode==null||orgCode.trim().isEmpty()||!orgCode.equals(orgCode.trim())||orgCode.chars().anyMatch(Character::isISOControl))throw fail(422,"单位缺少合法单位编号，请联系管理者");
  // 单位锁一直持有到外层结束；重新检查成员，不用前端orgId。
  if(db.member(c.orgId,user)<1)throw fail(403,"单位成员资格已变化");
  String prefix=orgCode+"-IND-";BigInteger max=BigInteger.ZERO;
  for(String old:numbers.lockCodes(c.orgId)){
   if(old!=null&&old.regionMatches(true,0,prefix,0,prefix.length())){
    String suffix=old.substring(prefix.length());if(suffix.matches("[0-9]+"))max=max.max(new BigInteger(suffix));
   }
  }
  String code=prefix+max.add(BigInteger.ONE);if(code.length()>50)throw fail(422,"单位编号或个体序号过长");
  Individual row=new Individual();row.setOrgId(c.orgId);row.setSpeciesId(c.speciesId);row.setAreaId(c.areaId);
  row.setIndividualCode(code);row.setIndividualName(name);row.setFeatureDescription(features);row.setCreateBy(user);
  try{if(db.insert(row)!=1||row.getId()==null)throw fail(500,"个体保存失败");}
  catch(DuplicateKeyException duplicate){throw fail(409,"个体编号冲突，请整体回滚后重试");}
  return row.getId();
 }
}
