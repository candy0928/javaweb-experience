package com.bjfu.senzhi.dto.identify;
/** 替换基础信息，不修改物种、单位、编号。 */
public class IndividualUpdateCommand {
    private Long areaId;
    private String individualName;
    private String featureDescription;
    private String remark;
    public Long getAreaId() { return areaId; }
    public void setAreaId(Long value) { this.areaId=value; }
    public String getIndividualName() { return individualName; }
    public void setIndividualName(String value) { this.individualName=value; }
    public String getFeatureDescription() { return featureDescription; }
    public void setFeatureDescription(String value) { this.featureDescription=value; }
    public String getRemark() { return remark; }
    public void setRemark(String value) { this.remark=value; }
}
