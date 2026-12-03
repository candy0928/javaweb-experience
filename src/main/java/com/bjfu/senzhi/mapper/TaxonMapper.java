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
}
