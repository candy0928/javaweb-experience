package com.bjfu.senzhi.service;

import java.util.List;
import java.util.Map;

/**
 * 超管概览的数据聚合（只读）。
 *
 * <p>页面只负责渲染，所有数字来自本接口，禁止在 JSP 里写死统计值。</p>
 */
public interface OverviewService {

    /**
     * 全部指标（卡片 + 图表 + 地图 + 待办）。
     *
     * @param f 筛选条件：category / orgId / areaId / from / to
     */
    Map<String, Object> overview(Map<String, Object> f);

    /** 筛选下拉：单位、作业区 */
    Map<String, Object> filterOptions(Long orgId);

    /** 样本明细（供概览下钻）：返回 rows / total / counts，口径与概览一致 */
    Map<String, Object> sampleDetail(Map<String, Object> f, int pageNum, int pageSize);
}
