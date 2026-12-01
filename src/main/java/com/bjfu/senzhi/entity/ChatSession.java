package com.bjfu.senzhi.entity;

import java.util.Date;

/** 成员5问答会话，对应chat_session；不承载消息或专家状态。 */
public class ChatSession {
    private Long id;
    private Long userId;
    private String title;
    private Date createTime;
    private Date updateTime;
    private Integer deleted;

    public ChatSession() { }
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
    public Date getUpdateTime() { return updateTime; }
    public void setUpdateTime(Date updateTime) { this.updateTime = updateTime; }
    public Integer getDeleted() { return deleted; }
    public void setDeleted(Integer deleted) { this.deleted = deleted; }
}
