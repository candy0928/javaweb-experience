package com.bjfu.senzhi.service;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.dto.species.FavoriteRow;
import com.bjfu.senzhi.entity.Species;

import java.util.List;

/**
 * 物种档案服务（owner：成员4）。
 *
 * <p>接口清单（组长 2026-12-03 要求）：
 * page / detail / findTop / countByCategory / count + 收藏（toggle / page / isFavorited）。</p>
 */
public interface SpeciesService {

    /**
     * 图鉴分页（公开口径：已发布且未删除）。
     *
     * @param keyword    中文名/学名/分类路径关键词，可空
     * @param category   ANIMAL/PLANT，可空
     * @param taxonNodeId 分类节点（含子树），可空
     */
    PageResult<Species> page(String keyword, String category, Long taxonNodeId, PageQuery query);

    /** 物种详情（游客可看：非已发布或已删除抛 404） */
    Species detail(Long speciesId);

    /** 首页推荐物种（默认 6 卡，保护物种优先） */
    List<Species> findTop(int limit);

    /** 某类别物种数（概览统计） */
    long countByCategory(String category);

    /** 已发布物种总数（概览统计） */
    long count();

    /* ---------- 收藏 ---------- */

    /**
     * 收藏/取消收藏（幂等切换）。
     *
     * @return true=收藏后有效，false=已取消
     */
    boolean toggleFavorite(Long userId, Long speciesId);

    boolean isFavorited(Long userId, Long speciesId);

    /** 我的收藏分页（JOIN 物种摘要，只列已发布物种） */
    PageResult<FavoriteRow> pageFavorites(Long userId, PageQuery query);
}
