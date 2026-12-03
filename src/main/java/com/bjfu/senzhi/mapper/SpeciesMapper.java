package com.bjfu.senzhi.mapper;

import com.bjfu.senzhi.dto.species.FavoriteRow;
import com.bjfu.senzhi.entity.Species;
import com.bjfu.senzhi.entity.SpeciesFavorite;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 物种档案 + 物种收藏 Mapper（owner：成员4）。
 *
 * <p>公开口径统一：deleted=0 且 audit_status='APPROVED'。</p>
 */
public interface SpeciesMapper {

    /* ---------- 图鉴列表（keyword / category / 分类树子树过滤） ---------- */

    long countPage(@Param("keyword") String keyword, @Param("category") String category,
                   @Param("taxonLeafIds") List<Long> taxonLeafIds);

    List<Species> selectPage(@Param("keyword") String keyword, @Param("category") String category,
                             @Param("taxonLeafIds") List<Long> taxonLeafIds,
                             @Param("offset") long offset, @Param("limit") int limit);

    Species selectPublicById(@Param("id") Long id);

    /** 首页推荐物种：保护等级非空优先，其余按 id */
    List<Species> selectTop(@Param("limit") int limit);

    long countByCategory(@Param("category") String category);

    long countAll();

    /** 图鉴树计数：按种级叶节点聚合（taxon_node_id, cnt） */
    List<Map<String, Object>> selectLeafSpeciesCounts();

    /* ---------- 收藏 ---------- */

    int insertFavorite(@Param("userId") Long userId, @Param("speciesId") Long speciesId);

    int restoreFavorite(@Param("userId") Long userId, @Param("speciesId") Long speciesId);

    int cancelFavorite(@Param("userId") Long userId, @Param("speciesId") Long speciesId);

    SpeciesFavorite selectFavorite(@Param("userId") Long userId, @Param("speciesId") Long speciesId);

    long countFavorites(@Param("userId") Long userId);

    List<FavoriteRow> selectFavoritesPage(@Param("userId") Long userId,
                                          @Param("offset") long offset, @Param("limit") int limit);
}
