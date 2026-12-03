package com.bjfu.senzhi.service.identify;
import com.bjfu.senzhi.mapper.identify.IdentifyTaskMapper;
import com.bjfu.senzhi.service.RoleService;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Autowired;
/** 成员2只授权自己的识别任务，不查询其他模块对象。 */
@Component
public class IdentifyTaskAccessPolicy implements BizAccessPolicy {
 private final IdentifyTaskMapper tasks; private final RoleService roles;
 @Autowired public IdentifyTaskAccessPolicy(IdentifyTaskMapper tasks,RoleService roles){this.tasks=tasks;this.roles=roles;}
 public boolean supports(String type){return "IDENTIFY_TASK".equals(type);}
 public boolean canRead(Long actor,String type,Long id){return supports(type)&&roles.hasFunc(actor,"IDENTIFY")&&tasks.findOwned(id,actor)!=null;}
}
