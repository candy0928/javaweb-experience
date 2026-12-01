package com.bjfu.senzhi.entity;

/** 成员8：task_plan_line。写入时由服务层重建可信字段。 */
public class TaskPlanLine {
    private Long id;
    private Long taskId;
    private Integer planVersion;
    private String name;
    private String coordinatesJson;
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
    public String getCoordinatesJson() { return coordinatesJson; }
    public void setCoordinatesJson(String value) { this.coordinatesJson = value; }
    public java.util.Date getCreateTime() { return createTime; }
    public void setCreateTime(java.util.Date value) { this.createTime = value; }
    public java.util.Date getUpdateTime() { return updateTime; }
    public void setUpdateTime(java.util.Date value) { this.updateTime = value; }
    public Integer getDeleted() { return deleted; }
    public void setDeleted(Integer value) { this.deleted = value; }
}
