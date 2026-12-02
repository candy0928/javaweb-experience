package com.bjfu.senzhi.dto;

import com.bjfu.senzhi.util.StatusDict;

import java.util.Date;

/**
 * 账号列表行（管理员账号列表用）。
 * 角色名由 SQL 的 GROUP_CONCAT 聚合而来，演示「一对多」查询的写法。
 */
public class UserRow {

    private Long id;
    private String account;
    private String realName;
    private String status;
    /** 逗号分隔的角色名，如「超级管理员」或「注册用户,专家」 */
    private String roleNames;
    /** 1 表示该账号拥有超级管理员角色（用于前端置灰越权操作） */
    private Integer isSuper;
    private Date lastLoginTime;

    public UserRow() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getAccount() {
        return account;
    }

    public void setAccount(String account) {
        this.account = account;
    }

    public String getRealName() {
        return realName;
    }

    public void setRealName(String realName) {
        this.realName = realName;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    /** JSP 用 ${u.statusLabel} 显示「正常/已禁用」，不写 if-else */
    public String getStatusLabel() {
        return StatusDict.label(StatusDict.USER, status);
    }

    public String getRoleNames() {
        return roleNames;
    }

    public void setRoleNames(String roleNames) {
        this.roleNames = roleNames;
    }

    public Integer getIsSuper() {
        return isSuper;
    }

    public void setIsSuper(Integer isSuper) {
        this.isSuper = isSuper;
    }

    public Date getLastLoginTime() {
        return lastLoginTime;
    }

    public void setLastLoginTime(Date lastLoginTime) {
        this.lastLoginTime = lastLoginTime;
    }
}
