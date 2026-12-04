package com.bjfu.senzhi.entity;

import com.bjfu.senzhi.util.StatusDict;
import com.fasterxml.jackson.annotation.JsonFormat;

import java.util.Date;
import java.util.List;

/**
 * 调查项目（survey_project）—— 成员7 · 任务包E。
 *
 * <p>对应任务书"按调查项目组织作业任务"：一个项目属于一个承担单位（org_id），
 * 由一位负责人（leader_id）牵头，下面挂若干作业区（经 project_area 关联）。</p>
 *
 * <p>字段来源：{@code sql/01-schema.sql} 的 {@code survey_project}，
 * 审计字段与 {@code SysOrg} 保持同一口径（create_by/create_time/update_by/update_time/deleted）。</p>
 */
public class SurveyProject {

    /* ==================== 表字段 ==================== */

    private Long id;
    /** 项目编号，如 PRJ-2026-001，全库唯一（uk_project_code） */
    private String projectCode;
    private String projectName;
    /** 承担单位（逻辑外键 sys_org.id） */
    private Long orgId;
    /** 项目负责人（逻辑外键 sys_user.id），可空 */
    private Long leaderId;
    /**
     * 开始日期。
     *
     * <p>页面提交的是 {@code yyyy-MM-dd}（{@code <input type="date">}），而 Jackson 默认只认
     * 时间戳 / ISO8601 完整格式，所以这里显式声明格式；返回 JSON 时也按这个格式输出，
     * 前端拿到的就是 {@code "2026-03-01"}，不用再格式化。</p>
     */
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startDate;

    /** 结束日期，格式同上 */
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endDate;
    /** ACTIVE 进行中 / INACTIVE 已停用（StatusDict.PROJECT） */
    private String status;
    private String description;
    private Long createBy;
    private Date createTime;
    private Long updateBy;
    private Date updateTime;
    private Integer deleted;

    /* ==================== 只读展示字段（SQL 关联带出，不参与写入） ==================== */

    private String orgName;
    private String leaderName;
    /** 已绑定的作业区数量 */
    private Integer areaCount;
    /** 该单位下可选的作业区 id 列表（编辑页回显勾选用） */
    private List<Long> areaIds;
    /** 该项目下未删除的野外任务数量（停用/删除前检查用） */
    private Integer taskCount;

    /** 页面直接用的中文状态名 */
    public String getStatusLabel() {
        return StatusDict.label(StatusDict.PROJECT, status);
    }

    /* ==================== getter / setter ==================== */

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getProjectCode() { return projectCode; }
    public void setProjectCode(String projectCode) { this.projectCode = projectCode; }

    public String getProjectName() { return projectName; }
    public void setProjectName(String projectName) { this.projectName = projectName; }

    public Long getOrgId() { return orgId; }
    public void setOrgId(Long orgId) { this.orgId = orgId; }

    public Long getLeaderId() { return leaderId; }
    public void setLeaderId(Long leaderId) { this.leaderId = leaderId; }

    public Date getStartDate() { return startDate; }
    public void setStartDate(Date startDate) { this.startDate = startDate; }

    public Date getEndDate() { return endDate; }
    public void setEndDate(Date endDate) { this.endDate = endDate; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Long getCreateBy() { return createBy; }
    public void setCreateBy(Long createBy) { this.createBy = createBy; }

    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }

    public Long getUpdateBy() { return updateBy; }
    public void setUpdateBy(Long updateBy) { this.updateBy = updateBy; }

    public Date getUpdateTime() { return updateTime; }
    public void setUpdateTime(Date updateTime) { this.updateTime = updateTime; }

    public Integer getDeleted() { return deleted; }
    public void setDeleted(Integer deleted) { this.deleted = deleted; }

    public String getOrgName() { return orgName; }
    public void setOrgName(String orgName) { this.orgName = orgName; }

    public String getLeaderName() { return leaderName; }
    public void setLeaderName(String leaderName) { this.leaderName = leaderName; }

    public Integer getAreaCount() { return areaCount; }
    public void setAreaCount(Integer areaCount) { this.areaCount = areaCount; }

    public List<Long> getAreaIds() { return areaIds; }
    public void setAreaIds(List<Long> areaIds) { this.areaIds = areaIds; }

    public Integer getTaskCount() { return taskCount; }
    public void setTaskCount(Integer taskCount) { this.taskCount = taskCount; }
}
