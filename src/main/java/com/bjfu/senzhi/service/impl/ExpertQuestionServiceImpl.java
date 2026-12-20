package com.bjfu.senzhi.service.impl;

import com.bjfu.senzhi.dto.*;
import com.bjfu.senzhi.dto.qa.IdentifySourceView;
import com.bjfu.senzhi.entity.*;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.ExpertQuestionMapper;
import com.bjfu.senzhi.mapper.RoleMapper;
import com.bjfu.senzhi.service.*;
import com.bjfu.senzhi.util.CurrentUser;
import com.bjfu.senzhi.util.StatusDict;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.*;
import java.util.*;

/** 已批准六态的文字业务；身份、状态及通知轮次均在服务端决定。 */
@Service
public class ExpertQuestionServiceImpl implements ExpertQuestionService {
    private static final Logger log=LoggerFactory.getLogger(ExpertQuestionServiceImpl.class);
    /** 单问题附件上限 10（组长 2026-12-06 确认；含原始识别图片，按去重后的文件数量计算）。 */
    private static final int MAX_ATTACHMENTS=10;
    @Autowired private ExpertQuestionMapper mapper;
    @Autowired private RoleService roles;
    @Autowired private RoleMapper actorLocks;
    @Autowired private BizHistoryService history;
    @Autowired private NotifyService notifications;
    @Autowired private com.bjfu.senzhi.mapper.ChatMessageMapper sourceMessages;
    @Autowired private com.bjfu.senzhi.mapper.qa.ExpertQuestionSourceMapper identifySources;
    @Autowired private com.bjfu.senzhi.service.identify.IdentifyFileService files;
    /** 只读附件列表（成员2 公共 Service）；用 ObjectProvider 延迟解析，避免与授权策略形成构造期循环。 */
    @Autowired(required=false)
    private org.springframework.beans.factory.ObjectProvider<com.bjfu.senzhi.service.identify.FileAccessService> attachmentReads;
    @Autowired private com.bjfu.senzhi.service.qa.StaticSpeciesCards speciesCards;

