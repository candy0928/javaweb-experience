package com.bjfu.senzhi.entity;

import com.bjfu.senzhi.util.StatusDict;

import java.util.Date;

/**
 * 单位实体，对应表 {@code sys_org}（成员7 · 单位与作业区管理）。
 *
 * <p><b>表归属</b>：{@code sys_org} / {@code sys_org_member} 由成员1 建表与授权，
 * 业务写入归成员7（见 {@code 成员1/2026-12-01/字段字典.md} 第 276 行）。
 * 所以本模块只做"增改查 + 启停"，不动表结构，也不碰 {@code sys_user}。</p>
 *
 * <p><b>为什么不提供删除</b>：单位下面挂着成员、项目、作业区，一旦物理删除，
 * 这些行的 {@code org_id} 就指空了；按《批量删除规范》"有历史关联只能停用"，
 * 所以这里只做停用 / 启用，不给删除按钮。</p>
 */
public class SysOrg {

    private Long id;
    /** 单位名称，唯一键 uk_org_name */
    private String orgName;
    /** 单位编号，如 ORG-BJFU-LX */
    private String orgCode;
    /** 简介 */
    private String intro;
    /** 联系方式 */
    private String contact;
    /** ACTIVE 启用 / INACTIVE 停用 */
    private String status;
    private Long createBy;
    private Date createTime;
    private Date updateTime;
    private Integer deleted;

    /* ==================== 只读统计（列表 LEFT JOIN 出来，不入库） ==================== */

    /** 在岗成员数（sys_org_member.status='ACTIVE'） */
    private Integer memberCount;
    /** 未删除的作业区数（work_area.node_type='AREA'） */
    private Integer areaCount;

    /* ==================== 给 JSP 直接用的中文标签 ==================== */

    public String getStatusLabel() {
        return StatusDict.label(StatusDict.ORG, status);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getOrgName() { return orgName; }
    public void setOrgName(String orgName) { this.orgName = orgName; }

    public String getOrgCode() { return orgCode; }
    public void setOrgCode(String orgCode) { this.orgCode = orgCode; }

    public String getIntro() { return intro; }
    public void setIntro(String intro) { this.intro = intro; }

    public String getContact() { return contact; }
    public void setContact(String contact) { this.contact = contact; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Long getCreateBy() { return createBy; }
    public void setCreateBy(Long createBy) { this.createBy = createBy; }

    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }

    public Date getUpdateTime() { return updateTime; }
    public void setUpdateTime(Date updateTime) { this.updateTime = updateTime; }

    public Integer getDeleted() { return deleted; }
    public void setDeleted(Integer deleted) { this.deleted = deleted; }

    public Integer getMemberCount() { return memberCount; }
    public void setMemberCount(Integer memberCount) { this.memberCount = memberCount; }

    public Integer getAreaCount() { return areaCount; }
    public void setAreaCount(Integer areaCount) { this.areaCount = areaCount; }
}
