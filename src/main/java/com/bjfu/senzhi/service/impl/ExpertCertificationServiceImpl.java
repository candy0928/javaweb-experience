package com.bjfu.senzhi.service.impl;

import com.bjfu.senzhi.dto.ExpertProfileRow;
import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.entity.ExpertProfile;
import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.ExpertProfileMapper;
import com.bjfu.senzhi.service.*;
import com.bjfu.senzhi.util.CurrentUser;
import com.bjfu.senzhi.util.StatusDict;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationAdapter;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** 成员5 P1-3；ROLE_GRANT及按稳定审核轮次去重的通知遵循组长6b90966新规则。 */
@Service
public class ExpertCertificationServiceImpl implements ExpertCertificationService {
    private static final Logger log=LoggerFactory.getLogger(ExpertCertificationServiceImpl.class);
    @Autowired private ExpertProfileMapper profileMapper;
    @Autowired private RoleService roleService;
    @Autowired private BizHistoryService historyService;
    @Autowired private NotifyService notifyService;

    private SysUser login() {
        SysUser user=CurrentUser.get();
        if (user==null || user.getId()==null || user.getId()<=0) { throw new BizException(401,"请先登录"); }
        if (!"ENABLED".equals(user.getStatus())) { throw new BizException(403,"账号不可用"); }
        return user;
    }
    public boolean canAudit() {
        Long id=login().getId();
        return roleService.hasAnyRole(id,"ADMIN","SUPER_ADMIN") && roleService.hasFunc(id,"ROLE_GRANT");
    }
    private String identity(Long userId) {
        if (roleService.hasRole(userId,"SUPER_ADMIN")) { return "SUPER_ADMIN"; }
        return roleService.hasRole(userId,"ADMIN") ? "ADMIN" : "USER";
    }
    @Transactional(readOnly=true)
    public ExpertProfileRow mine() {
        ExpertProfile profile=profileMapper.findMine(login().getId());
        return profile==null ? null : new ExpertProfileRow(profile);
    }
    @Transactional
    public Long apply(String direction,String intro) {
        Long userId=login().getId();
        String value=direction==null ? "" : direction.trim();
        String description=intro==null ? "" : intro.trim();
        if (value.isEmpty() || value.length()>50) { throw new BizException(422,"专业方向需为1至50个字符"); }
        if (description.length()>4000) { throw new BizException(422,"简介最多4000个字符"); }
        // 先锁本人用户行，再读档案；首次申请也串行化，不依赖捕获唯一键错误。
        if (profileMapper.lockActiveUser(userId)==null) { throw new BizException(403,"账号不可用"); }
        ExpertProfile profile=profileMapper.findMine(userId);
        String oldStatus=null;
        if (profile==null) {
            profile=new ExpertProfile();
            profile.setUserId(userId);
            profile.setDirection(value);
            profile.setIntro(description);
            if (profileMapper.insert(profile)!=1 || profile.getId()==null) { throw new IllegalStateException("申请保存失败"); }
        } else {
            if (!"REJECTED".equals(profile.getCertStatus())) { throw new BizException(409,"当前状态不允许提交或修改申请"); }
            oldStatus="REJECTED";
            // 保留最近审核时间/意见供页面展示；通知轮次只依据审核历史。
            if (profileMapper.resubmit(profile.getId(),value,description)!=1) { throw new BizException(409,"申请状态已变化，请刷新"); }
        }
        historyService.record("EXPERT_PROFILE",profile.getId(),oldStatus,"PENDING",identity(userId),oldStatus==null ? "本人申请" : "本人重提");
        return profile.getId();
    }
    @Transactional(readOnly=true)
    public PageResult<ExpertProfileRow> page(String status,PageQuery query) {
        if (!canAudit()) { throw new BizException(403,"没有专家认证审核权限"); }
        String filter=status==null || status.trim().isEmpty() ? null : status.trim();
        if (filter!=null && !StatusDict.isValid(StatusDict.CERT,filter)) { throw new BizException(422,"认证状态无效"); }
        PageQuery q=query==null ? new PageQuery() : new PageQuery(query.getPageNum(),query.getPageSize());
        int total=profileMapper.count(filter);
        int pages=Math.max(1,(int)(((long)total+q.getPageSize()-1)/q.getPageSize()));
        q.setPageNum(Math.min(q.getPageNum(),pages));
        return PageResult.of(total,q,profileMapper.page(filter,q.getOffset(),q.getPageSize()));
    }
    @Transactional
    public void audit(Long profileId,String decision,String opinion) {
        Long operator=login().getId();
        if (!canAudit()) { throw new BizException(403,"没有专家认证审核权限"); }
        if (profileId==null || profileId<=0) { throw new BizException(404,"申请不存在或账号不可用"); }
        if (!"APPROVED".equals(decision) && !"REJECTED".equals(decision)) { throw new BizException(422,"仅允许通过或驳回"); }
        String reason=opinion==null ? "" : opinion.trim();
        if (reason.length()>500 || ("REJECTED".equals(decision) && reason.isEmpty())) {
            throw new BizException(422,"驳回需填写原因，审核意见最多500个字符");
        }
        ExpertProfile initial=profileMapper.findActive(profileId);
        if (initial==null || profileMapper.lockActiveUser(initial.getUserId())==null) { throw new BizException(404,"申请不存在或账号不可用"); }
        ExpertProfile profile=profileMapper.lockProfile(profileId);
        if (profile==null) { throw new BizException(404,"申请不存在或账号不可用"); }
        if (operator.equals(profile.getUserId())) { throw new BizException(403,"本轮不允许审核自己的申请"); }
        if (!"PENDING".equals(profile.getCertStatus())) { throw new BizException(409,"申请已审核或状态不可审核"); }
        if (profileMapper.audit(profileId,decision,operator,reason)!=1) { throw new BizException(409,"申请状态已变化，请刷新"); }
        if ("APPROVED".equals(decision)) { roleService.grant(profile.getUserId(),"EXPERT",operator); }
        historyService.record("EXPERT_PROFILE",profileId,"PENDING",decision,identity(operator),reason);
        // 档案写锁覆盖状态变更、历史写入及计数；回滚不会消耗轮次。
        int round=profileMapper.countAuditRounds(profileId);
        if (round<1) { throw new IllegalStateException("审核历史未写入，无法确定通知轮次"); }
        notifyAfterCommit(profile.getUserId(),profileId,decision,round);
    }
    private void notifyAfterCommit(final Long userId,final Long profileId,final String decision,final int round) {
        final String dedupeKey=NotifyService.BIZ_EXPERT_AUDIT+"#"+profileId+"#R"+round;
        final String reviewLabel=round==1 ? "首次审核" : "重审";
        // 只能在有真实事务同步的审核入口注册；业务回滚不会执行afterCommit。
        if (!TransactionSynchronizationManager.isSynchronizationActive()) { throw new IllegalStateException("审核缺少事务上下文"); }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronizationAdapter() {
            @Override public void afterCommit() {
                try {
                    boolean sent=notifyService.push(userId,NotifyService.BIZ_EXPERT_AUDIT,profileId,dedupeKey,"专家认证"+reviewLabel+"结果",
                            reviewLabel+"结果："+StatusDict.label(StatusDict.CERT,decision)+"。当前状态请查看专家申请页。");
                    if (!sent) { log.warn("专家审核通知未新增，可能失败或幂等命中，profileId={}",profileId); }
                } catch (RuntimeException error) {
                    // 包含公共接口代理提交阶段异常；业务已经提交，不再向页面报告业务失败。
                    log.warn("专家审核已提交，通知失败，profileId="+profileId,error);
                }
            }
        });
    }
}
