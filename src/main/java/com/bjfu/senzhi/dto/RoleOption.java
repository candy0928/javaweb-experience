package com.bjfu.senzhi.dto;

/** 角色下拉/复选框选项 */
public class RoleOption {
    private Long id;
    private String roleCode;
    private String roleName;
    private Integer isSuper;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getRoleCode() { return roleCode; }
    public void setRoleCode(String roleCode) { this.roleCode = roleCode; }
    public String getRoleName() { return roleName; }
    public void setRoleName(String roleName) { this.roleName = roleName; }
    public Integer getIsSuper() { return isSuper; }
    public void setIsSuper(Integer isSuper) { this.isSuper = isSuper; }
}
