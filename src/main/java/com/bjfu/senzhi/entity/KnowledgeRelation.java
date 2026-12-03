package com.bjfu.senzhi.entity;

import com.bjfu.senzhi.util.StatusDict;

import java.util.Date;

/**
 * 知识关系三元组（owner：成员4）：主体-关系-客体，两侧均可回溯真实 ID。
 *
 * <p>主体/客体类型：SPECIES(species.id) / ENTITY(knowledge_entity.id) /
 * OBSERVATION(observation.id，成员8)。公开可见口径（供问答/图谱引用）：
 * deleted=0 且 audit_status='APPROVED'。</p>
 */
public class KnowledgeRelation {

    private Long id;
    private String subjectType;
    private Long subjectRefId;
    private String relationType;
    private String objectType;
    private Long objectRefId;
    private String relationDesc;
    private String source;
    private String auditStatus;
    private Long createBy;
    private Date createTime;
    private Long updateBy;
    private Date updateTime;
    private Integer deleted;

    public KnowledgeRelation() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getSubjectType() {
        return subjectType;
    }

    public void setSubjectType(String subjectType) {
        this.subjectType = subjectType;
    }

    public Long getSubjectRefId() {
        return subjectRefId;
    }

    public void setSubjectRefId(Long subjectRefId) {
        this.subjectRefId = subjectRefId;
    }

    public String getRelationType() {
        return relationType;
    }

    public void setRelationType(String relationType) {
        this.relationType = relationType;
    }

    public String getObjectType() {
        return objectType;
    }

    public void setObjectType(String objectType) {
        this.objectType = objectType;
    }

    public Long getObjectRefId() {
        return objectRefId;
    }

    public void setObjectRefId(Long objectRefId) {
        this.objectRefId = objectRefId;
    }

    public String getRelationDesc() {
        return relationDesc;
    }

    public void setRelationDesc(String relationDesc) {
        this.relationDesc = relationDesc;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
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

    /** 页面显示：关系类型中文（库存英文码，KNOWLEDGE_RELATION 域） */
    public String getRelationTypeLabel() {
        return StatusDict.label(StatusDict.KNOWLEDGE_RELATION, relationType);
    }

    /** 页面显示：审核状态中文 */
    public String getAuditStatusLabel() {
        return StatusDict.label(StatusDict.AUDIT, auditStatus);
    }
}
