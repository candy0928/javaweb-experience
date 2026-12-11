package com.bjfu.senzhi.mapper.site;

import com.bjfu.senzhi.entity.SurveySite;
import com.bjfu.senzhi.entity.WorkArea;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

/**
 * 样点 Mapper（成员7）。SQL 在 {@code resources/mybatis/mapper/SurveySiteMapper.xml}。
 *
 * <p>写入只碰 {@code survey_site}；对 {@code work_area} 与 {@code observation} 只做<b>只读</b>查询
 * （前者取所属区域，后者判断"能不能删"）。</p>
 */
public interface SurveySiteMapper {

    /**
     * 分页查询。
     *
     * @param orgId   可空，按单位过滤
     * @param areaId  可空，按作业区过滤
     * @param keyword 可空，按编号 / 名称模糊匹配
     */
    List<SurveySite> selectPage(@Param("scopeOrgId") Long scopeOrgId,
                                @Param("orgId") Long orgId,
                                @Param("areaId") Long areaId,
                                @Param("keyword") String keyword,
                                @Param("offset") int offset,
                                @Param("limit") int limit);

    int countAll(@Param("scopeOrgId") Long scopeOrgId,
                 @Param("orgId") Long orgId,
                 @Param("areaId") Long areaId,
                 @Param("keyword") String keyword);

    SurveySite selectById(@Param("id") Long id);

    /** 编号是否已被占用（不过滤 deleted：uk_site_code 对软删行同样生效） */
    int countByCode(@Param("siteCode") String siteCode, @Param("excludeId") Long excludeId);

    /** 该编号前缀下已用到的最大流水号（编码生成用），只返回数字部分 */
    Integer selectMaxSeq(@Param("prefix") String prefix);

    int insert(SurveySite site);

    int update(SurveySite site);

    int softDelete(@Param("id") Long id, @Param("operatorId") Long operatorId);

    /* ---------- 跨表只读 ---------- */

    /** 可选作业区（只取 node_type='AREA'，带上边界供地图画轮廓） */
    List<WorkArea> selectAreaOptions(@Param("orgId") Long orgId);

    /** 某个区域（含区域自己的几何与圆心半径，供 GPS 上报时现算圆形） */
    WorkArea selectAreaById(@Param("id") Long id);

    /** 观察记录引用数（决定能不能删样点） */
    int countObservations(@Param("siteId") Long siteId);

    /**
     * 野外任务引用数（未删除），决定能不能删样点。
     *
     * <p>任务已经关联了样点、但还没产生观察记录时，删样点会让任务的
     * {@code survey_site_id} 指向一条已删除的行，所以这一条必须单独查。</p>
     */
    int countFieldTasks(@Param("siteId") Long siteId);

    /**
     * 点是否落在该区域内（GPS 上报与保存前的空间校验）。
     *
     * <p>圆形区域传的是服务端现算的 64 边形 GeoJSON，不用 {@code center+radius} 单独判，
     * 与分区那套保持同一算法。</p>
     */
    int countPointInside(@Param("areaGeo") String areaGeo,
                         @Param("lng") BigDecimal lng,
                         @Param("lat") BigDecimal lat);
}
