package com.bjfu.senzhi.entity;

/** 批准的expert_profile十一字段，无deleted，不允许删除。 */
public class ExpertProfile {
    private Long id;
    private Long userId;
    private String direction;
    private String intro;
    private Long proofFileId;
    private String certStatus;
    private String auditOpinion;
    private Long auditBy;
    private java.util.Date auditTime;
    private java.util.Date createTime;
    private java.util.Date updateTime;
    public Long getId() { return id; }
    public void setId(Long value) { id=value; }
    public Long getUserId() { return userId; }
    public void setUserId(Long value) { userId=value; }
    public String getDirection() { return direction; }
    public void setDirection(String value) { direction=value; }
    public String getIntro() { return intro; }
    public void setIntro(String value) { intro=value; }
    public Long getProofFileId() { return proofFileId; }
    public void setProofFileId(Long value) { proofFileId=value; }
    public String getCertStatus() { return certStatus; }
    public void setCertStatus(String value) { certStatus=value; }
    public String getAuditOpinion() { return auditOpinion; }
    public void setAuditOpinion(String value) { auditOpinion=value; }
    public Long getAuditBy() { return auditBy; }
    public void setAuditBy(Long value) { auditBy=value; }
    public java.util.Date getAuditTime() { return auditTime; }
    public void setAuditTime(java.util.Date value) { auditTime=value; }
    public java.util.Date getCreateTime() { return createTime; }
    public void setCreateTime(java.util.Date value) { createTime=value; }
    public java.util.Date getUpdateTime() { return updateTime; }
    public void setUpdateTime(java.util.Date value) { updateTime=value; }
}
