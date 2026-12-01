package com.bjfu.senzhi.entity;

/** 成员8：point_check。写入时由服务层重建可信字段。 */
public class PointCheck {
    private Long id;
    private Long taskId;
    private Long pointId;
    private Integer planVersion;
    private Long userId;
    private Double longitude;
    private Double latitude;
    private String coordinateSystem;
    private String locationSource;
    private Double accuracy;
    private java.util.Date locatedAt;
    private Double distanceMeters;
    private String result;
    private String reason;
    private Long approvedBy;
    private String approvalReason;
    private java.util.Date createTime;
    private java.util.Date updateTime;
    private Integer deleted;
    public Long getId() { return id; }
    public void setId(Long value) { this.id = value; }
    public Long getTaskId() { return taskId; }
    public void setTaskId(Long value) { this.taskId = value; }
    public Long getPointId() { return pointId; }
    public void setPointId(Long value) { this.pointId = value; }
    public Integer getPlanVersion() { return planVersion; }
    public void setPlanVersion(Integer value) { this.planVersion = value; }
    public Long getUserId() { return userId; }
    public void setUserId(Long value) { this.userId = value; }
    public Double getLongitude() { return longitude; }
    public void setLongitude(Double value) { this.longitude = value; }
    public Double getLatitude() { return latitude; }
    public void setLatitude(Double value) { this.latitude = value; }
    public String getCoordinateSystem() { return coordinateSystem; }
    public void setCoordinateSystem(String value) { this.coordinateSystem = value; }
    public String getLocationSource() { return locationSource; }
    public void setLocationSource(String value) { this.locationSource = value; }
    public Double getAccuracy() { return accuracy; }
    public void setAccuracy(Double value) { this.accuracy = value; }
    public java.util.Date getLocatedAt() { return locatedAt; }
    public void setLocatedAt(java.util.Date value) { this.locatedAt = value; }
    public Double getDistanceMeters() { return distanceMeters; }
    public void setDistanceMeters(Double value) { this.distanceMeters = value; }
    public String getResult() { return result; }
    public void setResult(String value) { this.result = value; }
    public String getReason() { return reason; }
    public void setReason(String value) { this.reason = value; }
    public Long getApprovedBy() { return approvedBy; }
    public void setApprovedBy(Long value) { this.approvedBy = value; }
    public String getApprovalReason() { return approvalReason; }
    public void setApprovalReason(String value) { this.approvalReason = value; }
    public java.util.Date getCreateTime() { return createTime; }
    public void setCreateTime(java.util.Date value) { this.createTime = value; }
    public java.util.Date getUpdateTime() { return updateTime; }
    public void setUpdateTime(java.util.Date value) { this.updateTime = value; }
    public Integer getDeleted() { return deleted; }
    public void setDeleted(Integer value) { this.deleted = value; }
    public String getStatusLabel() { return com.bjfu.senzhi.util.StatusDict.label(com.bjfu.senzhi.util.StatusDict.CHECK_RESULT, result); }
}
