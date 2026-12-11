package com.bjfu.senzhi.service.site;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.entity.SurveySite;
import com.bjfu.senzhi.entity.WorkArea;

import java.math.BigDecimal;
import java.util.List;

/**
 * 样点管理（成员7）。
 *
 * <p>样点 = 具体"去这里做观察"的坐标点，挂在<b>区域</b>（{@code node_type='AREA'}）下，
 * 不挂分区——分区是区域内的子范围，样点没必要再细分一层。</p>
 *
 * <p>四条规则：</p>
 * <ol>
 *   <li>坐标必须落在所属区域内（{@code ST_Contains}），圆形区域服务端现算 64 边形再判；</li>
 *   <li>样点编号唯一（{@code uk_site_code}），由服务端按 {@code SS-{区域编号}-NN} 生成；</li>
 *   <li>{@code org_id} 从所属区域推出来，不接受前端传值（防止跨单位串数据）；</li>
 *   <li>删除：有观察记录就不许删（{@code observation.survey_site_id}），否则逻辑删。</li>
 * </ol>
 */
public interface SurveySiteService {

    /**
     * 样点列表（分页）。
     *
     * @param scopeOrgId 数据范围，null=全量（超管）、非空=只看该单位；由 Controller 从
     *                   {@code DataScopeService.readScope} 取，与下面的筛选参数分开
     * @param orgId      列表上"按单位筛选"，普通用户传了也只会在自己范围内生效
     */
    PageResult<SurveySite> page(PageQuery query, Long scopeOrgId, Long orgId, Long areaId, String keyword);

    SurveySite detail(Long id);

    /** 可选作业区（只返回 AREA，带边界，供表单地图画轮廓） */
    List<WorkArea> areaOptions(Long orgId);

    /** 新建（地图取点 / 手工录入） */
    SurveySite create(SurveySite form, Long operatorId);

    /** 编辑（编号不可改；改了坐标要重新校验是否在区域内） */
    SurveySite update(SurveySite form, Long operatorId);

    /** 逻辑删；有观察记录引用时抛 409 */
    void remove(Long id, Long operatorId);

    /**
     * GPS 上报：移动端把当前坐标报上来，服务端校验是否在作业区内后落成一条样点。
     *
     * <p>与 {@link #create} 的区别：来源固定为 {@code GPS}、编号自动生成、
     * 名称默认"GPS-{时间}"，并且<b>不要求</b>前端传 org_id（从区域推）。</p>
     */
    SurveySite reportGps(Long areaId, BigDecimal lng, BigDecimal lat,
                         BigDecimal elevation, String siteName, Long operatorId);
}
