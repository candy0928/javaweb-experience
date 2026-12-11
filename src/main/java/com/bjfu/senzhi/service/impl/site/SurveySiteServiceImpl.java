package com.bjfu.senzhi.service.impl.site;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.entity.SurveySite;
import com.bjfu.senzhi.entity.WorkArea;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.site.SurveySiteMapper;
import com.bjfu.senzhi.service.site.SurveySiteService;
import com.bjfu.senzhi.util.GeoUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

/**
 * 样点管理实现（成员7）。
 *
 * <p>校验顺序刻意固定为：<b>先结构（区域在不在、坐标合不合理），再空间（在不在区域内），最后唯一性</b>。
 * 这样用户看到的报错总是"最该先解决的那一个"，而不是"编号重复"这种次要问题把真正的原因挡住。</p>
 */
@Service
public class SurveySiteServiceImpl implements SurveySiteService {

    private static final Logger log = LoggerFactory.getLogger(SurveySiteServiceImpl.class);

    /** 中国大致经纬度范围，超出基本是"经纬度写反了"或设备异常 */
    private static final double LNG_MIN = 73.0, LNG_MAX = 136.0;
    private static final double LAT_MIN = 3.0, LAT_MAX = 54.0;

    @Autowired
    private SurveySiteMapper siteMapper;

    @Override
    public PageResult<SurveySite> page(PageQuery query, Long scopeOrgId, Long orgId, Long areaId, String keyword) {
        String kw = trim(keyword);
        int total = siteMapper.countAll(scopeOrgId, orgId, areaId, kw);
        List<SurveySite> list = siteMapper.selectPage(scopeOrgId, orgId, areaId, kw, query.getOffset(), query.getPageSize());
        return PageResult.of(total, query, list);
    }

    @Override
    public SurveySite detail(Long id) {
        if (id == null) {
            throw new BizException(422, "缺少样点 id");
        }
        SurveySite site = siteMapper.selectById(id);
        if (site == null || Integer.valueOf(1).equals(site.getDeleted())) {
            throw new BizException(404, "样点不存在或已删除");
        }
        return site;
    }

    @Override
    public List<WorkArea> areaOptions(Long orgId) {
        return siteMapper.selectAreaOptions(orgId);
    }

    @Override
    @Transactional
    public SurveySite create(SurveySite form, Long operatorId) {
        if (form == null) {
            throw new BizException(422, "提交内容为空");
        }
        WorkArea area = requireActiveArea(form.getAreaId());
        BigDecimal[] lngLat = requireCoordinates(form.getLng(), form.getLat());
        assertInsideArea(area, lngLat[0], lngLat[1]);

        form.setOrgId(area.getOrgId());
        form.setSiteName(requireName(form.getSiteName(), "请填写样点名称"));
        form.setSiteCode(generateCode(area.getAreaCode(), null));
        form.setLng(lngLat[0]);
        form.setLat(lngLat[1]);
        form.setLocationSource(normalizeSource(form.getLocationSource(), "MAP_PICK"));
        form.setCreateBy(operatorId);
        form.setDeleted(0);
        form.setElevation(checkElevation(form.getElevation()));
        form.setHabitat(limit(form.getHabitat(), 100));
        form.setRemark(limit(form.getRemark(), 500));

        siteMapper.insert(form);
        log.info("新建样点 id={} code={} area={} ({} {}) operator={}",
                form.getId(), form.getSiteCode(), area.getAreaCode(), form.getLng(), form.getLat(), operatorId);
        return siteMapper.selectById(form.getId());
    }

