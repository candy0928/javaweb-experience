package com.bjfu.senzhi.entity;

/** 成员8：observation。写入时由服务层重建可信字段。 */
public class Observation {
    private String exceptionReason;
    public String getExceptionReason(){return exceptionReason;}
    public void setExceptionReason(String v){exceptionReason=v;}
    private Long individualId;
    // 表单命令字段，不持久化；可信单位、操作人仍由服务端重建。
    private String individualMode;
    private String individualName;
    private String individualFeatures;
    public Long getIndividualId(){return individualId;}
    public void setIndividualId(Long v){individualId=v;}
    public String getIndividualMode(){return individualMode;}
    public void setIndividualMode(String v){individualMode=v;}
    public String getIndividualName(){return individualName;}
    public void setIndividualName(String v){individualName=v;}
    public String getIndividualFeatures(){return individualFeatures;}
    public void setIndividualFeatures(String v){individualFeatures=v;}
    private Long id;
    private Long userId;
    private Long orgId;
    private Long taskId;
    private Long workAreaId;
    private Long surveySiteId;
    private Long pointId;
    private Long flightId;
    private Integer planVersion;
    private Long speciesId;
    private String tentativeName;
    private java.util.Date observedAt;
    private Integer quantity;
    private String habitat;
    private String description;
    private Double longitude;
    private Double latitude;
    private String coordinateSystem;
    private String locationSource;
    private String sourceType;
    private Long sourceId;
    private String publicScope;
    private String status;
    private java.util.Date createTime;
    private java.util.Date updateTime;
    private Integer deleted;
    public Long getId() { return id; }
    public void setId(Long value) { this.id = value; }
    public Long getUserId() { return userId; }
    public void setUserId(Long value) { this.userId = value; }
    public Long getOrgId() { return orgId; }
    public void setOrgId(Long value) { this.orgId = value; }
    public Long getTaskId() { return taskId; }
    public void setTaskId(Long value) { this.taskId = value; }
    public Long getWorkAreaId() { return workAreaId; }
    public void setWorkAreaId(Long value) { this.workAreaId = value; }
    public Long getSurveySiteId() { return surveySiteId; }
    public void setSurveySiteId(Long value) { this.surveySiteId = value; }
    public Long getPointId() { return pointId; }
    public void setPointId(Long value) { this.pointId = value; }
    public Long getFlightId() { return flightId; }
    public void setFlightId(Long value) { this.flightId = value; }
    public Integer getPlanVersion() { return planVersion; }
    public void setPlanVersion(Integer value) { this.planVersion = value; }
    public Long getSpeciesId() { return speciesId; }
    public void setSpeciesId(Long value) { this.speciesId = value; }
    public String getTentativeName() { return tentativeName; }
    public void setTentativeName(String value) { this.tentativeName = value; }
    public java.util.Date getObservedAt() { return observedAt; }
    public void setObservedAt(java.util.Date value) { this.observedAt = value; }
    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer value) { this.quantity = value; }
    public String getHabitat() { return habitat; }
    public void setHabitat(String value) { this.habitat = value; }
    public String getDescription() { return description; }
    public void setDescription(String value) { this.description = value; }
    public Double getLongitude() { return longitude; }
    public void setLongitude(Double value) { this.longitude = value; }
    public Double getLatitude() { return latitude; }
    public void setLatitude(Double value) { this.latitude = value; }
    public String getCoordinateSystem() { return coordinateSystem; }
    public void setCoordinateSystem(String value) { this.coordinateSystem = value; }
    public String getLocationSource() { return locationSource; }
    public void setLocationSource(String value) { this.locationSource = value; }
    public String getSourceType() { return sourceType; }
    public void setSourceType(String value) { this.sourceType = value; }
    public Long getSourceId() { return sourceId; }
    public void setSourceId(Long value) { this.sourceId = value; }
    public String getPublicScope() { return publicScope; }
    public void setPublicScope(String value) { this.publicScope = value; }
    public String getStatus() { return status; }
    public void setStatus(String value) { this.status = value; }
    public java.util.Date getCreateTime() { return createTime; }
    public void setCreateTime(java.util.Date value) { this.createTime = value; }
    public java.util.Date getUpdateTime() { return updateTime; }
    public void setUpdateTime(java.util.Date value) { this.updateTime = value; }
    public Integer getDeleted() { return deleted; }
    public void setDeleted(Integer value) { this.deleted = value; }
    public String getStatusLabel() { return com.bjfu.senzhi.util.StatusDict.label(com.bjfu.senzhi.util.StatusDict.OBSERVATION, status); }
}
