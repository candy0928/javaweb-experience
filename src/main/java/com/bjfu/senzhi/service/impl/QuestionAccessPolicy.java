package com.bjfu.senzhi.service.impl;

import com.bjfu.senzhi.entity.ExpertQuestion;
import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.mapper.ExpertQuestionMapper;
import com.bjfu.senzhi.service.ExpertQuestionService;
import com.bjfu.senzhi.service.UserService;
import com.bjfu.senzhi.service.identify.BizAccessPolicy;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * QUESTION 业务附件只读授权。
 *
 * <p>问题及其补充材料的附件统一挂在这个对象上（bizType 使用 QUESTION），因此本策略只做对象级判断，
 * 不读取 file_relation / file_info，也不判断具体 fileId：同一问题下所有合法附件对可读者一致可见。</p>
 *
 * <p>放行口径：</p>
 * <ol>
 *   <li>提问人：始终可读，包含 CLOSED；</li>
 *   <li>当前受理专家：expertId 等于本人且“有效受理专家”，包含 CLOSED，但状态流转仍由业务服务拦截；</li>
 *   <li>管理员：ADMIN / SUPER_ADMIN 且具备 EXPERT_DISPATCH 或 EXPERT_CLOSE 之一；</li>
 *   <li>其余一律拒绝：历史受理专家（expertId 已被改派或拒收置空）、无关用户、失权专家、禁用账号、
 *       不存在或已删除的问题。</li>
 * </ol>
 *
 * <p>管理员与专家判定直接复用 {@link ExpertQuestionService} 的既有实现，不在此重复角色/权限组合，
 * 避免同一口径出现两份实现后漂移。</p>
 */
@Service
public class QuestionAccessPolicy implements BizAccessPolicy {

    /** 正式文件业务类型；问题与补充材料统一使用该类型。 */
    static final String TYPE = "QUESTION";

    @Autowired private ExpertQuestionMapper questions;
    @Autowired private ExpertQuestionService expertQuestions;
    @Autowired private UserService users;

    public boolean supports(String type) {
        return TYPE.equals(type);
    }

    public boolean canRead(Long actor, String type, Long questionId) {
        if (!supports(type) || actor == null || actor < 1 || questionId == null || questionId < 1) {
            return false;
        }
        // 账号口径与登录态一致：禁用或已注销不允许继续读取。
        SysUser user = users.getById(actor);
        if (user == null || !"ENABLED".equals(user.getStatus())) {
            return false;
        }
        // find 的可见性 SQL 已过滤 q.deleted=0 且提问人账号未删除；null 表示不存在或不可见。
        ExpertQuestion question = questions.find(questionId);
        if (question == null) {
            return false;
        }
        if (actor.equals(question.getAskerId())) {
            return true;
        }
        if (actor.equals(question.getExpertId()) && expertQuestions.validExpert(actor)) {
            return true;
        }
        return expertQuestions.canDispatch(actor) || expertQuestions.canClose(actor);
    }
}
