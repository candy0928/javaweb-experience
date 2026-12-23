package com.bjfu.senzhi.service.impl.identify;

import com.bjfu.senzhi.service.*;
import com.bjfu.senzhi.mapper.identify.*;
import com.bjfu.senzhi.entity.identify.*;
import com.bjfu.senzhi.dto.*;
import com.bjfu.senzhi.dto.identify.IdentifyTaskDetail;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.util.*;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import java.math.*;
import java.util.*;

@Service
public class IdentifyTaskServiceImpl implements IdentifyTaskService {
    private final IdentifyTaskMapper tasks;
    private final IdentifyFileMapper files;
    private final RoleService roles;
    @Autowired public IdentifyTaskServiceImpl(IdentifyTaskMapper tasks, IdentifyFileMapper files, RoleService roles) {
        this.tasks=tasks;this.files=files;this.roles=roles;
    }
    private Long actor() {
        Long id=CurrentUser.id();
        if(id==null||id<1)throw new BizException(401,"请先登录");
        if(!roles.hasFunc(id,"IDENTIFY"))throw new BizException(403,"无识别权限");
        return id;
    }
    private void id(Long id) { if(id==null||id<1)throw new BizException(422,"无效的编号"); }
    private IdentifyTask owned(Long taskId,Long actor,boolean lock) {
        id(taskId);IdentifyTask t=lock?tasks.lockOwned(taskId,actor):tasks.findOwned(taskId,actor);
        if(t==null)throw new BizException(404,"任务不存在或无权访问");return t;
    }
    private void one(int rows) { if(rows!=1)throw new BizException(409,"任务状态已变化，请刷新后重试"); }
    @Override @Transactional(rollbackFor=Exception.class)
    public Long createTask(String taskType,String mediaType,Long fileId) {
        Long actor=actor();id(fileId);
        if(!StatusDict.isValid(StatusDict.IDENTIFY_TYPE,taskType))throw new BizException(422,"识别任务类型无效");
        String expected="SOUND_ID".equals(taskType)?"AUDIO":"IMAGE";
        if(!expected.equals(mediaType))throw new BizException(422,"任务类型与文件介质不匹配");
        FileInfo file=files.lockOwnedFile(fileId,actor);
        if(file==null)throw new BizException(404,"文件不存在或无权访问");
        if(!expected.equals(file.getMediaType()))throw new BizException(422,"上传文件介质与任务不匹配");
        boolean mime="AUDIO".equals(expected)?Arrays.asList("audio/mpeg","audio/wav").contains(file.getFileType()):Arrays.asList("image/jpeg","image/png").contains(file.getFileType());
        if(!mime)throw new BizException(415,"上传文件格式不支持该识别任务");
        IdentifyTask t=new IdentifyTask();t.taskNo="ID-"+UUID.randomUUID().toString();t.submitterId=actor;
        t.taskType=taskType;t.mediaType=mediaType;t.fileId=fileId;t.callMode="SIMULATED";t.status="PENDING";t.createBy=actor;
        one(tasks.insertTask(t));if(t.id==null)throw new BizException(500,"任务主键生成失败");return t.id;
    }
    @Override @Transactional(rollbackFor=Exception.class)
    public Long saveResult(Long taskId,Long speciesId,BigDecimal confidence,String source) {
        Long actor=actor();
        if(speciesId!=null)id(speciesId);
        if(confidence==null||confidence.compareTo(BigDecimal.ZERO)<0||confidence.compareTo(BigDecimal.ONE)>0)throw new BizException(422,"置信度必须在0至1之间");
        if(!StatusDict.isValid(StatusDict.RESULT_SOURCE,source))throw new BizException(422,"识别结果来源无效");
        if("EXPERT".equals(source)&&(!roles.hasRole(actor,"EXPERT")||!roles.hasFunc(actor,"VERIFY")))throw new BizException(403,"不能冒用专家结果来源");
        IdentifyTask task=owned(taskId,actor,true);
        if(!Arrays.asList("PENDING","PROCESSING").contains(task.status)||!tasks.resultsOwned(taskId,actor).isEmpty())throw new BizException(409,"任务已有结果或已结束，不能重复保存");
        if("PENDING".equals(task.status))one(tasks.start(taskId,actor));
        IdentifyResult r=new IdentifyResult();r.taskId=taskId;r.speciesId=speciesId;r.score=confidence.setScale(4,RoundingMode.HALF_UP);
        r.rankNo=1;r.resultSource=source;r.createBy=actor;
        one(tasks.insertResult(r));if(r.id==null)throw new BizException(500,"结果主键生成失败");
        one(tasks.succeed(taskId,actor));return r.id;
    }
    @Override @Transactional(readOnly=true)
    public PageResult<IdentifyTask> pageMine(PageQuery input) {
        Long actor=actor();PageQuery q=input==null?new PageQuery():new PageQuery(input.getPageNum(),input.getPageSize());
        long total=tasks.countOwned(actor);long last=total==0?1:(total-1)/q.getPageSize()+1;
        q.setPageNum((int)Math.min(q.getPageNum(),last));long offset=((long)q.getPageNum()-1)*q.getPageSize();
        if(offset>Integer.MAX_VALUE)throw new BizException(422,"页码过大");
        return PageResult.of(total,q,total==0?Collections.<IdentifyTask>emptyList():tasks.pageOwned(actor,(int)offset,q.getPageSize()));
    }
    @Override @Transactional(readOnly=true)
    public IdentifyTaskDetail detailMine(Long taskId) { Long actor=actor();IdentifyTask task=owned(taskId,actor,false);return new IdentifyTaskDetail(task,tasks.resultsOwned(taskId,actor)); }
    @Override @Transactional(rollbackFor=Exception.class)
    public void markProcessing(Long taskId) {Long actor=actor();IdentifyTask task=owned(taskId,actor,true);if(!"PENDING".equals(task.status))throw new BizException(409,"仅待处理任务可开始");one(tasks.start(taskId,actor));}
    @Override @Transactional(rollbackFor=Exception.class)
    public void markFailed(Long taskId) {Long actor=actor();IdentifyTask task=owned(taskId,actor,true);if(!Arrays.asList("PENDING","PROCESSING").contains(task.status)||!tasks.resultsOwned(taskId,actor).isEmpty())throw new BizException(409,"任务已结束或已有结果");one(tasks.fail(taskId,actor));}
}
