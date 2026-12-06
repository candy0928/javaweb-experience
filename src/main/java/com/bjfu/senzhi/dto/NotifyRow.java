package com.bjfu.senzhi.dto;

import java.util.Date;

/** 通知列表行（接口层避免直接暴露实体） */
public class NotifyRow {
    private Long id;
    private String bizType;
    private Long bizId;
    private String title;
    private String content;
    private Integer readFlag;
    private Date createTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getBizType() { return bizType; }
    public String getBizTypeLabel() { return com.bjfu.senzhi.util.StatusDict.label("NOTIFY", bizType); }
    public void setBizType(String bizType) { this.bizType = bizType; }
    public Long getBizId() { return bizId; }
    public void setBizId(Long bizId) { this.bizId = bizId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public Integer getReadFlag() { return readFlag; }
    public void setReadFlag(Integer readFlag) { this.readFlag = readFlag; }
    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
}
