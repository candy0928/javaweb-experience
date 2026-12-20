package com.bjfu.senzhi.entity;

import com.bjfu.senzhi.util.StatusDict;

import java.util.Date;

/**
 * 用户实体（JavaBean，对应 sys_user 表）
 *
 * <p>课程知识点：JSP 与 JavaBean —— 本类必须保留无参构造 + getter/setter，
 * 以便在 JSP 中用 EL（${user.realName}）直接取值。</p>
 */
public class SysUser {
	//私有成员变量
    private Long id;
    private String account;
    /** 密码摘要，绝不返回给前端、不写日志 */
    private String passwordHash;
    private String realName;
    private String email;
    private String phone;
    private String status;
    private String securityQuestion;
    private String securityAnswerHash;
    private Integer loginFailCnt;
    private Date lastLoginTime;
    private Date createTime;
    /** 创建人（注册时填自己） */
    private Long createBy;
    //无参构造
    public SysUser() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }
    //提供对应的getter和set方法 get取值 set赋值
    public String getAccount() {
        return account;
    }

    public void setAccount(String account) {
        this.account = account;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getRealName() {
        return realName;
    }

    public void setRealName(String realName) {
        this.realName = realName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    /**
     * JSP 里直接 ${user.statusLabel} 显示「正常/已禁用/已锁定」，
     * 页面里不用再写 if-else 翻译状态。
     */
    public String getStatusLabel() {
        return StatusDict.label(StatusDict.USER, status);
    }

    public String getSecurityQuestion() {
        return securityQuestion;
    }

    public void setSecurityQuestion(String securityQuestion) {
        this.securityQuestion = securityQuestion;
    }

    public Integer getLoginFailCnt() {
        return loginFailCnt;
    }

    public void setLoginFailCnt(Integer loginFailCnt) {
        this.loginFailCnt = loginFailCnt;
    }

    public Date getLastLoginTime() {
        return lastLoginTime;
    }

    public void setLastLoginTime(Date lastLoginTime) {
        this.lastLoginTime = lastLoginTime;
    }

    public Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }

    public Long getCreateBy() {
        return createBy;
    }

    public void setCreateBy(Long createBy) {
        this.createBy = createBy;
    }

    @Override
    public String toString() {
        // 注意：不输出 passwordHash，避免日志泄漏
        return "SysUser{id=" + id + ", account='" + account + "', realName='" + realName
                + "', status='" + status + "'}";
    }

    public String getSecurityAnswerHash() {
        return securityAnswerHash;
    }

    public void setSecurityAnswerHash(String securityAnswerHash) {
        this.securityAnswerHash = securityAnswerHash;
    }
}
