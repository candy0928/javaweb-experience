package com.bjfu.senzhi.entity;

import java.util.Date;

/**
 * 生物分类树节点（owner：成员4）。
 *
 * <p>七级：KINGDOM/PHYLUM/CLASS/ORDER/FAMILY/GENUS/SPECIES；
 * "种"级叶节点用 speciesId 挂接物种档案。防成环靠 Service 层向上遍历校验。</p>
 */
public class TaxonNode {

    private Long id;
    private Long parentId;
    private String nameCn;
    private String nameLatin;
    private String rankLevel;
    private String rootType;
    private String source;
    private Integer sortNo;
    private Long speciesId;
    private Long createBy;
    private Date createTime;
    private Long updateBy;
    private Date updateTime;
    private Integer deleted;

    public TaxonNode() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getParentId() {
        return parentId;
    }

    public void setParentId(Long parentId) {
        this.parentId = parentId;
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

    public String getRankLevel() {
        return rankLevel;
    }

    public void setRankLevel(String rankLevel) {
        this.rankLevel = rankLevel;
    }

    public String getRootType() {
        return rootType;
    }

    public void setRootType(String rootType) {
        this.rootType = rootType;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public Integer getSortNo() {
        return sortNo;
    }

    public void setSortNo(Integer sortNo) {
        this.sortNo = sortNo;
    }

    public Long getSpeciesId() {
        return speciesId;
    }

    public void setSpeciesId(Long speciesId) {
        this.speciesId = speciesId;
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

    /** 页面显示：分类等级中文（界/门/纲/目/科/属/种） */
    public String getRankLabel() {
        if (rankLevel == null) {
            return "-";
        }
        // 七级固定映射，不进状态字典（不是状态值，是层级名）
        if ("KINGDOM".equals(rankLevel)) return "界";
        if ("PHYLUM".equals(rankLevel)) return "门";
        if ("CLASS".equals(rankLevel)) return "纲";
        if ("ORDER".equals(rankLevel)) return "目";
        if ("FAMILY".equals(rankLevel)) return "科";
        if ("GENUS".equals(rankLevel)) return "属";
        if ("SPECIES".equals(rankLevel)) return "种";
        return rankLevel;
    }
}
