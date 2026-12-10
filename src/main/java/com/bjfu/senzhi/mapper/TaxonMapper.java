package com.bjfu.senzhi.mapper;

import com.bjfu.senzhi.entity.TaxonNode;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 生物分类树 Mapper（owner：成员4）。 */
public interface TaxonMapper {

    /** 全量有效节点（图鉴左树一次取回，118 级别小表） */
    List<TaxonNode> selectAll();

    List<TaxonNode> selectChildren(@Param("parentId") Long parentId);

    TaxonNode selectById(@Param("id") Long id);

    /** 中文名/拉丁名模糊检索（图鉴树搜索框） */
    List<TaxonNode> selectByNamePage(@Param("keyword") String keyword, @Param("limit") int limit);

    long countAll();

    /* ===== 后台分类维护（2026-12-10） ===== */

    /** 新增节点，回填自增 id */
    int insertNode(TaxonNode node);

    /** 重命名 */
    int updateName(@Param("id") Long id, @Param("nameCn") String nameCn, @Param("nameLatin") String nameLatin);

    /** 软删除 */
    int softDelete(@Param("id") Long id);

    /** 直接子节点数（删除保护） */
    long countChildren(@Param("parentId") Long parentId);

    /** 该节点下挂的物种数（删除保护） */
    long countSpecies(@Param("id") Long id);

    /** 同父节点下的最大排序号 */
    Integer maxSort(@Param("parentId") Long parentId);
}
