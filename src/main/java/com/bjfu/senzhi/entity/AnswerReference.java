package com.bjfu.senzhi.entity;

import java.util.Date;

public class AnswerReference {
    private Long id;
    private Long messageId;
    private String refType;
    private Long refId;
    private String refDesc;
    private Date createTime;
    public Long getId() { return id; }
    public void setId(Long value) { id = value; }
    public Long getMessageId() { return messageId; }
    public void setMessageId(Long value) { messageId = value; }
    public String getRefType() { return refType; }
    public void setRefType(String value) { refType = value; }
    public Long getRefId() { return refId; }
    public void setRefId(Long value) { refId = value; }
    public String getRefDesc() { return refDesc; }
    public void setRefDesc(String value) { refDesc = value; }
    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date value) { createTime = value; }
}
