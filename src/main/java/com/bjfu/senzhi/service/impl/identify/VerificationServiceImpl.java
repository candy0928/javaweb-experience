package com.bjfu.senzhi.service.impl.identify;

import com.bjfu.senzhi.service.identify.VerificationService;
import com.bjfu.senzhi.service.RoleService;
import com.bjfu.senzhi.mapper.identify.VerificationMapper;
import com.bjfu.senzhi.dto.*;
import com.bjfu.senzhi.dto.identify.PendingVerification;
import com.bjfu.senzhi.entity.identify.*;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.util.*;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
public class VerificationServiceImpl implements VerificationService {
    private final VerificationMapper mapper;
    private final RoleService roles;
    private final ObjectMapper json=new ObjectMapper();
    @Autowired public VerificationServiceImpl(VerificationMapper mapper,RoleService roles) {this.mapper=mapper;this.roles=roles;}
    private Long operator() {
        Long id=CurrentUser.id();if(id==null||id<1)throw new BizException(401,"请先登录");
        if(!roles.hasFunc(id,"VERIFY"))throw new BizException(403,"无专家复核权限");return id;
    }
    @Override @Transactional(readOnly=true)
    public PageResult<PendingVerification> listPending(PageQuery input) {
        operator();PageQuery page=input==null?new PageQuery():new PageQuery(input.getPageNum(),input.getPageSize());
        long total=mapper.countPending();long last=total==0?1:(total-1)/page.getPageSize()+1;
        page.setPageNum((int)Math.min(page.getPageNum(),last));long offset=((long)page.getPageNum()-1)*page.getPageSize();
        if(offset>Integer.MAX_VALUE)throw new BizException(422,"页码过大");
        return PageResult.of(total,page,total==0?Collections.<PendingVerification>emptyList():mapper.pagePending((int)offset,page.getPageSize()));
    }
    @Override @Transactional(rollbackFor=Exception.class)
    public Long submit(Long resultId,String decision,String remark,Long expertId) {
        Long operator=operator();
        if(expertId!=null&&!operator.equals(expertId))throw new BizException(403,"不能冒用其他专家身份");
        if(resultId==null||resultId<1)throw new BizException(422,"无效的识别结果编号");
        if(!StatusDict.isValid(StatusDict.VERIFICATION,decision))throw new BizException(422,"复核结论无效");
        String opinion=remark==null?null:remark.trim();
        if(opinion!=null&&opinion.length()>1000)throw new BizException(422,"复核意见不能超过1000字");
        if("NEED_SUPPLEMENT".equals(decision)&&(opinion==null||opinion.isEmpty()))throw new BizException(422,"需补充材料时必须填写复核意见");
        // JOIN锁定同一条结果及成功任务；重复检查必须是当前读，避免RR旧快照漏掉刚提交的结论。
        IdentifyResult result=mapper.lockSuccessfulResult(resultId);
        if(result==null)throw new BizException(404,"识别结果不存在或任务未成功");
        if(mapper.lockActiveVerification(resultId)!=null)throw new BizException(409,"该识别结果已复核，请刷新列表");
        Verification record=new Verification();record.objectType="IDENTIFY_RESULT";record.objectId=result.id;
        record.expertId=operator;record.createBy=operator;record.conclusion=decision;record.opinion=opinion;
        record.speciesId="CONFIRMED".equals(decision)?result.speciesId:null;
        try {
            Map<String,Object> snapshot=new LinkedHashMap<>();snapshot.put("taskStatus","SUCCESS");snapshot.put("result",result);
            record.beforeSnapshot=json.writeValueAsString(snapshot);
        } catch(JsonProcessingException e) {throw new BizException(500,"复核快照生成失败");}
        if(mapper.insert(record)!=1||record.id==null)throw new BizException(500,"复核结论保存失败");
        return record.id;
    }
}
