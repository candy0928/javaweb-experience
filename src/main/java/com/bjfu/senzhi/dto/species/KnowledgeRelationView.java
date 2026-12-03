package com.bjfu.senzhi.dto.species;

import com.bjfu.senzhi.util.StatusDict;

import java.io.Serializable;

/**
 * 知识关系视图（成员4）：三元组 + 两侧对象名称解析结果。
 *
 * <p>主体/客体真实 ID 原样返回（subjectRefId/objectRefId），
 * 名称由 SQL JOIN 解析（species.name_cn / knowledge_entity.name），
 * 供知识关系图点击跳转与问答溯源展示。</p>
 */
public class KnowledgeRelationView implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String subjectType;
    private Long subjectRefId;
    private String subjectName;
    private String relationType;
    private String objectType;
    private Long objectRefId;
    private String objectName;
    private String relationDesc;
    private String source;

    public KnowledgeRelationView() {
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

    public String getSubjectName() {
        return subjectName;
    }

    public void setSubjectName(String subjectName) {
        this.subjectName = subjectName;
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

    public String getObjectName() {
        return objectName;
    }

    public void setObjectName(String objectName) {
        this.objectName = objectName;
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

    /** 页面显示：关系类型中文 */
    public String getRelationTypeLabel() {
        return StatusDict.label(StatusDict.KNOWLEDGE_RELATION, relationType);
    }
}
