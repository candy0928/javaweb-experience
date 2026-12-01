package com.bjfu.senzhi.entity;

/** 成员8：task_flight_log。写入时由服务层重建可信字段。 */
public class TaskFlightLog {
    private Long id;
    private Long taskId;
    private Integer planVersion;
    private Long userId;
    private String flightNo;
    private java.util.Date startTime;
    private java.util.Date endTime;
    private String status;
    private String notes;
    private String exceptionReason;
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
    public String getFlightNo() { return flightNo; }
    public void setFlightNo(String value) { this.flightNo = value; }
    public java.util.Date getStartTime() { return startTime; }
    public void setStartTime(java.util.Date value) { this.startTime = value; }
    public java.util.Date getEndTime() { return endTime; }
    public void setEndTime(java.util.Date value) { this.endTime = value; }
    public String getStatus() { return status; }
    public void setStatus(String value) { this.status = value; }
    public String getNotes() { return notes; }
    public void setNotes(String value) { this.notes = value; }
    public String getExceptionReason() { return exceptionReason; }
    public void setExceptionReason(String value) { this.exceptionReason = value; }
    public java.util.Date getCreateTime() { return createTime; }
    public void setCreateTime(java.util.Date value) { this.createTime = value; }
    public java.util.Date getUpdateTime() { return updateTime; }
    public void setUpdateTime(java.util.Date value) { this.updateTime = value; }
    public Integer getDeleted() { return deleted; }
    public void setDeleted(Integer value) { this.deleted = value; }
    public String getStatusLabel() { return com.bjfu.senzhi.util.StatusDict.label(com.bjfu.senzhi.util.StatusDict.FLIGHT, status); }
}
