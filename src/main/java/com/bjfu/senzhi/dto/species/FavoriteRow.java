package com.bjfu.senzhi.dto.species;

import com.bjfu.senzhi.util.StatusDict;

import java.io.Serializable;
import java.util.Date;

/**
 * 我的收藏行（成员4）：收藏关系 + 物种档案摘要（JOIN 查询结果）。
 */
public class FavoriteRow implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long favoriteId;
    private Long speciesId;
    private String nameCn;
    private String nameLatin;
    private String category;
    private String classPath;
    private String protectionLevel;
    private Date favoriteTime;

    public FavoriteRow() {
    }

    public Long getFavoriteId() {
        return favoriteId;
    }

    public void setFavoriteId(Long favoriteId) {
        this.favoriteId = favoriteId;
    }

    public Long getSpeciesId() {
        return speciesId;
    }

    public void setSpeciesId(Long speciesId) {
        this.speciesId = speciesId;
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

    public String getProtectionLevel() {
        return protectionLevel;
    }

    public void setProtectionLevel(String protectionLevel) {
        this.protectionLevel = protectionLevel;
    }

    public Date getFavoriteTime() {
        return favoriteTime;
    }

    public void setFavoriteTime(Date favoriteTime) {
        this.favoriteTime = favoriteTime;
    }

    /** 页面显示：物种类别中文 */
    public String getCategoryLabel() {
        return StatusDict.label(StatusDict.SPECIES_CATEGORY, category);
    }

    /** 页面显示：保护等级中文 */
    public String getProtectionLevelLabel() {
        return StatusDict.label(StatusDict.PROTECTION_LEVEL, protectionLevel);
    }
}
