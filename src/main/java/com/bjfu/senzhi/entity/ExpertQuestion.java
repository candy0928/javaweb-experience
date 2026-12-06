package com.bjfu.senzhi.entity;

import com.bjfu.senzhi.util.StatusDict;
/** 成员5专家问题；后两项为只读姓名投影，不新增数据库列。 */
public class ExpertQuestion {
    private Long version;
    /** 只读历史条数投影，用于拒绝跨轮次的旧表单，不新增数据库列。 */
    public Long getVersion(){return version;}
    public void setVersion(Long value){version=value;}
    private Long id;
    private String questionNo;
    private Long askerId;
    private Long expertId;
    private String direction;
    private String title;
    private String background;
    private String status;
    private Integer isPublic;
    private Long fromChatMsgId;
    private String sourceType;
    private java.util.Date createTime;
    private java.util.Date updateTime;
    private Integer deleted;
    private String askerName;
    private String expertName;
    public Long getId() { return id; }
    public void setId(Long value) { id=value; }
    public String getQuestionNo() { return questionNo; }
    public void setQuestionNo(String value) { questionNo=value; }
    public Long getAskerId() { return askerId; }
    public void setAskerId(Long value) { askerId=value; }
    public Long getExpertId() { return expertId; }
    public void setExpertId(Long value) { expertId=value; }
    public String getDirection() { return direction; }
    public void setDirection(String value) { direction=value; }
    public String getTitle() { return title; }
    public void setTitle(String value) { title=value; }
    public String getBackground() { return background; }
    public void setBackground(String value) { background=value; }
    public String getStatus() { return status; }
    public void setStatus(String value) { status=value; }
    public Integer getIsPublic() { return isPublic; }
    public void setIsPublic(Integer value) { isPublic=value; }
    public Long getFromChatMsgId() { return fromChatMsgId; }
    public void setFromChatMsgId(Long value) { fromChatMsgId=value; }
    public String getSourceType() { return sourceType; }
    public void setSourceType(String value) { sourceType=value; }
    public java.util.Date getCreateTime() { return createTime; }
    public void setCreateTime(java.util.Date value) { createTime=value; }
    public java.util.Date getUpdateTime() { return updateTime; }
    public void setUpdateTime(java.util.Date value) { updateTime=value; }
    public Integer getDeleted() { return deleted; }
    public void setDeleted(Integer value) { deleted=value; }
    public String getAskerName() { return askerName; }
    public void setAskerName(String value) { askerName=value; }
    public String getExpertName() { return expertName; }
    public void setExpertName(String value) { expertName=value; }
    public String getStatusLabel() { return StatusDict.label(StatusDict.QUESTION,status); }
}
