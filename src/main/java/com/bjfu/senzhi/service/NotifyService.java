package com.bjfu.senzhi.service;

import com.bjfu.senzhi.dto.NotifyRow;
import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;

import java.util.List;

/**
 * 站内通知（owner：成员1）。
 *
 * <p><b>调用方</b>：成员2/4/5/6/8 在业务事件处调用 {@link #push}，不实现通知页面。</p>
 *
 * <p><b>为什么 push 不抛异常</b>：通知失败不应该把业务事务回滚掉
 * （比如"专家已答复"成功，但通知发送失败，不能因此让答复失败）。
 * 实现用 {@code REQUIRES_NEW} 独立事务 + 内部 try-catch，失败只记 warn。</p>
 */
public interface NotifyService {

    String BIZ_TASK_ASSIGN = "TASK_ASSIGN";
    String BIZ_SUPPLEMENT = "SUPPLEMENT";
    String BIZ_REPLY = "REPLY";
    String BIZ_REVIEW_RETURN = "REVIEW_RETURN";
    String BIZ_EXPERT_AUDIT = "EXPERT_AUDIT";
    /** 管理员把专家问题分派给某位专家（成员5 六态闭环） */
    String BIZ_EXPERT_ASSIGN = "EXPERT_ASSIGN";
    /** 提问者已提交补充材料，通知专家（成员5 六态闭环） */
    String BIZ_SUPPLEMENT_DONE = "SUPPLEMENT_DONE";
    /** 管理员代关专家问题，通知提问者（成员5 六态闭环） */
    String BIZ_EXPERT_CLOSE = "EXPERT_CLOSE";
    /** 驳回后重新申请、再次审核的结果（与首次审核区分，避免幂等键把重审通知挡掉） */
    String BIZ_EXPERT_REAUDIT = "EXPERT_REAUDIT";

    /**
     * 推送一条站内通知。
     *
     * <p><b>幂等键</b>：{@code receiverId + bizType + bizId} —— 同一业务事件重复调用只保留一条。</p>
     * <p><b>失败语义</b>：不抛异常，返回 false 表示未写入。</p>
     */
    boolean push(Long receiverId, String bizType, Long bizId, String title, String content);

    /**
     * 推送通知（显式幂等键，供"同一对象多轮流转"的业务使用）。
     *
     * <p>幂等键 = {@code receiverId + dedupeKey}。默认实现用 {@code bizType#bizId}；
     * 但专家审核这种"驳回一次、补材料再审"的业务，bizId 始终是同一个 profileId，
     * 必须额外带轮次，否则第二轮起会被当成重复通知而被拦掉。</p>
     *
     * <p>约定写法：{@code EXPERT_AUDIT#<profileId>#R<轮次>}，
     * 轮次 = 该申请的第几次审核（从 1 开始），来源必须稳定，禁止用时间戳/随机数。</p>
     */
    boolean push(Long receiverId, String bizType, Long bizId, String dedupeKey,
                 String title, String content);

    /** 我的通知分页（只看自己的，不接受前端传 receiverId） */
    PageResult<NotifyRow> page(Long receiverId, String readFlag, PageQuery query);

    /** 未读数（顶部红点用） */
    int unreadCount(Long receiverId);

    /** 标记已读，返回实际更新条数 */
    int markRead(Long receiverId, List<Long> ids);

    /** 取当前用户的一条通知（用于点开跳转）。 */
    com.bjfu.senzhi.dto.NotifyRow get(Long receiverId, Long id);

    /**
     * 批量删除自己的通知（软删，移出默认视图，保留审计）。
     * 返回统一的批量删除结果，供列表组件展示成功/失败明细。
     */
    com.bjfu.senzhi.dto.DeleteResult deleteMine(Long receiverId, List<Long> ids);
}
