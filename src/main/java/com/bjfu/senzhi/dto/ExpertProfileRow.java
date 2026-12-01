package com.bjfu.senzhi.dto;
import com.bjfu.senzhi.entity.ExpertProfile;
import com.bjfu.senzhi.util.StatusDict;
import java.util.Date;
/** 申请/审核页面投影；用户名只来自sys_user的有效关联。 */
public class ExpertProfileRow {
    private ExpertProfile profile;
    private String realName;
    public ExpertProfileRow() { }
    public ExpertProfileRow(ExpertProfile profile) { this.profile=profile; }
    public Long getId() { return profile.getId(); }
    public Long getUserId() { return profile.getUserId(); }
    public String getDirection() { return profile.getDirection(); }
    public String getIntro() { return profile.getIntro(); }
    public String getCertStatus() { return profile.getCertStatus(); }
    public String getStatusLabel() { return StatusDict.label(StatusDict.CERT,profile.getCertStatus()); }
    public String getAuditOpinion() { return profile.getAuditOpinion(); }
    public Date getAuditTime() { return profile.getAuditTime(); }
    public Long getAuditBy() { return profile.getAuditBy(); }
    public Date getCreateTime() { return profile.getCreateTime(); }
    public ExpertProfile getProfile() { return profile; }
    public void setProfile(ExpertProfile value) { profile=value; }
    public String getRealName() { return realName; }
    public void setRealName(String value) { realName=value; }
}
