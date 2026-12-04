package com.bjfu.senzhi.entity;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 样点实体，对应表 {@code survey_site}（成员7 · 单位与作业区管理）。
 *
 * <p>一行 = 一个"去这里做观察"的具体坐标点。坐标是 WGS84、6 位小数
 * （分工表第 11 节要求），与 {@code observation.longitude/latitude} 同一坐标系。</p>
 *
 * <p>注意这张表<b>没有 status 列</b>：样点的"失效"只有逻辑删 {@code deleted=1}，
 * 且必须保证没有观察记录引用它（{@code observation.survey_site_id}）。</p>
 */
public class SurveySite {

    private Long id;
    /** 样点编号，唯一键 uk_site_code，如 SS-001 */
    private String siteCode;
    private String siteName;
    /** 所属作业区（必须指向 node_type='AREA' 的行，不挂分区） */
    private Long areaId;
    /** 所属单位，必须与 areaId 的 org_id 一致 */
    private Long orgId;
    /** 经度 WGS84 */
    private BigDecimal lng;
    /** 纬度 WGS84 */
    private BigDecimal lat;
    /** GPS / MAP_PICK / MANUAL / SIMULATED */
    private String locationSource;
    /** 海拔（米），可空 */
    private BigDecimal elevation;
    /** 生境描述，自由文本 */
    private String habitat;
    private String remark;
    private Long createBy;
    private Date createTime;
    private Long updateBy;
    private Date updateTime;
    private Integer deleted;

    /* ==================== 只读：JOIN 出来显示用 ==================== */

    private String areaCode;
    private String areaName;
    private String orgName;

    /* ==================== 中文标签 ==================== */

    /** 取点方式的展示文案；不用 StatusDict，因为这是"来源"不是"状态" */
    public String getLocationSourceLabel() {
        if (locationSource == null) {
            return "";
        }
        switch (locationSource) {
            case "GPS":       return "GPS 上报";
            case "MAP_PICK":  return "地图取点";
            case "MANUAL":    return "手工录入";
            case "SIMULATED": return "模拟点";
            default:          return locationSource;
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getSiteCode() { return siteCode; }
    public void setSiteCode(String siteCode) { this.siteCode = siteCode; }

    public String getSiteName() { return siteName; }
    public void setSiteName(String siteName) { this.siteName = siteName; }

    public Long getAreaId() { return areaId; }
    public void setAreaId(Long areaId) { this.areaId = areaId; }

    public Long getOrgId() { return orgId; }
    public void setOrgId(Long orgId) { this.orgId = orgId; }

    public BigDecimal getLng() { return lng; }
    public void setLng(BigDecimal lng) { this.lng = lng; }

    public BigDecimal getLat() { return lat; }
    public void setLat(BigDecimal lat) { this.lat = lat; }

    public String getLocationSource() { return locationSource; }
    public void setLocationSource(String locationSource) { this.locationSource = locationSource; }

    public BigDecimal getElevation() { return elevation; }
    public void setElevation(BigDecimal elevation) { this.elevation = elevation; }

    public String getHabitat() { return habitat; }
    public void setHabitat(String habitat) { this.habitat = habitat; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }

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

    public String getAreaCode() { return areaCode; }
    public void setAreaCode(String areaCode) { this.areaCode = areaCode; }

    public String getAreaName() { return areaName; }
    public void setAreaName(String areaName) { this.areaName = areaName; }

    public String getOrgName() { return orgName; }
    public void setOrgName(String orgName) { this.orgName = orgName; }
}
