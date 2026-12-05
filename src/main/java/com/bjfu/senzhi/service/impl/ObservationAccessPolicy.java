package com.bjfu.senzhi.service.impl;
import com.bjfu.senzhi.entity.*;
import com.bjfu.senzhi.mapper.FieldMapper;
import com.bjfu.senzhi.service.*;
import com.bjfu.senzhi.service.identify.BizAccessPolicy;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
/** OBSERVATION附件独立授权；PUBLIC不授予附件访问权。 */
@Service
public class ObservationAccessPolicy implements BizAccessPolicy {
 @Autowired private FieldMapper db;
 @Autowired private RoleService roles;
 @Autowired private UserService users;
 @Autowired private FieldIntegration references;
 public boolean supports(String type){return "OBSERVATION".equals(type);}
 public boolean canRead(Long actor,String type,Long id){
  if(!supports(type)||actor==null||actor<1||id==null||id<1)return false;
  SysUser user=users.getById(actor);
  if(user==null||!"ENABLED".equals(user.getStatus()))return false;
  Observation o=db.getObservation(id);if(o==null)return false;
  if(actor.equals(o.getUserId())||roles.hasRole(actor,"ADMIN")||roles.hasRole(actor,"SUPER_ADMIN"))return true;
  FieldTask t=o.getTaskId()==null?null:db.getFieldTask(o.getTaskId());
  return t!=null&&((actor.equals(t.getExecutorId())&&references.mayExecute(actor,t.getOrgId(),t.getWorkAreaId()))||(t.getOrgId()!=null&&references.managedOrganizations(actor).contains(t.getOrgId())));
 }
}
