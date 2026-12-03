package com.bjfu.senzhi.dto.identify;
/** 创建参数，不接受创建人和审计字段。 */
public class IndividualCreateCommand {
    private Long speciesId;
    private Long orgId;
    private Long areaId;
    private String individualCode;
    private String individualName;
    private String featureDescription;
    private String remark;
    public Long getSpeciesId() { return speciesId; }
    public void setSpeciesId(Long value) { this.speciesId=value; }
    public Long getOrgId() { return orgId; }
    public void setOrgId(Long value) { this.orgId=value; }
    public Long getAreaId() { return areaId; }
    public void setAreaId(Long value) { this.areaId=value; }
    public String getIndividualCode() { return individualCode; }
    public void setIndividualCode(String value) { this.individualCode=value; }
    public String getIndividualName() { return individualName; }
    public void setIndividualName(String value) { this.individualName=value; }
    public String getFeatureDescription() { return featureDescription; }
    public void setFeatureDescription(String value) { this.featureDescription=value; }
    public String getRemark() { return remark; }
    public void setRemark(String value) { this.remark=value; }
}
