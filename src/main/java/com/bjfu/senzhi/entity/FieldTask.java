package com.bjfu.senzhi.entity;

/** 成员8：field_task。写入时由服务层重建可信字段。 */
public class FieldTask {
    private Long revisionOf;
    public Long getRevisionOf() { return revisionOf; }
    public void setRevisionOf(Long value) { revisionOf=value; }
    private Long id;
    private String taskNo;
    private String name;
    private Long projectId;
    private Long orgId;
    private Long workAreaId;
    private Long surveySiteId;
    private Long speciesId;
    private Long createBy;
    private Long leaderId;
    private Long executorId;
    private String execType;
    private String priority;
    private String objective;
    private String requirements;
    private java.util.Date startTime;
    private java.util.Date endTime;
    private String status;
    private Integer planVersion;
    private String boundaryJson;
    private String planSnapshot;
    private String summary;
    private Double maxAccuracy;
    private Integer minAudio;
    private Integer version;
    private java.util.Date createTime;
    private java.util.Date updateTime;
    private Integer deleted;
    public Long getId() { return id; }
    public void setId(Long value) { this.id = value; }
    public String getTaskNo() { return taskNo; }
    public void setTaskNo(String value) { this.taskNo = value; }
    public String getName() { return name; }
    public void setName(String value) { this.name = value; }
    public Long getProjectId() { return projectId; }
    public void setProjectId(Long value) { this.projectId = value; }
    public Long getOrgId() { return orgId; }
    public void setOrgId(Long value) { this.orgId = value; }
    public Long getWorkAreaId() { return workAreaId; }
    public void setWorkAreaId(Long value) { this.workAreaId = value; }
    public Long getSurveySiteId() { return surveySiteId; }
    public void setSurveySiteId(Long value) { this.surveySiteId = value; }
    public Long getSpeciesId() { return speciesId; }
    public void setSpeciesId(Long value) { this.speciesId = value; }
    public Long getCreateBy() { return createBy; }
    public void setCreateBy(Long value) { this.createBy = value; }
    public Long getLeaderId() { return leaderId; }
    public void setLeaderId(Long value) { this.leaderId = value; }
    public Long getExecutorId() { return executorId; }
    public void setExecutorId(Long value) { this.executorId = value; }
    public String getExecType() { return execType; }
    public void setExecType(String value) { this.execType = value; }
    public String getPriority() { return priority; }
    public void setPriority(String value) { this.priority = value; }
    public String getObjective() { return objective; }
    public void setObjective(String value) { this.objective = value; }
    public String getRequirements() { return requirements; }
    public void setRequirements(String value) { this.requirements = value; }
    public java.util.Date getStartTime() { return startTime; }
    public void setStartTime(java.util.Date value) { this.startTime = value; }
    public java.util.Date getEndTime() { return endTime; }
    public void setEndTime(java.util.Date value) { this.endTime = value; }
    public String getStatus() { return status; }
    public void setStatus(String value) { this.status = value; }
    public Integer getPlanVersion() { return planVersion; }
    public void setPlanVersion(Integer value) { this.planVersion = value; }
    public String getBoundaryJson() { return boundaryJson; }
    public void setBoundaryJson(String value) { this.boundaryJson = value; }
    public String getPlanSnapshot() { return planSnapshot; }
    public void setPlanSnapshot(String value) { this.planSnapshot = value; }
    public String getSummary() { return summary; }
    public void setSummary(String value) { this.summary = value; }
    public Double getMaxAccuracy() { return maxAccuracy; }
    public void setMaxAccuracy(Double value) { this.maxAccuracy = value; }
    public Integer getMinAudio() { return minAudio; }
    public void setMinAudio(Integer value) { this.minAudio = value; }
    public Integer getVersion() { return version; }
    public void setVersion(Integer value) { this.version = value; }
    public java.util.Date getCreateTime() { return createTime; }
    public void setCreateTime(java.util.Date value) { this.createTime = value; }
    public java.util.Date getUpdateTime() { return updateTime; }
    public void setUpdateTime(java.util.Date value) { this.updateTime = value; }
    public Integer getDeleted() { return deleted; }
    public void setDeleted(Integer value) { this.deleted = value; }
    public String getStatusLabel() { return com.bjfu.senzhi.util.StatusDict.label(com.bjfu.senzhi.util.StatusDict.TASK, status); }
}
