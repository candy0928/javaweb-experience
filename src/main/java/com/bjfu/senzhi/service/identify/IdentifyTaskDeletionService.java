package com.bjfu.senzhi.service.identify;
import com.bjfu.senzhi.dto.DeleteResult;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.identify.*;
import com.bjfu.senzhi.service.RoleService;
import com.bjfu.senzhi.util.*;
import org.springframework.beans.factory.annotation.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.*;
import org.springframework.transaction.support.TransactionTemplate;
import java.util.*;
/** 批次不包总事务；每项完整独立事务，异常回滚后才汇总失败。 */
@Service
public class IdentifyTaskDeletionService {
 private final IdentifyTaskMapper tasks; private final IdentifyTaskDeleteMapper deletes;
 private final RoleService roles; private final TransactionTemplate item;
 @Autowired public IdentifyTaskDeletionService(IdentifyTaskMapper tasks,IdentifyTaskDeleteMapper deletes,
        RoleService roles,@Qualifier("transactionManager")PlatformTransactionManager manager){
  this.tasks=tasks;this.deletes=deletes;this.roles=roles;item=new TransactionTemplate(manager);
  item.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
 }
 private Long actor(){Long id=CurrentUser.id();if(id==null||id<1)throw new BizException(401,"请先登录");
  if(!roles.hasFunc(id,"IDENTIFY"))throw new BizException(403,"无识别权限");return id;}
 public DeleteResult deleteMine(List<Long> ids){
  actor();if(ids==null||ids.isEmpty()||ids.size()>100||ids.contains(null))throw new BizException(422,"请选择1至100个有效任务编号");
  return BatchDeleteRunner.run(ids,id->{
   try{return item.execute(status->{
    Long owner=actor();if(id<1)return "任务编号无效";
    // saveResult采用相同父任务锁；先锁任务再检查结果，避免保存结果与删除交错。
    if(tasks.lockOwned(id,owner)==null)return "任务不存在或无权删除";
    if(deletes.deleteEmptyOwned(id,owner)!=1)return "已有有效识别结果或关联记录，不能删除";
    return null;
   });}catch(BizException e){return e.getMessage();}
   catch(RuntimeException e){org.slf4j.LoggerFactory.getLogger(getClass()).warn("识别任务删除失败 id={}",id,e);return "删除失败，请稍后重试";}
  });
 }
}
