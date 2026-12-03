package com.bjfu.senzhi.service;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.entity.ExpertQuestion;
import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.entity.ExpertReply;
import com.bjfu.senzhi.entity.ExpertQuestionSupplement;
import java.util.List;

public interface ExpertQuestionService {
    Long create(String title,String direction,String background);
    boolean canAsk();
    com.bjfu.senzhi.dto.ExpertQuestionPrefill prefill(String sourceType,Long sourceId,Long speciesId,Long fileId,String title);
    Long createFromSource(String title,String direction,String background,String sourceType,Long sourceId,Long speciesId,Long fileId);
    PageResult<ExpertQuestion> page(String scope,String status,PageQuery query);
    ExpertQuestion detail(Long id);
    void assign(Long id,Long expertId);
    void accept(Long id);
    void reject(Long id,String reason);
    boolean canDispatch();
    boolean canClose();
    boolean isExpert();
    List<SysUser> eligibleExperts();
    void requestSupplement(Long id,String content);
    void supplement(Long id,String content);
    void answer(Long id,String content);
    void close(Long id,String reason);
    List<ExpertReply> replies(Long id);
    List<ExpertQuestionSupplement> supplements(Long id);
    /** Web写入口在同一事务内验证历史版本，防止旧表单跨轮次重放。 */
    void execute(Long id,String action,Long expertId,String content,Long expectedVersion);
}