    private Long actor() {
        SysUser user=CurrentUser.get();
        if(user==null || user.getId()==null)throw new BizException(401,"请先登录");
        if(!"ENABLED".equals(user.getStatus()))throw new BizException(403,"账号不可用");
        return user.getId();
    }
    private boolean admin(Long id,String permission) {
        return roles.hasAnyRole(id,"ADMIN","SUPER_ADMIN") && roles.hasFunc(id,permission);
    }
    public boolean canDispatch(){return canDispatch(actor());}
    public boolean canDispatch(Long userId){return userId!=null && admin(userId,"EXPERT_DISPATCH");}
    public boolean canClose(){return canClose(actor());}
    public boolean canClose(Long userId){return userId!=null && admin(userId,"EXPERT_CLOSE");}
    public boolean validExpert(Long id){
        return id!=null && roles.hasRole(id,"EXPERT") && roles.hasFunc(id,"EXPERT_REPLY") && mapper.approved(id)>0;
    }
    public boolean isExpert(){return validExpert(actor());}
    private String identity(Long id){
        return roles.hasRole(id,"SUPER_ADMIN") ? "SUPER_ADMIN"
                : roles.hasRole(id,"ADMIN") ? "ADMIN"
                : roles.hasRole(id,"EXPERT") ? "EXPERT" : "USER";
    }
    private String text(String value,int max,boolean required){
        String s=value==null?"":value.trim();
        if((required&&s.isEmpty()) || s.length()>max)throw new BizException(422,"正文或字段长度不符合要求");
        return s;
    }
    private ExpertQuestion locked(Long id){
        actor();
        if(id==null || id<=0)throw new BizException(404,"问题不存在");
        ExpertQuestion q=mapper.lock(id);
        if(q==null)throw new BizException(404,"问题不存在");
        return q;
    }
    private void state(ExpertQuestion q,String expected){
        if(!expected.equals(q.getStatus()))throw new BizException(409,"问题状态已变化，请刷新");
    }
    private void assigned(ExpertQuestion q,Long id){
        if(!id.equals(q.getExpertId()) || mapper.lockExpert(id)==null || !validExpert(id))throw new BizException(403,"仅当前有效受理专家可操作");
    }
    private void lockWriteActor(Long user,String action){
        if("ANSWER".equals(action) || "REQUEST".equals(action)){
            if(!roles.hasFuncForUpdate(user,"EXPERT_REPLY"))throw new BizException(403,"没有专家答复权限");
        }else if("CLOSE".equals(action)){
            // Pure public lock: an owner need not have any expert permission to close.
            if(actorLocks.lockUserRow(user)==null)throw new BizException(403,"账号不可用");
        }
    }
    private boolean canCloseForUpdate(Long user){
        return roles.hasAnyRole(user,"ADMIN","SUPER_ADMIN") && roles.hasFuncForUpdate(user,"EXPERT_CLOSE");
    }
    private void change(ExpertQuestion q,String next,Long expert,String reason){
        String before=q.getStatus();
        if(mapper.transition(q.getId(),before,next,expert)!=1)throw new BizException(409,"问题状态已变化，请刷新");
        history.record(BizHistoryService.OBJ_EXPERT_QUESTION,q.getId(),before,next,identity(actor()),reason);
        q.setStatus(next);
        q.setExpertId(expert);
    }
    private int round(ExpertQuestion q,String before,String after){
        int n=mapper.rounds(q.getId(),before,after);
        if(n<1)throw new IllegalStateException("缺少本次操作历史");
        return n;
    }
    private void notifyAfterCommit(final Long receiver,final String type,final Long id,final String key,final String title){
        if(!TransactionSynchronizationManager.isSynchronizationActive())throw new IllegalStateException("缺少业务事务");
        if(key.length()>160)throw new IllegalStateException("通知幂等键超长");
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronizationAdapter(){
            @Override public void afterCommit(){
                try{
                    if(!notifications.push(receiver,type,id,key,title,"请进入专家问题详情查看最新进度。"))log.warn("专家问题通知未新增，id={} key={}",id,key);
                }
                catch(RuntimeException error){
                    log.warn("专家问题已提交，通知失败，id="+id,error);
                }
            }
        });
    }
    @Transactional(readOnly=true)
    public ExpertQuestionPrefill prefill(String sourceType,Long sourceId,Long speciesId,Long fileId,String title){
        Long user=actor();
        if(!roles.hasFunc(user,"ASK"))throw new BizException(403,"没有提问权限");
        return validatedSource(user,sourceType,sourceId,speciesId,fileId,title,false);
    }
    private ExpertQuestionPrefill validatedSource(Long user,String type,Long sourceId,Long speciesId,Long fileId,String title,boolean lock){
        String sourceType=type==null?"":type.trim();
        if(!sourceType.isEmpty() && !"CHAT_MESSAGE".equals(sourceType) && !"IDENTIFY".equals(sourceType))
            throw new BizException(422,"暂不支持该来源类型");
        if(sourceType.isEmpty() != (sourceId==null))throw new BizException(422,"来源类型与来源编号必须同时提供");
        if(sourceId!=null && sourceId<=0)throw new BizException(422,"来源编号无效");
        if(speciesId!=null && speciesId<=0)throw new BizException(422,"物种编号无效");
        if(fileId!=null && fileId<=0)throw new BizException(422,"文件编号无效");
        String original="",background="";
        if(sourceId!=null){
            if("CHAT_MESSAGE".equals(sourceType)){
                ChatMessage message=lock?sourceMessages.lockOwnedBot(sourceId,user):sourceMessages.findOwnedBot(sourceId,user);
                if(message==null)throw new BizException(404,"来源不存在或不可访问");
                original=sourceMessages.questionBeforeBot(sourceId,user);
                if(original==null)throw new BizException(404,"来源不存在或不可访问");
                String answerLabel = "REMOTE_MODEL".equalsIgnoreCase(message.getAnswerMode())
                    ? "大模型回答（非专家结论，可能不准确）" : "模拟回答（非专家结论）";
                background="原问题：\n"+original+"\n\n"+answerLabel+"：\n"+message.getContent();
                if(background.length()>4000)background=background.substring(0,3970)+"\n（内容已截取，可修改）";
            }else{
                // IDENTIFY：只按“结果ID + 当前用户”取真实结果，任务归属、删除标记与成功状态都在SQL内过滤。
                IdentifySourceView result=identifySources.findOwnedIdentifyResult(sourceId,user);
                if(result==null)throw new BizException(404,"识别结果不存在或无权访问");
                // 物种/文件以结果和任务真实记录为准：显式传入只做一致性校验，不能借参数改写来源或绕过归属。
                if(speciesId!=null && !speciesId.equals(result.getSpeciesId()))throw new BizException(422,"物种编号与识别结果不一致");
                if(fileId!=null && !fileId.equals(result.getFileId()))throw new BizException(422,"文件编号与识别任务不一致");
                speciesId=result.getSpeciesId();
                fileId=result.getFileId();
                String name=speciesCards.name(speciesId);
                original=name!=null?"请专家确认识别结果："+name
                        :speciesId!=null?"请专家确认物种 "+speciesId+" 的识别结果":"请专家确认识别结果";
                background=identifyBackground(result,name);
            }
        }
        if(fileId!=null)files.metadataMine(user,fileId);
        // Owner check belongs to member 2; no bind/readRelated.
        String value=text(title,200,false);
        if(value.isEmpty())value=original.length()>200?original.substring(0,200):original;
        String name=speciesId==null?null:speciesCards.name(speciesId);
        return new ExpertQuestionPrefill(sourceType,sourceId,speciesId,fileId,value,background,name);
    }
    /** 只汇总来源记录中的真实字段；机器识别结果明确标注为非专家结论。 */
    private String identifyBackground(IdentifySourceView result,String speciesName){
        StringBuilder value=new StringBuilder("本人识别结果（机器识别，非专家结论）：\n");
        value.append("任务编号：").append(result.getTaskNo()==null?"未知":result.getTaskNo()).append("\n");
        value.append("物种：")
                .append(speciesName!=null?speciesName:result.getSpeciesId()==null?"未识别":"物种ID "+result.getSpeciesId())
                .append("\n");
        if(result.getConfidence()!=null)
            value.append("置信度：")
                    .append(result.getConfidence().stripTrailingZeros().toPlainString())
                    .append("\n");
        if(result.getResultSource()!=null)value.append("结果来源：").append(result.getResultSource()).append("\n");
        value.append("文件编号：").append(result.getFileId()).append("\n");
        String description=result.getDescription()==null?"":result.getDescription().trim();
        if(!description.isEmpty())value.append("结论说明：").append(description).append("\n");
        value.append("请专家结合原图确认物种与个体信息。");
        String text=value.toString();
        return text.length()>4000?text.substring(0,3970)+"\n（内容已截取，可修改）":text;
    }
    @Transactional(readOnly=true) public boolean canAsk(){
        return roles.hasFunc(actor(),"ASK");
    }
    @Transactional public Long create(String title,String direction,String background){
        return saveQuestion(title,direction,background,null,null,null,null,Collections.<Long>emptyList());
    }
    @Transactional public Long createFromSource(String title,String direction,String background,String sourceType,
                                                Long sourceId,Long speciesId,Long fileId){
        return createFromSource(title,direction,background,sourceType,sourceId,speciesId,fileId,null);
    }
    @Transactional public Long createFromSource(String title,String direction,String background,String sourceType,
                                                Long sourceId,Long speciesId,Long fileId,List<Long> attachmentFileIds){
        return saveQuestion(title,direction,background,sourceType,sourceId,speciesId,fileId,attachmentFileIds);
    }
    private Long saveQuestion(String title,String direction,String background,String sourceType,
                              Long sourceId,Long speciesId,Long fileId,List<Long> attachmentFileIds){
        Long id=actor();
        if(!roles.hasFunc(id,"ASK"))throw new BizException(403,"没有提问权限");
        String t=text(title,200,true),d=text(direction,50,false),b=text(background,4000,false);
        if(mapper.lockUser(id)==null)throw new BizException(403,"账号不可用");
        // Source is checked under the creation transaction, even when GET was bypassed.
        ExpertQuestionPrefill source=validatedSource(id,sourceType,sourceId,speciesId,fileId,t,true);
        ExpertQuestion q=new ExpertQuestion();
        q.setQuestionNo("EQ"+UUID.randomUUID().toString().replace("-",""));
        q.setAskerId(id);
        q.setTitle(t);
        q.setDirection(d);
        q.setBackground(b);
        q.setFromChatMsgId("CHAT_MESSAGE".equals(source.getSourceType())?source.getSourceId():null);
        q.setSourceType(source.getSourceType()==null || source.getSourceType().isEmpty() ? "MANUAL" : source.getSourceType());
        if(mapper.insert(q)!=1 || q.getId()==null)throw new IllegalStateException("问题保存失败");
        // 同一事务内绑定：来源文件取自 validatedSource 的服务端真值，不接受前端改写。
        bindAttachments(q.getId(),source.getFileId(),attachmentFileIds,id);
        history.record(BizHistoryService.OBJ_EXPERT_QUESTION,q.getId(),null,"UNASSIGNED",identity(id),provenance(source));
        return q.getId();
    }
    /** 附件绑定唯一入口：类型固定 QUESTION、bizId=问题ID、TreeSet 升序去重；异常向外抛出，由外层事务整体回滚。 */
    private void bindAttachments(Long questionId,Long sourceFileId,List<Long> attachmentFileIds,Long actor){
        TreeSet<Long> filesToBind=new TreeSet<Long>();
        if(sourceFileId!=null)filesToBind.add(sourceFileId);
        if(attachmentFileIds!=null)for(Long fileId:attachmentFileIds){
            if(fileId==null || fileId<1)throw new BizException(422,"附件编号无效");
            filesToBind.add(fileId);
        }
        // 上限 10 按“单问题累计”判定（组长 2026-12-06 确认）：已有关系 ∪ 本次去重集合。
        java.util.Set<Long> existing=existingAttachmentIds(questionId,actor);
        int total=existing.size();
        for(Long fileId:filesToBind)if(!existing.contains(fileId))total++;
        if(total>MAX_ATTACHMENTS)throw new BizException(422,"附件最多"+MAX_ATTACHMENTS+"个");
        for(Long fileId:filesToBind)files.bind(fileId,"QUESTION",questionId,actor);
    }
    /** 读该问题当前有效附件（成员2 公共只读接口，不碰文件表）；无读服务时按空集降级。 */
    private java.util.Set<Long> existingAttachmentIds(Long questionId,Long actor){
        java.util.Set<Long> ids=new java.util.HashSet<Long>();
        if(attachmentReads==null)return ids;
        com.bjfu.senzhi.service.identify.FileAccessService access=attachmentReads.getIfAvailable();
        if(access==null)return ids;
        for(com.bjfu.senzhi.dto.identify.RelatedFileView view:access.listRelated(actor,"QUESTION",questionId)){
            if(view!=null && view.getFileId()!=null)ids.add(view.getFileId());
        }
        return ids;
    }
    /** from_chat_msg_id 只承载BOT消息；IDENTIFY来源改由历史原因保留结果/物种/文件编号，不新增表列。 */
    private String provenance(ExpertQuestionPrefill source){
        if(source.getSourceId()==null)return "文字提问";
        if("CHAT_MESSAGE".equals(source.getSourceType()))return "本人BOT消息转专家，消息ID="+source.getSourceId();
        return "本人识别结果转专家，结果ID="+source.getSourceId()+"，物种ID="+source.getSpeciesId()+"，文件ID="+source.getFileId();
    }
    @Transactional(readOnly=true) public PageResult<ExpertQuestion> page(String scope,String status,PageQuery query){
        return page(scope,status,null,query);
    }
    @Transactional(readOnly=true) public PageResult<ExpertQuestion> page(String scope,String status,String kind,PageQuery query){
        Long id=actor();
        String s=scope==null?"mine":scope;
        if(!Arrays.asList("mine","assigned","manage").contains(s))throw new BizException(422,"列表范围无效");
        if("manage".equals(s) && !canDispatch() && !canClose())throw new BizException(403,"没有管理权限");
        if("assigned".equals(s) && !isExpert())throw new BizException(403,"没有有效专家资格");
        String filter=status==null || status.trim().isEmpty()?null:status.trim();
        if(filter!=null && !StatusDict.isValid(StatusDict.QUESTION,filter))throw new BizException(422,"问题状态无效");
        PageQuery p=query==null?new PageQuery():new PageQuery(query.getPageNum(),query.getPageSize());
        String k=("IDENTIFY".equals(kind)||"QA".equals(kind))?kind:null;
        int total=mapper.count(id,s,filter,k);
        p.setPageNum(Math.min(p.getPageNum(),Math.max(1,(int)(((long)total+p.getPageSize()-1)/p.getPageSize()))));
        return PageResult.of(total,p,mapper.page(id,s,filter,k,p.getOffset(),p.getPageSize()));
    }
    @Transactional(readOnly=true) public ExpertQuestion detail(Long id){
        Long user=actor();
        ExpertQuestion q=id==null?null:mapper.find(id);
        if(q==null)throw new BizException(404,"问题不存在");
        boolean owner=user.equals(q.getAskerId());
        if(!owner && !canDispatch() && !canClose() && !(user.equals(q.getExpertId()) && validExpert(user)))
            throw new BizException(403,"无权查看该问题");
        return q;
    }
    @Transactional(readOnly=true) public List<java.util.Map<String,Object>> eligibleExpertsWithDirection(){
        if(!canDispatch())throw new BizException(403,"没有分派权限");
        return mapper.candidatesWithDirection();
    }

    @Transactional(readOnly=true) public List<SysUser> eligibleExperts(){
        if(!canDispatch())throw new BizException(403,"没有分派权限");
        List<SysUser> result=new ArrayList<>();
        for(SysUser u:mapper.candidates())if(roles.hasRole(u.getId(),"EXPERT") && roles.hasFunc(u.getId(),"EXPERT_REPLY"))result.add(u);
        return result;
    }
    @Transactional public void assign(Long id,Long expertId){
        if(!canDispatch())throw new BizException(403,"没有分派权限");
        ExpertQuestion q=locked(id);
        state(q,"UNASSIGNED");
        if(expertId==null || mapper.lockExpert(expertId)==null || !roles.hasRole(expertId,"EXPERT") || !roles.hasFunc(expertId,"EXPERT_REPLY"))
            throw new BizException(422,"目标专家账号、认证或角色无效");
        change(q,"ASSIGNED",expertId,"分派专家ID="+expertId);
        int n=round(q,"UNASSIGNED","ASSIGNED");
        notifyAfterCommit(expertId,NotifyService.BIZ_EXPERT_ASSIGN,id,"EXPERT_ASSIGN#"+id+"#A"+n,"专家问题分派");
    }
    @Transactional public void accept(Long id){
        Long user=actor();
        ExpertQuestion q=locked(id);
        assigned(q,user);
        state(q,"ASSIGNED");
        change(q,"IN_PROGRESS",user,"专家接收");
    }
    @Transactional public void reject(Long id,String reason){
        Long user=actor();
        String r=text(reason,400,true);
        ExpertQuestion q=locked(id);
        assigned(q,user);
        state(q,"ASSIGNED");
        change(q,"UNASSIGNED",null,"专家ID="+user+"拒收："+r);
    }
    /** 提问人在问题答复后可选择是否公开（公开后才出现在专家问答公开页）。 */
    @Transactional public void setPublic(Long id,boolean isPublic){
        Long user=actor();
        ExpertQuestion q=locked(id);
        if(!user.equals(q.getAskerId()))throw new BizException(403,"只有提问人可以设置是否公开");
        if(!"ANSWERED".equals(q.getStatus()) && !"CLOSED".equals(q.getStatus()))throw new BizException(409,"问题答复后才能选择公开");
        if(mapper.setPublic(id,isPublic?1:0)!=1)throw new BizException(404,"问题不存在");
    }

    @Transactional(readOnly=true) public List<ExpertReply> replies(Long id){
        detail(id);
        return mapper.replies(id);
    }
    @Transactional(readOnly=true) public List<ExpertQuestionSupplement> supplements(Long id){
        detail(id);
        return mapper.supplements(id);
    }
    private void reply(ExpertQuestion q,String content,String type){
        ExpertReply r=new ExpertReply();
        r.setQuestionId(q.getId());
        r.setAuthorId(actor());
        r.setContent(content);
        r.setReplyType(type);
        if(mapper.insertReply(r)!=1)throw new IllegalStateException("答复保存失败");
    }
    @Transactional public void requestSupplement(Long id,String content){
        Long user=actor();
        String value=text(content,4000,true);
        lockWriteActor(user,"REQUEST");
        ExpertQuestion q=locked(id);
        assigned(q,user);
        state(q,"IN_PROGRESS");
        reply(q,value,"ASK_SUPPLEMENT");
        change(q,"NEED_SUPPLEMENT",q.getExpertId(),"专家请求补充");
        int n=round(q,"IN_PROGRESS","NEED_SUPPLEMENT");
        notifyAfterCommit(q.getAskerId(),NotifyService.BIZ_SUPPLEMENT,id,"SUPPLEMENT#"+id+"#S"+n,"专家请求补充材料");
    }
    @Transactional public void supplement(Long id,String content){
        supplement(id,content,null);
    }
    @Transactional public void supplement(Long id,String content,List<Long> attachmentFileIds){
        Long user=actor();
        String value=text(content,4000,true);
        ExpertQuestion q=locked(id);
        if(!user.equals(q.getAskerId()))throw new BizException(403,"仅提问者本人可补充");
        state(q,"NEED_SUPPLEMENT");
        ExpertQuestionSupplement s=new ExpertQuestionSupplement();
        s.setQuestionId(id);
        s.setAuthorId(user);
        s.setContent(value);
        if(mapper.insertSupplement(s)!=1)throw new IllegalStateException("补充保存失败");
        // 补充材料与附件绑定同一事务：失败会连同补充正文一起回滚。
        bindAttachments(id,null,attachmentFileIds,user);
        change(q,"IN_PROGRESS",q.getExpertId(),"提问者补充");
        int n=round(q,"NEED_SUPPLEMENT","IN_PROGRESS");
        notifyAfterCommit(q.getExpertId(),NotifyService.BIZ_SUPPLEMENT_DONE,id,"SUPPLEMENT_DONE#"+id+"#S"+n,"提问者已补充材料");
    }
    @Transactional public void answer(Long id,String content){
        Long user=actor();
        String value=text(content,4000,true);
        lockWriteActor(user,"ANSWER");
        ExpertQuestion q=locked(id);
        assigned(q,user);
        state(q,"IN_PROGRESS");
        reply(q,value,"ANSWER");
        change(q,"ANSWERED",q.getExpertId(),"专家正式答复");
        notifyAfterCommit(q.getAskerId(),NotifyService.BIZ_REPLY,id,"REPLY#"+id,"专家已答复");
    }
    @Transactional public void close(Long id,String reason){
        Long user=actor();
        lockWriteActor(user,"CLOSE");
        ExpertQuestion q=locked(id);
        boolean owner=user.equals(q.getAskerId());
        if(!owner && !canCloseForUpdate(user))throw new BizException(403,"没有关闭权限");
        state(q,"ANSWERED");
        String value=text(reason,400,!owner);
        change(q,"CLOSED",q.getExpertId(),owner?"提问者确认关闭":"管理员代关："+value);
        if(!owner)notifyAfterCommit(q.getAskerId(),NotifyService.BIZ_EXPERT_CLOSE,id,"EXPERT_CLOSE#"+id,"管理员已关闭专家问题");
    }
    @Transactional public void execute(Long id,String action,Long expertId,String content,Long expectedVersion){
        execute(id,action,expertId,content,expectedVersion,null);
    }
    @Transactional public void execute(Long id,String action,Long expertId,String content,Long expectedVersion,
                                       List<Long> attachmentFileIds){
        Long user=actor();
        lockWriteActor(user,action);
        ExpertQuestion q=locked(id);
        switch(action){
            case "ASSIGN":
                if(!canDispatch())throw new BizException(403,"没有分派权限");
                break;
            case "ACCEPT":
            case "REJECT":
            case "REQUEST":
            case "ANSWER":
                assigned(q,user);
                break;
            case "SUPPLEMENT":
                if(!user.equals(q.getAskerId()))throw new BizException(403,"仅提问者本人可补充");
                break;
            case "CLOSE":
                if(!user.equals(q.getAskerId()) && !canCloseForUpdate(user))throw new BizException(403,"没有关闭权限");
                break;
            default:
                throw new BizException(422,"操作无效");
        }
        if(expectedVersion==null || expectedVersion.longValue()!=mapper.historyVersion(id))throw new BizException(409,"页面版本已变化，请刷新后操作");
        switch(action){
            case "ASSIGN":
                assign(id,expertId);
                break;
            case "ACCEPT":
                accept(id);
                break;
            case "REJECT":
                reject(id,content);
                break;
            case "REQUEST":
                requestSupplement(id,content);
                break;
            case "SUPPLEMENT":
                supplement(id,content,attachmentFileIds);
                break;
            case "ANSWER":
                answer(id,content);
                break;
            case "CLOSE":
                close(id,content);
                break;
            default:
                throw new IllegalStateException("未知操作");
        }
    }
}
