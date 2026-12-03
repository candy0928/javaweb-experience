package com.bjfu.senzhi.service.impl;
import com.bjfu.senzhi.entity.*;
import com.bjfu.senzhi.mapper.FieldMapper;
import com.bjfu.senzhi.service.*;
import com.bjfu.senzhi.service.identify.ObservationContextResolver;
import com.bjfu.senzhi.exception.BizException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import java.util.Arrays;
@Service
public class FieldObservationContextResolver implements ObservationContextResolver {
 @Autowired private FieldMapper db;
 @Autowired private RoleService roles;
 @Autowired private FieldIntegration references;
 public Context resolve(String key,Long actor){
  if(!TransactionSynchronizationManager.isActualTransactionActive())throw new BizException(409,"现场建档必须在观察保存事务中执行");
  if(key==null||!key.matches("OBSERVATION:[1-9][0-9]{0,18}"))throw new BizException(422,"观察上下文无效");
  Long id;try{id=Long.valueOf(key.substring(12));}catch(NumberFormatException e){throw new BizException(422,"观察上下文无效");}
  Observation o=db.getObservation(id);
  if(o==null||actor==null||!actor.equals(o.getUserId())||!Arrays.asList("DRAFT","CORRECTING").contains(o.getStatus()))throw new BizException(403,"无权为该观察建档");
  FieldTask t=o.getTaskId()==null?null:db.lockTask(o.getTaskId());
  if(t==null||!actor.equals(t.getExecutorId())||!Arrays.asList("EXECUTING","CORRECTING").contains(t.getStatus())||!t.getPlanVersion().equals(o.getPlanVersion())||!roles.hasFunc(actor,"TASK_EXEC")||!references.mayExecute(actor,t.getOrgId(),t.getWorkAreaId()))throw new BizException(403,"仅当前任务执行人可现场建档");
  o=db.lockObservation(id);
  if(o==null||!actor.equals(o.getUserId())||!t.getOrgId().equals(o.getOrgId())||!t.getId().equals(o.getTaskId())||!t.getPlanVersion().equals(o.getPlanVersion())||!Arrays.asList("DRAFT","CORRECTING").contains(o.getStatus()))throw new BizException(409,"观察上下文已变化");
  return new Context(actor,t.getOrgId(),o.getSpeciesId(),t.getWorkAreaId());
 }
}
