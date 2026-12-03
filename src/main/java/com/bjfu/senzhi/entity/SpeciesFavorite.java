package com.bjfu.senzhi.entity;

import java.util.Date;

/**
 * 物种收藏（owner：成员4）。
 *
 * <p>唯一键 (user_id, species_id)：重复收藏返回"已收藏"；
 * 取消收藏置 deleted=1，重新收藏恢复原行 deleted=0（不新插，防撞唯一键）。</p>
 */
public class SpeciesFavorite {

    private Long id;
    private Long userId;
    private Long speciesId;
    private Date createTime;
    private Integer deleted;

    public SpeciesFavorite() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getSpeciesId() {
        return speciesId;
    }

    public void setSpeciesId(Long speciesId) {
        this.speciesId = speciesId;
    }

    public Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }

    public Integer getDeleted() {
        return deleted;
    }

    public void setDeleted(Integer deleted) {
        this.deleted = deleted;
    }
}
