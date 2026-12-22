package com.bjfu.senzhi.entity;

import com.bjfu.senzhi.util.StatusDict;

import java.util.Date;

/**
 * 物种档案（owner：成员4）。
 *
 * <p>公开可见口径：deleted=0 且 audit_status='APPROVED'；
 * 图鉴/详情/推荐卡一律按此过滤，PENDING/REJECTED/OFFLINE 不对外。</p>
 */
public class Species {

    private Long id;
    private Long taxonNodeId;
    private String nameCn;
    private String nameLatin;
    private String category;
    private String classPath;
    private String habitat;
    private String morphology;
    private String intro;
    private String protectionLevel;
    private String source;
    private String coverImage;
    private Long maintainerId;
    private String auditStatus;
    private Long createBy;
    private Date createTime;
    private Long updateBy;
    private Date updateTime;
    private Integer deleted;

    public Species() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getTaxonNodeId() {
        return taxonNodeId;
    }

    public void setTaxonNodeId(Long taxonNodeId) {
        this.taxonNodeId = taxonNodeId;
    }

    public String getNameCn() {
        return nameCn;
    }

    public void setNameCn(String nameCn) {
        this.nameCn = nameCn;
    }

    public String getNameLatin() {
        return nameLatin;
    }

    public void setNameLatin(String nameLatin) {
        this.nameLatin = nameLatin;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getClassPath() {
        return classPath;
    }

    public void setClassPath(String classPath) {
        this.classPath = classPath;
    }

    public String getHabitat() {
        return habitat;
    }

    public void setHabitat(String habitat) {
        this.habitat = habitat;
    }

    public String getMorphology() {
        return morphology;
    }

    public void setMorphology(String morphology) {
        this.morphology = morphology;
    }

    public String getIntro() {
        return intro;
    }

    public void setIntro(String intro) {
        this.intro = intro;
    }

    public String getProtectionLevel() {
        return protectionLevel;
    }

    public void setProtectionLevel(String protectionLevel) {
        this.protectionLevel = protectionLevel;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public String getCoverImage() {
        return coverImage;
    }

    public void setCoverImage(String coverImage) {
        this.coverImage = coverImage;
    }

    public Long getMaintainerId() {
        return maintainerId;
    }

    public void setMaintainerId(Long maintainerId) {
        this.maintainerId = maintainerId;
    }

    public String getAuditStatus() {
        return auditStatus;
    }

    public void setAuditStatus(String auditStatus) {
        this.auditStatus = auditStatus;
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

    /** 页面显示：物种类别中文 */
    public String getCategoryLabel() {
        return StatusDict.label(StatusDict.SPECIES_CATEGORY, category);
    }

    /** 页面显示：保护等级中文（空值显示"-"） */
    public String getProtectionLevelLabel() {
        return StatusDict.label(StatusDict.PROTECTION_LEVEL, protectionLevel);
    }

    /** 页面显示：审核状态中文 */
    public String getAuditStatusLabel() {
        return StatusDict.label(StatusDict.AUDIT, auditStatus);
    }
}
