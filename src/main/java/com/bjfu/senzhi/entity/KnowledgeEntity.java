package com.bjfu.senzhi.entity;

import com.bjfu.senzhi.util.StatusDict;

import java.util.Date;

/**
 * 知识实体（owner：成员4）：生境/食物/行为/地区等非分类实体。
 *
 * <p>挂接规则（组长裁定②）：speciesId 与 taxonNodeId 至多一项非空——
 * 挂 speciesId 表示某物种专属知识，挂 taxonNodeId 表示某分类共通知识，
 * 都为空即通用实体。公开可见口径：deleted=0。</p>
 */
public class KnowledgeEntity {

    private Long id;
    private String entityType;
    private String name;
    private String intro;
    private Long speciesId;
    private Long taxonNodeId;
    private String source;
    private Long createBy;
    private Date createTime;
    private Long updateBy;
    private Date updateTime;
    private Integer deleted;

    public KnowledgeEntity() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getEntityType() {
        return entityType;
    }

    public void setEntityType(String entityType) {
        this.entityType = entityType;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getIntro() {
        return intro;
    }

    public void setIntro(String intro) {
        this.intro = intro;
    }

    public Long getSpeciesId() {
        return speciesId;
    }

    public void setSpeciesId(Long speciesId) {
        this.speciesId = speciesId;
    }

    public Long getTaxonNodeId() {
        return taxonNodeId;
    }

    public void setTaxonNodeId(Long taxonNodeId) {
        this.taxonNodeId = taxonNodeId;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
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

    /** 页面显示：实体类型中文 */
    public String getEntityTypeLabel() {
        return StatusDict.label(StatusDict.KNOWLEDGE_ENTITY_TYPE, entityType);
    }
}
