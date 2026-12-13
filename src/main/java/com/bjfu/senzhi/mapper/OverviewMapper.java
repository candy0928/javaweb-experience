package com.bjfu.senzhi.mapper;

import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 超管概览的聚合查询（只读）。
 *
 * <p>口径约定（任务书 4(3)）：所有统计共用同一组筛选（日期区间 / 单位 / 作业区 / 动物或植物），
 * 逻辑删一律不计；物种按 ID 去重、样本按样本 ID、观察按记录 ID；无样本物种显示 0。</p>
 */
public interface OverviewMapper {

    Map<String, Object> speciesCounts(@Param("category") String category);

    Map<String, Object> sampleCounts(@Param("orgId") Long orgId, @Param("areaId") Long areaId,
                                     @Param("category") String category,
                                     @Param("from") String from, @Param("to") String to);

    Map<String, Object> observationCounts(@Param("orgId") Long orgId, @Param("areaId") Long areaId,
                                          @Param("category") String category,
                                          @Param("from") String from, @Param("to") String to);

    Map<String, Object> userCounts();

    Map<String, Object> contentCounts(@Param("from") String from, @Param("to") String to);

    Map<String, Object> fieldCounts(@Param("orgId") Long orgId, @Param("areaId") Long areaId,
                                    @Param("from") String from, @Param("to") String to);

    List<Map<String, Object>> topSpeciesSamples(@Param("limit") int limit,
                                                @Param("orgId") Long orgId, @Param("areaId") Long areaId,
                                                @Param("category") String category,
                                                @Param("from") String from, @Param("to") String to);

    List<Map<String, Object>> taskStatusDistribution(@Param("orgId") Long orgId, @Param("areaId") Long areaId,
                                                     @Param("from") String from, @Param("to") String to);

    List<Map<String, Object>> observationTrend(@Param("days") int days,
                                               @Param("orgId") Long orgId, @Param("areaId") Long areaId,
                                               @Param("category") String category);

    List<Map<String, Object>> areaMapPoints(@Param("orgId") Long orgId);

    Map<String, Object> todos(@Param("from") String from, @Param("to") String to);

    /** 筛选下拉用的单位列表 */
    List<Map<String, Object>> orgOptions();

    /** 样本明细（概览下钻）：与概览同口径同筛选 */
    List<Map<String, Object>> selectSamplePage(@Param("speciesId") Long speciesId,
                                               @Param("orgId") Long orgId, @Param("areaId") Long areaId,
                                               @Param("category") String category,
                                               @Param("from") String from, @Param("to") String to,
                                                 @Param("mediaType") String mediaType,
                                               @Param("offset") int offset, @Param("limit") int limit);

    java.util.Map<String, Object> sampleFilteredCounts(@Param("speciesId") Long speciesId,
                                                       @Param("orgId") Long orgId, @Param("areaId") Long areaId,
                                                       @Param("category") String category,
                                                       @Param("mediaType") String mediaType,
                                                       @Param("from") String from, @Param("to") String to);

    int countSample(@Param("speciesId") Long speciesId,
                    @Param("orgId") Long orgId, @Param("areaId") Long areaId,
                    @Param("category") String category,
                      @Param("mediaType") String mediaType,
                    @Param("from") String from, @Param("to") String to);

    /** 筛选下拉用的作业区列表 */
    List<Map<String, Object>> areaOptions(@Param("orgId") Long orgId);
}
