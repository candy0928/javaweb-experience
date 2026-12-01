package com.bjfu.senzhi.service;

import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.dto.PageQuery;

import java.util.List;

/**
 * 站内通知（owner：成员1）。
 *
 * <p><b>调用方</b>：成员2/4/5/6/8 在业务事件处调用 {@link #push}，不实现通知页面。</p>
 *
 * <p><b>为什么 push 不抛异常</b>：通知失败不应该把业务事务回滚掉
 * （比如"专家已答复"成功，但通知发送失败，不能因此让答复失败）。
 * 实现里用 {@code REQUIRES_NEW} 独立事务 + 内部 try-catch，失败只记 warn。</p>
 */
public interface NotifyService {

    /** 业务类型常量，与 {@code notification.biz_type} 一致 */
    String BIZ_TASK_ASSIGN = "TASK_ASSIGN";
    String BIZ_SUPPLEMENT = "SUPPLEMENT";
    String BIZ_REPLY = "REPLY";
    String BIZ_REVIEW_RETURN = "REVIEW_RETURN";
    String BIZ_EXPERT_AUDIT = "EXPERT_AUDIT";

    /**
     * 推送一条站内通知。
     *
     * <p><b>幂等键</b>：{@code receiverId + bizType + bizId} —— 同一业务事件重复调用只保留一条，
     * 避免"重复提交"导致收件箱刷屏。</p>
     *
     * <p><b>失败语义</b>：不抛异常，只记录 warn 日志；返回值表示是否真正写入
     * （返回 false 时调用方记录即可，不影响业务结果）。</p>
     *
     * @param receiverId 接收人
     * @param bizType    见上方常量
     * @param bizId      业务对象 ID（问题/任务/帖子…）
     */
    boolean push(Long receiverId, String bizType, Long bizId, String title, String content);

    /** 我的通知分页（只看自己的，不接受前端传 receiverId） */
    PageResult<NotifyRow> page(Long receiverId, String readFlag, PageQuery query);

    /** 未读数（顶部红点用） */
    int unreadCount(Long receiverId);

    /**
     * 标记已读。
     *
     * @return 实际更新条数（已在已读状态的不计入）
     */
    int markRead(Long receiverId, List<Long> ids);

    /** 通知列表行（避免直接暴露实体） */
    class NotifyRow {
        private Long id;
        private String bizType;
        private Long bizId;
        private String title;
        private String content;
        private Integer readFlag;
        private java.util.Date createTime;

        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }

        public String getBizType() {
            return bizType;
        }

        public void setBizType(String bizType) {
            this.bizType = bizType;
        }

        public Long getBizId() {
            return bizId;
        }

        public void setBizId(Long bizId) {
            this.bizId = bizId;
        }

        public String getTitle() {
            return title;
        }

        public void setTitle(String title) {
            this.title = title;
        }

        public String getContent() {
            return content;
        }

        public void setContent(String content) {
            this.content = content;
        }

        public Integer getReadFlag() {
            return readFlag;
        }

        public void setReadFlag(Integer readFlag) {
            this.readFlag = readFlag;
        }

        public java.util.Date getCreateTime() {
            return createTime;
        }

        public void setCreateTime(java.util.Date createTime) {
            this.createTime = createTime;
        }
    }
}
