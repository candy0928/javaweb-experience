package com.bjfu.senzhi.entity;

import com.bjfu.senzhi.util.StatusDict;

import java.util.Date;

/**
 * 作业区（区域 / 分区）实体，对应表 {@code work_area}。
 *
 * <p><b>为什么区域和分区共用一张表</b>：两者字段完全一样，只是"有没有父节点"。
 * 用 {@code parentId} 自关联 + {@code nodeType} 区分，比分两张表少一半 SQL。
 * {@code parentId == null} 是区域（AREA），否则是分区（ZONE）。</p>
 *
 * <p><b>边界怎么存</b>：统一用 GeoJSON（{@code boundaryGeojson}），坐标顺序是
 * {@code [经度, 纬度]}（和 GeoJSON 规范一致，别写成纬度在前）。
 * 圆形额外存中心点 + 半径，方便前端不用解析大段坐标就能画圆。</p>
 */
public class WorkArea {

    private Long id;
    /** 区域编码，如 WA-001；分区 WA-001-Z1 */
    private String areaCode;
    private String areaName;
    /** 所属单位，逻辑外键 sys_org.id */
    private Long orgId;
    /** 所属项目，逻辑外键 survey_project.id，可空 */
    private Long projectId;
    /** 所属项目名称（只读，来自 LEFT JOIN survey_project，不入库） */
    private String projectName;
    private Long parentId;
    /** AREA 区域 / ZONE 分区 */
    private String nodeType;
    /** POLYGON / RECTANGLE / CIRCLE */
    private String boundaryType;
    private String boundaryGeojson;
    private Double centerLng;
    private Double centerLat;
    private Double radiusM;
    /** 面积（平方米），服务端按坐标算出来回写 */
    private Double areaSize;
    /** ACTIVE 启用 / INACTIVE 停用 */
    private String status;
    private Integer versionNo;
    private String remark;
    private Long createBy;
    private Date createTime;
    private Long updateBy;
    private Date updateTime;
    private Integer deleted;
    /** 展示用：边界经纬度范围（由 boundaryGeojson 计算，不落库） */
    private String boundaryRangeText;

    /** 变更原因（只写版本表，不入 work_area 表） */
    private String changeReason;

    /* ==================== 给 JSP 直接用的中文标签 ==================== */

    /** 状态中文：启用 / 停用 */
    public String getStatusLabel() {
        return StatusDict.label(StatusDict.AREA, status);
    }

    /** 边界类型中文：多边形 / 矩形 / 圆形 */
    public String getBoundaryTypeLabel() {
        return StatusDict.label(StatusDict.BOUNDARY, boundaryType);
    }

    /**
     * 节点类型中文：区域 / 分区。
     *
     * <p>按组长 2026-12-01 裁定，本字段已登记进状态字典（域 {@code WORK_AREA_NODE}），
     * 页面只写 {@code ${wa.nodeTypeLabel}}，不要在 JSP 里写 if-else。</p>
     *
     * <p>域名字符串直接写在这里而不是引用常量：组长加的是 <b>StatusDict 里的域</b>，
     * 我这边的分支不一定拿到他的提交；写成字符串时字典没到位也不会编译失败，
     * 字典一到位自动变中文，不用再改这一行。下面保留兜底文案是为了"字典缺失时页面仍然可读"。</p>
     */
    public String getNodeTypeLabel() {
        String cn = StatusDict.label("WORK_AREA_NODE", nodeType);
        if (cn == null || cn.equals(nodeType)) {
            // 字典里还没有 WORK_AREA_NODE 这个域 → 退回内置文案
            return "ZONE".equals(nodeType) ? "分区" : "区域";
        }
        return cn;
    }

    /** 面积展示：小于 1 万平米用平方米，否则用公顷（保留两位） */
    public String getAreaSizeText() {
        if (areaSize == null || areaSize <= 0) {
            return "-";
        }
        if (areaSize < 10000) {
            return String.format("%.0f ㎡", areaSize);
        }
        return String.format("%.2f 公顷", areaSize / 10000.0);
    }

    /* ==================== getter / setter ==================== */

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getAreaCode() {
        return areaCode;
    }

    public void setAreaCode(String areaCode) {
        this.areaCode = areaCode;
    }

    public String getAreaName() {
        return areaName;
    }

    public void setAreaName(String areaName) {
        this.areaName = areaName;
    }

    public Long getOrgId() {
        return orgId;
    }

    public void setOrgId(Long orgId) {
        this.orgId = orgId;
    }

    public Long getProjectId() {
        return projectId;
    }

    public void setProjectId(Long projectId) {
        this.projectId = projectId;
    }

    public String getProjectName() {
        return projectName;
    }

    public void setProjectName(String projectName) {
        this.projectName = projectName;
    }

    public Long getParentId() {
        return parentId;
    }

    public void setParentId(Long parentId) {
        this.parentId = parentId;
    }

    public String getNodeType() {
        return nodeType;
    }

    public void setNodeType(String nodeType) {
        this.nodeType = nodeType;
    }

    public String getBoundaryType() {
        return boundaryType;
    }

    public void setBoundaryType(String boundaryType) {
        this.boundaryType = boundaryType;
    }

    public String getBoundaryGeojson() {
        return boundaryGeojson;
    }

    public void setBoundaryGeojson(String boundaryGeojson) {
        this.boundaryGeojson = boundaryGeojson;
    }

    public Double getCenterLng() {
        return centerLng;
    }

    public void setCenterLng(Double centerLng) {
        this.centerLng = centerLng;
    }

    public Double getCenterLat() {
        return centerLat;
    }

    public void setCenterLat(Double centerLat) {
        this.centerLat = centerLat;
    }

    public Double getRadiusM() {
        return radiusM;
    }

    public void setRadiusM(Double radiusM) {
        this.radiusM = radiusM;
    }

    public Double getAreaSize() {
        return areaSize;
    }

    public void setAreaSize(Double areaSize) {
        this.areaSize = areaSize;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Integer getVersionNo() {
        return versionNo;
    }

    public void setVersionNo(Integer versionNo) {
        this.versionNo = versionNo;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public Long getCreateBy() {
        return createBy;
    }

    public void setCreateBy(Long createBy) {
        this.createBy = createBy;
    }

    public Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }

    public Long getUpdateBy() {
        return updateBy;
    }

    public void setUpdateBy(Long updateBy) {
        this.updateBy = updateBy;
    }

    public Date getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(Date updateTime) {
        this.updateTime = updateTime;
    }

    public String getBoundaryRangeText() {
        return boundaryRangeText;
    }

    public void setBoundaryRangeText(String boundaryRangeText) {
        this.boundaryRangeText = boundaryRangeText;
    }

    public Integer getDeleted() {
        return deleted;
    }

    public void setDeleted(Integer deleted) {
        this.deleted = deleted;
    }

    public String getChangeReason() {
        return changeReason;
    }

    public void setChangeReason(String changeReason) {
        this.changeReason = changeReason;
    }
}
