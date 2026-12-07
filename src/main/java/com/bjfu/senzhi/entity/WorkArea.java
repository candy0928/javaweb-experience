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

    /* ==================== 经纬度范围（按边界现算，不入库） ==================== */

    /**
     * 从 boundary_geojson 文本里抠 {@code [经度,纬度]} 数对的正则。
     *
     * <p>为什么不引入 JSON 解析器：这里只需要"有哪些顶点"，不需要理解层级，
     * 和 AreaServiceImpl 里校验顶点用的是同一套写法，口径一致。</p>
     */
    private static final java.util.regex.Pattern LNG_LAT_PAIR =
            java.util.regex.Pattern.compile("(-?\\d+(?:\\.\\d+)?)\\s*,\\s*(-?\\d+(?:\\.\\d+)?)");

    /**
     * 算边界的外包矩形（minLng, maxLng, minLat, maxLat），算不出返回 null。
     *
     * <p>为什么加在实体里而不是加数据库字段：范围完全能从边界推出来，
     * 落成列就是冗余数据，一旦编辑边界忘了同步就会和真值对不上。
     * 这里每次读列表时现算，代价是几十次正则匹配，可以忽略。</p>
     */
    private double[] bbox() {
        // 圆形：权威参数是「圆心 + 半径」，boundary_geojson 只是服务端生成的渲染快照。
        // 老数据里存在用错误公式算出来的快照（半径大 57 倍，坐标能落到 191°E / 90.9°N），
        // 这种快照不能采信，否则列表里这颗圆的经纬度范围会离谱。
        if ("CIRCLE".equals(boundaryType)) {
            double[] c = circleBbox();
            if (c != null) {
                return c;
            }
        }

        double minLng = Double.MAX_VALUE, maxLng = -Double.MAX_VALUE;
        double minLat = Double.MAX_VALUE, maxLat = -Double.MAX_VALUE;
        boolean any = false;

        if (boundaryGeojson != null && boundaryGeojson.length() > 0) {
            java.util.regex.Matcher m = LNG_LAT_PAIR.matcher(boundaryGeojson);
            while (m.find()) {
                double lng = Double.parseDouble(m.group(1));
                double lat = Double.parseDouble(m.group(2));
                // 坐标顺序写反时会出现"纬度 >90"，这种点直接跳过，不要污染范围
                if (Math.abs(lng) > 180 || Math.abs(lat) > 90) {
                    continue;
                }
                any = true;
                if (lng < minLng) { minLng = lng; }
                if (lng > maxLng) { maxLng = lng; }
                if (lat < minLat) { minLat = lat; }
                if (lat > maxLat) { maxLat = lat; }
            }
        }

        // 其他类型但没存 GeoJSON：有圆心+半径就用它兜底
        if (!any) {
            return circleBbox();
        }

        return new double[]{minLng, maxLng, minLat, maxLat};
    }

    /** 由圆心 + 半径推经纬度范围（米 → 度：纬度按 111320 m/度，经度再除 cos 纬度） */
    private double[] circleBbox() {
        if (centerLng == null || centerLat == null || radiusM == null || radiusM <= 0) {
            return null;
        }
        double dLat = radiusM / 111320.0;
        double dLng = radiusM / (111320.0 * Math.cos(Math.toRadians(centerLat)));
        return new double[]{centerLng - dLng, centerLng + dLng, centerLat - dLat, centerLat + dLat};
    }

    /** 经度范围文本，如 {@code 115.49010~115.51230°E}；没有边界时返回 "-" */
    public String getLngRangeText() {
        double[] b = bbox();
        if (b == null) {
            return "-";
        }
        return String.format(java.util.Locale.US, "%.5f~%.5f°E", b[0], b[1]);
    }

    /** 纬度范围文本，如 {@code 40.51020~40.52780°N}；没有边界时返回 "-" */
    public String getLatRangeText() {
        double[] b = bbox();
        if (b == null) {
            return "-";
        }
        return String.format(java.util.Locale.US, "%.5f~%.5f°N", b[2], b[3]);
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
