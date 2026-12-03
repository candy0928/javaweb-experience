package com.bjfu.senzhi.service;

import com.bjfu.senzhi.dto.species.TaxonNodeView;
import com.bjfu.senzhi.entity.TaxonNode;

import java.util.List;
import java.util.Map;

/**
 * 分类树服务（owner：成员4）。
 *
 * <p>接口清单（组长 2026-12-03 要求）：children / pathOf / search / childSpeciesCount。
 * 防成环：上层写操作未开放（本轮只读）；后续开放时在写入前向上遍历 parent_id 校验。</p>
 */
public interface TaxonService {

    /** 某节点的直接子节点（含各节点子树物种数） */
    List<TaxonNodeView> children(Long parentId);

    /** 某节点到根的路径（叶→根，图鉴详情面包屑用） */
    List<TaxonNode> pathOf(Long nodeId);

    /** 中文名/拉丁名检索（图鉴树搜索框） */
    List<TaxonNodeView> search(String keyword, int limit);

    /** 某节点子树下的已发布物种数（"银杏科 N 种"计数） */
    long childSpeciesCount(Long nodeId);

    /** 全量有效节点（图鉴左树整树渲染用，118 小表一次取回） */
    List<TaxonNode> allNodes();

    /** 分类节点总数（概览统计） */
    long count();

    /** 各节点（含子树聚合）已发布物种数：图鉴左树"科/属 N 种"计数用 */
    Map<Long, Long> speciesCountByNode();
}
