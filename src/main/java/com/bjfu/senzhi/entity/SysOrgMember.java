package com.bjfu.senzhi.entity;

import com.bjfu.senzhi.util.StatusDict;

import java.util.Date;

/**
 * 单位成员实体，对应表 {@code sys_org_member}（成员7 · 单位与作业区管理）。
 *
 * <p>一行 = "某用户在某单位担任某职务"。唯一键 {@code uk_org_member(org_id,user_id)}：
 * 同一个人在同一单位只会有一行，离开再回来是<b>改状态</b>而不是插新行，
 * 这样 {@code join_time} 与历史就都保住了。</p>
 *
 * <p><b>业务上的"移出"= 把 status 改成 LEFT</b>，不做物理删、也不置 deleted：
 * 成员关系是审计信息（谁什么时候在哪个单位待过），按《批量删除规范》属 A/C 类。</p>
 */
public class SysOrgMember {

    private Long id;
    private Long orgId;
    private Long userId;
    /** 职务，自由文本：单位管理者 / 作业人员 / 其他成员（不影响权限，权限来自角色） */
    private String duty;
    /** ACTIVE 在岗 / LEFT 已离岗（字典域 ORG_MEMBER） */
    private String status;
    private Date joinTime;
    private Long createBy;
    private Date createTime;
    private Integer deleted;

    /* ==================== 只读：JOIN sys_user 带出来，用于列表显示 ==================== */

    private String account;
    private String realName;
    private String email;
    private String phone;
    /** 用户账号状态 ENABLED / DISABLED（sys_user.status） */
    private String userStatus;
    /** 所属单位名称（成员页回显用） */
    private String orgName;

    /* ==================== 给 JSP 直接用的中文标签 ==================== */

    public String getStatusLabel() {
        return StatusDict.label(StatusDict.ORG_MEMBER, status);
    }

    /** 账号被禁用时，列表上要能一眼看出来"这个人在岗但登不进来" */
    public String getUserStatusLabel() {
        if (userStatus == null) {
            return "";
        }
        return "ENABLED".equals(userStatus) ? "正常" : "已禁用";
    }

    public boolean isActive() {
        return "ACTIVE".equals(status);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getOrgId() { return orgId; }
    public void setOrgId(Long orgId) { this.orgId = orgId; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getDuty() { return duty; }
    public void setDuty(String duty) { this.duty = duty; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Date getJoinTime() { return joinTime; }
    public void setJoinTime(Date joinTime) { this.joinTime = joinTime; }

    public Long getCreateBy() { return createBy; }
    public void setCreateBy(Long createBy) { this.createBy = createBy; }

    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }

    public Integer getDeleted() { return deleted; }
    public void setDeleted(Integer deleted) { this.deleted = deleted; }

    public String getAccount() { return account; }
    public void setAccount(String account) { this.account = account; }

    public String getRealName() { return realName; }
    public void setRealName(String realName) { this.realName = realName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getUserStatus() { return userStatus; }
    public void setUserStatus(String userStatus) { this.userStatus = userStatus; }

    public String getOrgName() { return orgName; }
    public void setOrgName(String orgName) { this.orgName = orgName; }
}
