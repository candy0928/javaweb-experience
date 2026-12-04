package com.bjfu.senzhi.mapper;

import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 超管概览的聚合查询（只读）。
 *
 * <p>口径约定（任务书 4(2)）：</p>
 * <ul>
 *   <li>物种按 ID 去重，样本按样本 ID，逻辑删（deleted=1）一律不计入</li>
 *   <li>没有样本的物种也要能显示 0，所以物种数与"有样本的物种数"分开查</li>
 *   <li>待鉴定样本（species_id 为空或 sample_status=UNIDENTIFIED）单列</li>
 * </ul>
 */
public interface OverviewMapper {

    /** 物种：总数 + 动物/植物/其他 */
    Map<String, Object> speciesCounts();

    /** 样本：总数 + 图像/音频 + 待鉴定 + 覆盖物种数 */
    Map<String, Object> sampleCounts();

    /** 观察：总数 + 待审核/已通过 */
    Map<String, Object> observationCounts();

    /** 用户：总数 + 启用/禁用 */
    Map<String, Object> userCounts();

    /** 内容：帖子（已发布/待审）+ 评论 + 专家问题（待分配/已答复） */
    Map<String, Object> contentCounts();

    /** 作业区 / 项目 / 单位 / 任务 */
    Map<String, Object> fieldCounts();

    /** 样本数 Top5 物种（用于柱状图） */
    List<Map<String, Object>> topSpeciesSamples(@Param("limit") int limit);

    /** 任务状态分布 */
    List<Map<String, Object>> taskStatusDistribution();

    /** 近 7 天观察记录按天统计 */
    List<Map<String, Object>> observationTrend(@Param("days") int days);

    /** 作业区地理分布（中心点 + 区内任务数） */
    List<Map<String, Object>> areaMapPoints();

    /** 待办：待审核帖子数、待分派专家问题数、待验收任务数 */
    Map<String, Object> todos();
}
