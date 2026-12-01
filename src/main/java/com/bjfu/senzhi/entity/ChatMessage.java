package com.bjfu.senzhi.entity;

import java.util.Date;

public class ChatMessage {
    private Long id;
    private Long sessionId;
    private String msgType;
    private String content;
    private String answerMode;
    private Date createTime;
    public Long getId() { return id; }
    public void setId(Long value) { id = value; }
    public Long getSessionId() { return sessionId; }
    public void setSessionId(Long value) { sessionId = value; }
    public String getMsgType() { return msgType; }
    public void setMsgType(String value) { msgType = value; }
    public String getContent() { return content; }
    public void setContent(String value) { content = value; }
    public String getAnswerMode() { return answerMode; }
    public void setAnswerMode(String value) { answerMode = value; }
    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date value) { createTime = value; }
}
