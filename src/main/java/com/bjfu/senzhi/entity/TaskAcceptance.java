package com.bjfu.senzhi.entity;

/** 成员8：task_acceptance。写入时由服务层重建可信字段。 */
public class TaskAcceptance {
    private Long id;
    private Long taskId;
    private Integer planVersion;
    private Long userId;
    private String result;
    private String opinion;
    private String evidenceJson;
    private java.util.Date createTime;
    private java.util.Date updateTime;
    private Integer deleted;
    public Long getId() { return id; }
    public void setId(Long value) { this.id = value; }
    public Long getTaskId() { return taskId; }
    public void setTaskId(Long value) { this.taskId = value; }
    public Integer getPlanVersion() { return planVersion; }
    public void setPlanVersion(Integer value) { this.planVersion = value; }
    public Long getUserId() { return userId; }
    public void setUserId(Long value) { this.userId = value; }
    public String getResult() { return result; }
    public void setResult(String value) { this.result = value; }
    public String getOpinion() { return opinion; }
    public void setOpinion(String value) { this.opinion = value; }
    public String getEvidenceJson() { return evidenceJson; }
    public void setEvidenceJson(String value) { this.evidenceJson = value; }
    public java.util.Date getCreateTime() { return createTime; }
    public void setCreateTime(java.util.Date value) { this.createTime = value; }
    public java.util.Date getUpdateTime() { return updateTime; }
    public void setUpdateTime(java.util.Date value) { this.updateTime = value; }
    public Integer getDeleted() { return deleted; }
    public void setDeleted(Integer value) { this.deleted = value; }
    public String getStatusLabel() { return com.bjfu.senzhi.util.StatusDict.label(com.bjfu.senzhi.util.StatusDict.ACCEPTANCE, result); }
}
