package com.bjfu.senzhi.entity;

/** 成员8：task_plan_point。写入时由服务层重建可信字段。 */
public class TaskPlanPoint {
    private Long id;
    private Long taskId;
    private Integer planVersion;
    private String name;
    private String pointType;
    private Integer sortNo;
    private Double longitude;
    private Double latitude;
    private Integer requiredFlag;
    private Double arrivalRadius;
    private Integer minPhotos;
    private String instructions;
    private java.util.Date createTime;
    private java.util.Date updateTime;
    private Integer deleted;
    public Long getId() { return id; }
    public void setId(Long value) { this.id = value; }
    public Long getTaskId() { return taskId; }
    public void setTaskId(Long value) { this.taskId = value; }
    public Integer getPlanVersion() { return planVersion; }
    public void setPlanVersion(Integer value) { this.planVersion = value; }
    public String getName() { return name; }
    public void setName(String value) { this.name = value; }
    public String getPointType() { return pointType; }
    public void setPointType(String value) { this.pointType = value; }
    public Integer getSortNo() { return sortNo; }
    public void setSortNo(Integer value) { this.sortNo = value; }
    public Double getLongitude() { return longitude; }
    public void setLongitude(Double value) { this.longitude = value; }
    public Double getLatitude() { return latitude; }
    public void setLatitude(Double value) { this.latitude = value; }
    public Integer getRequiredFlag() { return requiredFlag; }
    public void setRequiredFlag(Integer value) { this.requiredFlag = value; }
    public Double getArrivalRadius() { return arrivalRadius; }
    public void setArrivalRadius(Double value) { this.arrivalRadius = value; }
    public Integer getMinPhotos() { return minPhotos; }
    public void setMinPhotos(Integer value) { this.minPhotos = value; }
    public String getInstructions() { return instructions; }
    public void setInstructions(String value) { this.instructions = value; }
    public java.util.Date getCreateTime() { return createTime; }
    public void setCreateTime(java.util.Date value) { this.createTime = value; }
    public java.util.Date getUpdateTime() { return updateTime; }
    public void setUpdateTime(java.util.Date value) { this.updateTime = value; }
    public Integer getDeleted() { return deleted; }
    public void setDeleted(Integer value) { this.deleted = value; }
    public String getStatusLabel() { return com.bjfu.senzhi.util.StatusDict.label(com.bjfu.senzhi.util.StatusDict.POINT_TYPE, pointType); }
}
