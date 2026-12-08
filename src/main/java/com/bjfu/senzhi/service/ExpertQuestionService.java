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
    /** 创建问题时同一事务绑定附件；attachmentFileIds 与来源文件合并去重后按 fileId 升序绑定。 */
    Long createFromSource(String title,String direction,String background,String sourceType,Long sourceId,Long speciesId,Long fileId,java.util.List<Long> attachmentFileIds);
    PageResult<ExpertQuestion> page(String scope,String status,PageQuery query);
    PageResult<ExpertQuestion> page(String scope,String status,String kind,PageQuery query);
    ExpertQuestion detail(Long id);
    void assign(Long id,Long expertId);
    void accept(Long id);
    void reject(Long id,String reason);
    boolean canDispatch();
    /** 供附件授权等非请求上下文场景复用同一判定；实现必须与 canDispatch() 完全一致。 */
    boolean canDispatch(Long userId);
    boolean canClose();
    /** 供附件授权等非请求上下文场景复用同一判定；实现必须与 canClose() 完全一致。 */
    boolean canClose(Long userId);
    boolean isExpert();
    /** 有效受理专家口径（EXPERT + EXPERT_REPLY + 认证 APPROVED + 账号可用）；供授权策略复用，避免口径分叉。 */
    boolean validExpert(Long userId);
    List<SysUser> eligibleExperts();
    List<java.util.Map<String, Object>> eligibleExpertsWithDirection();
    void requestSupplement(Long id,String content);
    void supplement(Long id,String content);
    /** 补充材料保存与附件绑定同一事务；附件同样使用 QUESTION + expert_question.id。 */
    void supplement(Long id,String content,java.util.List<Long> attachmentFileIds);
    void answer(Long id,String content);
    void close(Long id,String reason);
    List<ExpertReply> replies(Long id);
    void setPublic(Long id, boolean isPublic);
    List<ExpertQuestionSupplement> supplements(Long id);
    /** Web写入口在同一事务内验证历史版本，防止旧表单跨轮次重放。 */
    void execute(Long id,String action,Long expertId,String content,Long expectedVersion);
    /** 补充材料动作带附件；版本校验仍在动作执行（含绑定）之前。 */
    void execute(Long id,String action,Long expertId,String content,Long expectedVersion,java.util.List<Long> attachmentFileIds);
}