    @Override
    @Transactional
    public SurveySite update(SurveySite form, Long operatorId) {
        if (form == null || form.getId() == null) {
            throw new BizException(422, "缺少要编辑的样点 id");
        }
        SurveySite old = detail(form.getId());
        WorkArea area = requireActiveArea(form.getAreaId());
        BigDecimal[] lngLat = requireCoordinates(form.getLng(), form.getLat());
        assertInsideArea(area, lngLat[0], lngLat[1]);

        old.setSiteName(requireName(form.getSiteName(), "请填写样点名称"));
        old.setAreaId(area.getId());
        old.setOrgId(area.getOrgId());
        old.setLng(lngLat[0]);
        old.setLat(lngLat[1]);
        old.setLocationSource(normalizeSource(form.getLocationSource(), old.getLocationSource()));
        old.setElevation(checkElevation(form.getElevation()));
        old.setHabitat(limit(form.getHabitat(), 100));
        old.setRemark(limit(form.getRemark(), 500));
        old.setUpdateBy(operatorId);

        int rows = siteMapper.update(old);
        if (rows == 0) {
            throw new BizException(409, "保存失败：该样点可能已被删除，请刷新列表");
        }
        log.info("编辑样点 id={} code={} area={} operator={}",
                old.getId(), old.getSiteCode(), area.getAreaCode(), operatorId);
        return siteMapper.selectById(old.getId());
    }

    @Override
    @Transactional
    public void remove(Long id, Long operatorId) {
        SurveySite site = detail(id);
        int obs = siteMapper.countObservations(id);
        if (obs > 0) {
            throw new BizException(409, "该样点已被 " + obs
                    + " 条观察记录引用，不能删除；如不再使用，请在名称里标注停用或迁移观察点");
        }
        // 任务已关联、但还没采出观察记录时，删样点会让任务的 survey_site_id 悬空
        int tasks = siteMapper.countFieldTasks(id);
        if (tasks > 0) {
            throw new BizException(409, "该样点已被 " + tasks
                    + " 个野外任务关联，不能删除；请先在「野外任务」里处理，"
                    + "或如不再使用、在名称里标注停用");
        }
        siteMapper.softDelete(id, operatorId);
        log.info("删除样点（逻辑） id={} code={} operator={}", id, site.getSiteCode(), operatorId);
    }

    @Override
    @Transactional
    public SurveySite reportGps(Long areaId, BigDecimal lng, BigDecimal lat,
                                BigDecimal elevation, String siteName, Long operatorId) {
        WorkArea area = requireActiveArea(areaId);
        BigDecimal[] lngLat = requireCoordinates(lng, lat);
        assertInsideArea(area, lngLat[0], lngLat[1]);

        SurveySite site = new SurveySite();
        site.setAreaId(area.getId());
        site.setOrgId(area.getOrgId());
        site.setLng(lngLat[0]);
        site.setLat(lngLat[1]);
        site.setElevation(checkElevation(elevation));
        site.setLocationSource("GPS");
        site.setSiteName(requireName(siteName,
                "GPS 上报点 " + new SimpleDateFormat("MM-dd HH:mm").format(new Date())));
        site.setSiteCode(generateCode(area.getAreaCode(), null));
        site.setCreateBy(operatorId);
        site.setDeleted(0);
        siteMapper.insert(site);

        log.info("GPS 上报落点 id={} code={} area={} ({} {}) operator={}",
                site.getId(), site.getSiteCode(), area.getAreaCode(), lngLat[0], lngLat[1], operatorId);
        return siteMapper.selectById(site.getId());
    }

    /* ==================== 校验与工具 ==================== */

    /** 区域必须存在、是 AREA、且启用；样点挂在停用区域上没有意义 */
    private WorkArea requireActiveArea(Long areaId) {
        if (areaId == null) {
            throw new BizException(422, "请选择所属作业区");
        }
        WorkArea area = siteMapper.selectAreaById(areaId);
        if (area == null) {
            throw new BizException(404, "所属作业区不存在或已删除");
        }
        if (!"AREA".equals(area.getNodeType())) {
            throw new BizException(422, "样点只能挂在「区域」下，不能挂在分区「" + area.getAreaName() + "」");
        }
        if (!"ACTIVE".equals(area.getStatus())) {
            throw new BizException(409, "所属区域「" + area.getAreaName() + "」已停用，先启用再添加样点");
        }
        return area;
    }

