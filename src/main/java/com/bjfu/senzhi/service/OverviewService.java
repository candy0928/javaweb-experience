package com.bjfu.senzhi.service;

import java.util.List;
import java.util.Map;

/**
 * 超管概览的数据聚合（只读）。
 *
 * <p>页面只负责渲染，所有数字来自本接口，禁止在 JSP 里写死统计值。</p>
 */
public interface OverviewService {

    /** 全部指标（卡片 + 图表 + 地图 + 待办） */
    Map<String, Object> overview();

    /** 最近 N 天观察趋势（补零后的连续日期） */
    List<Map<String, Object>> observationTrend(int days);

    /** 样本数 Top N 物种 */
    List<Map<String, Object>> topSpeciesSamples(int limit);

    /** 任务状态分布（附中文标签） */
    List<Map<String, Object>> taskStatusDistribution();

    /** 作业区地图点（含经纬度与任务数） */
    List<Map<String, Object>> areaMapPoints();
}
