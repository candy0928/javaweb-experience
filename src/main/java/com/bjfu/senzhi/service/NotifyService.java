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
    /** 驳回后重新申请、再次审核的结果（与首次审核区分，避免幂等键把重审通知挡掉） */
    String BIZ_EXPERT_REAUDIT = "EXPERT_REAUDIT";

    /**
     * 推送一条站内通知。
     *
     * <p><b>幂等键</b>：{@code receiverId + bizType + bizId} —— 同一业务事件重复调用只保留一条。</p>
     * <p><b>失败语义</b>：不抛异常，返回 false 表示未写入。</p>
     */
    boolean push(Long receiverId, String bizType, Long bizId, String title, String content);

    /** 我的通知分页（只看自己的，不接受前端传 receiverId） */
    PageResult<NotifyRow> page(Long receiverId, String readFlag, PageQuery query);

    /** 未读数（顶部红点用） */
    int unreadCount(Long receiverId);

    /** 标记已读，返回实际更新条数 */
    int markRead(Long receiverId, List<Long> ids);
}