    /** 坐标必填 + 位数截到 6 位 + 范围校验（最常见的问题是经纬度写反） */
    private BigDecimal[] requireCoordinates(BigDecimal lng, BigDecimal lat) {
        if (lng == null || lat == null) {
            throw new BizException(422, "请取点或填写经纬度");
        }
        double x = lng.doubleValue();
        double y = lat.doubleValue();
        if (x < LNG_MIN || x > LNG_MAX || y < LAT_MIN || y > LAT_MAX) {
            throw new BizException(422, "经纬度超出中国范围，请检查是否把经度和纬度填反了（当前 "
                    + x + ", " + y + "）");
        }
        return new BigDecimal[]{BigDecimal.valueOf(GeoUtil.round6(x)), BigDecimal.valueOf(GeoUtil.round6(y))};
    }

    /** 空间校验：点必须落在区域内；圆形区域用服务端现算的 64 边形 */
    private void assertInsideArea(WorkArea area, BigDecimal lng, BigDecimal lat) {
        String geo = area.getBoundaryGeojson();
        if ((geo == null || geo.trim().isEmpty())
                && "CIRCLE".equals(area.getBoundaryType())
                && area.getCenterLng() != null && area.getCenterLat() != null && area.getRadiusM() != null) {
            geo = GeoUtil.circleGeoJson(area.getCenterLng().doubleValue(),
                    area.getCenterLat().doubleValue(), area.getRadiusM().doubleValue());
        }
        if (geo == null || geo.trim().isEmpty()) {
            throw new BizException(409, "所属区域「" + area.getAreaName()
                    + "」还没有边界，无法校验样点位置，请先补绘区域边界");
        }
        int inside;
        try {
            inside = siteMapper.countPointInside(geo, lng, lat);
        } catch (Exception e) {
            log.warn("样点空间校验失败 areaId={} : {}", area.getId(), e.getMessage());
            throw new BizException(422, "区域边界无法识别，请重新绘制区域边界后再取点");
        }
        if (inside <= 0) {
            throw new BizException(422, "取点位置不在区域「" + area.getAreaName()
                    + "」范围内，请把样点放在区域内");
        }
    }

    /**
     * 生成编号 {@code SS-{区域编号}-NN}，NN 两位、超过 99 自然进位成三位。
     *
     * <p>用 {@code MAX(CAST(SUBSTRING(...) AS UNSIGNED))} 取序号，再 +1；
     * 不用 {@code LIKE '%SS%'} 也不用字符串 {@code MAX()}——后者会把 SS-9 判成比 SS-10 大。</p>
     */
    private String generateCode(String areaCode, Long excludeId) {
        String prefix = "SS-" + areaCode + "-";
        Integer max = siteMapper.selectMaxSeq(prefix);
        int next = (max == null ? 0 : max) + 1;
        String code;
        do {
            code = prefix + String.format("%02d", next++);
        } while (siteMapper.countByCode(code, excludeId) > 0 && next < 10000);
        return code;
    }

    private String normalizeSource(String source, String fallback) {
        String s = trim(source);
        if (s.isEmpty()) {
            return fallback;
        }
        if (!"GPS".equals(s) && !"MAP_PICK".equals(s) && !"MANUAL".equals(s) && !"SIMULATED".equals(s)) {
            throw new BizException(422, "取点方式只能是 GPS / MAP_PICK / MANUAL / SIMULATED");
        }
        return s;
    }

    private String requireName(String name, String emptyMessage) {
        String n = trim(name);
        if (n.isEmpty()) {
            throw new BizException(422, emptyMessage);
        }
        return limit(n, 100);
    }

    private BigDecimal checkElevation(BigDecimal elevation) {
        if (elevation == null) {
            return null;
        }
        double v = elevation.doubleValue();
        if (v < -500 || v > 9000) {
            throw new BizException(422, "海拔数值不合理（应在 -500 ~ 9000 米之间）");
        }
        return BigDecimal.valueOf(Math.round(v * 100) / 100.0);
    }

    private String limit(String s, int max) {
        String v = trim(s);
        return v.isEmpty() ? null : (v.length() > max ? v.substring(0, max) : v);
    }

    private String trim(String s) {
        return s == null ? "" : s.trim();
    }
}
