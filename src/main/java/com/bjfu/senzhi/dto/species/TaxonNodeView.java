package com.bjfu.senzhi.dto.species;

import com.bjfu.senzhi.entity.TaxonNode;

import java.io.Serializable;

/**
 * 分类节点视图（成员4）：节点 + 直接子节点数 + 子树下物种数。
 *
 * <p>供 /taxon/children、/taxon/search 接口与图鉴左树计数使用。</p>
 */
public class TaxonNodeView implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private Long parentId;
    private String nameCn;
    private String nameLatin;
    private String rankLevel;
    private String rootType;
    private Integer sortNo;
    private Long speciesId;
    private String rankLabel;
    private long childCount;
    private long speciesCount;

    public TaxonNodeView() {
    }

    public TaxonNodeView(TaxonNode node, long childCount, long speciesCount) {
        this.id = node.getId();
        this.parentId = node.getParentId();
        this.nameCn = node.getNameCn();
        this.nameLatin = node.getNameLatin();
        this.rankLevel = node.getRankLevel();
        this.rootType = node.getRootType();
        this.sortNo = node.getSortNo();
        this.speciesId = node.getSpeciesId();
        this.rankLabel = node.getRankLabel();
        this.childCount = childCount;
        this.speciesCount = speciesCount;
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

    public String getRankLabel() {
        return rankLabel;
    }

    public void setRankLabel(String rankLabel) {
        this.rankLabel = rankLabel;
    }

    public long getChildCount() {
        return childCount;
    }

    public void setChildCount(long childCount) {
        this.childCount = childCount;
    }

    public long getSpeciesCount() {
        return speciesCount;
    }

    public void setSpeciesCount(long speciesCount) {
        this.speciesCount = speciesCount;
    }
}
