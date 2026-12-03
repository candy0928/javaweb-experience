package com.bjfu.senzhi.dto.identify;
/** 只返回当前用户可访问的有效个体。 */
public class IndividualView {
    private Long id;
    private Long speciesId;
    private Long orgId;
    private Long areaId;
    private Long createBy;
    private String individualCode;
    private String individualName;
    private String featureDescription;
    private String remark;
    private java.util.Date createTime;
    private java.util.Date updateTime;
    public Long getId() { return id; }
    public void setId(Long value) { this.id=value; }
    public Long getSpeciesId() { return speciesId; }
    public void setSpeciesId(Long value) { this.speciesId=value; }
    public Long getOrgId() { return orgId; }
    public void setOrgId(Long value) { this.orgId=value; }
    public Long getAreaId() { return areaId; }
    public void setAreaId(Long value) { this.areaId=value; }
    public Long getCreateBy() { return createBy; }
    public void setCreateBy(Long value) { this.createBy=value; }
    public String getIndividualCode() { return individualCode; }
    public void setIndividualCode(String value) { this.individualCode=value; }
    public String getIndividualName() { return individualName; }
    public void setIndividualName(String value) { this.individualName=value; }
    public String getFeatureDescription() { return featureDescription; }
    public void setFeatureDescription(String value) { this.featureDescription=value; }
    public String getRemark() { return remark; }
    public void setRemark(String value) { this.remark=value; }
    public java.util.Date getCreateTime() { return createTime; }
    public void setCreateTime(java.util.Date value) { this.createTime=value; }
    public java.util.Date getUpdateTime() { return updateTime; }
    public void setUpdateTime(java.util.Date value) { this.updateTime=value; }
}
