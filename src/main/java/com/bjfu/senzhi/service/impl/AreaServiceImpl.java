package com.bjfu.senzhi.service.impl;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.entity.WorkArea;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.AreaMapper;
import com.bjfu.senzhi.service.AreaService;
import com.bjfu.senzhi.service.BizHistoryService;
import com.bjfu.senzhi.util.StatusDict;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 作业区业务实现（成员7）。
 *
 * <p>第一轮竖切只做「新建区域」；第二轮补齐编辑、删除、启停：</p>
 * <ul>
 *   <li>新建 / 编辑：校验 → 算面积 → 主表与版本表同一事务（有边界必有版本）</li>
 *   <li>删除：按《批量删除规范》<b>只逻辑删</b>；有分区或有野外任务引用时拒绝，引导改「停用」</li>
 *   <li>启停：写 biz_history，状态变化可追溯</li>
 * </ul>
 */
@Service
public class AreaServiceImpl implements AreaService {

    private static final Logger log = LoggerFactory.getLogger(AreaServiceImpl.class);

    /** GeoJSON 里的一个坐标对：[经度, 纬度] */
    private static final Pattern LNG_LAT_PAIR =
            Pattern.compile("(-?\\d+(?:\\.\\d+)?)\\s*,\\s*(-?\\d+(?:\\.\\d+)?)");

    /** 地球长半轴（米），用于把经纬度换算成平面米制做面积估算 */
    private static final double EARTH_RADIUS_M = 6378137.0;

    @Autowired
    private AreaMapper areaMapper;

    @Autowired
    private BizHistoryService bizHistoryService;

    @Override
    public PageResult<WorkArea> page(PageQuery query) {
        PageQuery q = (query == null) ? new PageQuery() : query;
        int total = areaMapper.countAll();
        List<WorkArea> list = areaMapper.selectPage(q.getOffset(), q.getPageSize());
        return PageResult.of(total, q, list);
    }

    @Override
    public List<WorkArea> listAll() {
        return areaMapper.selectAll();
    }

    @Override
    public List<WorkArea> projectOptions() {
        return areaMapper.selectProjectOptions();
    }

    /**
     * 新建区域。
     *
     * <p>顺序很重要：先校验（避免脏数据进库）、再算面积、最后在一个事务里写
     * work_area + work_area_version 两张表——要么都成功，要么都不写。</p>
     */
    @Override
    @Transactional
    public WorkArea create(WorkArea form, Long operatorId) {
        if (form == null) {
            throw new BizException(422, "提交内容为空");
        }

        // ① 名称 / 边界 / 坐标：区域和编辑共用同一套校验
        List<double[]> points = validateAndMeasure(form);
        Double areaSize = form.getAreaSize();

        // ② 归属：单位必须有；项目可空
        checkOrg(form);

        // ③ 编码：前端没给就按「当前最大 id + 1」生成 WA-xxx，重复则顺延
        String areaCode = trim(form.getAreaCode());
        if (areaCode.isEmpty()) {
            Long maxId = areaMapper.selectMaxId();
            long seq = (maxId == null ? 0 : maxId) + 1;
            areaCode = String.format("WA-%03d", seq);
            while (areaMapper.countByCode(areaCode) > 0) {
                seq++;
                areaCode = String.format("WA-%03d", seq);
            }
        } else if (areaMapper.countByCode(areaCode) > 0) {
            throw new BizException(409, "区域编码 " + areaCode + " 已存在，请换一个");
        }

        // ④ 补齐系统字段（这些值不接受前端传，防止越权改状态）
        form.setAreaCode(areaCode);
        form.setNodeType("AREA");
        form.setParentId(null);
        form.setStatus("ACTIVE");
        form.setVersionNo(1);
        form.setAreaSize(areaSize);
        form.setCreateBy(operatorId);
        form.setDeleted(0);

        areaMapper.insert(form);

        // ⑤ 同一事务里补一条版本记录：有边界就必须有留痕
        form.setChangeReason("新建区域（地图绘制）");
        areaMapper.insertVersion(form);

        log.info("新建作业区 id={} code={} name={} type={} points={} area={}㎡ operator={}",
                form.getId(), form.getAreaCode(), form.getAreaName(),
                form.getBoundaryType(), points.size(), areaSize, operatorId);
        return form;
    }

    @Override
    public WorkArea detail(Long id) {
        return requireArea(id);
    }

    /**
     * 编辑作业区。
     *
     * <p>只允许改「名称 / 边界 / 归属 / 备注」。编码是业务标识，节点类型和父级属于层级关系，
     * 创建人、状态也不在这里改——把它们排除在外，避免一次编辑顺手把分区变成区域。</p>
     */
    @Override
    @Transactional
    public WorkArea update(WorkArea form, Long operatorId) {
        if (form == null || form.getId() == null) {
            throw new BizException(422, "缺少要编辑的作业区 id");
        }
        WorkArea old = requireArea(form.getId());

        // ① 名称 / 边界 / 坐标（与新建同一套校验）
        List<double[]> points = validateAndMeasure(form);
        Double areaSize = form.getAreaSize();

        // ② 归属
        checkOrg(form);

        // ③ 版本号 +1：每次边界变更都是一条新版本，旧版本留在 work_area_version 里
        int nextVersion = (old.getVersionNo() == null ? 1 : old.getVersionNo()) + 1;
        form.setVersionNo(nextVersion);
        form.setAreaSize(areaSize);
        form.setUpdateBy(operatorId);

        int rows = areaMapper.update(form);
        if (rows == 0) {
            // 并发：别人刚把它删了，update 的 WHERE deleted = 0 就不会命中
            throw new BizException(409, "保存失败：该作业区已被删除或状态已变化，请刷新列表后重试");
        }

        // ④ 版本记录（create_by 记本次操作人，不是最初创建人）
        //首版快照：编辑操作生成新版本记录，versionNo使用更新之后的版本号
        form.setChangeReason("编辑作业区（边界/信息更新至 v" + nextVersion + "）");
        form.setCreateBy(operatorId);
        areaMapper.insertVersion(form);

        // ⑤ 把不允许改的字段还原成库里的值，返回给页面时才不会误导
        form.setAreaCode(old.getAreaCode());
        form.setNodeType(old.getNodeType());
        form.setParentId(old.getParentId());
        form.setStatus(old.getStatus());
        form.setCreateBy(old.getCreateBy());
        form.setCreateTime(old.getCreateTime());

        log.info("编辑作业区 id={} code={} name={} type={} points={} area={}㎡ v{} operator={}",
                form.getId(), form.getAreaCode(), form.getAreaName(),
                form.getBoundaryType(), points.size(), areaSize, nextVersion, operatorId);
        return form;
    }

    /**
     * 删除作业区（逻辑删）。
     *
     * <p>《批量删除规范》§5 给 {@code work_area} 的规则是：物理删 ❌、可删条件「无执行记录」、
     * 不可删时「只能停用」、关联影响「历史任务保留」。所以这里做三道闸：</p>
     * <ol>
     *   <li>不存在 / 已删 → 404</li>
     *   <li>下面还有分区 → 409，先删分区</li>
     *   <li>已被野外任务引用 → 409，提示改停用</li>
     * </ol>
     */
    @Override
    @Transactional
    public void remove(Long id, Long operatorId) {
        if (id == null) {
            throw new BizException(422, "缺少要删除的作业区 id");
        }
        WorkArea old = requireArea(id);

        int zones = areaMapper.countZones(id);
        if (zones > 0) {
            throw new BizException(409, "该区域下还有 " + zones + " 个分区，请先删除分区再删区域");
        }

        int tasks = areaMapper.countFieldTasks(id);
        if (tasks > 0) {
            throw new BizException(409, "已有 " + tasks + " 个野外任务引用该作业区，按规范只能停用，不能删除");
        }

        int rows = areaMapper.softDelete(id, operatorId);
        if (rows == 0) {
            throw new BizException(409, "删除失败：该作业区可能已被他人删除，请刷新列表");
        }
        log.info("逻辑删除作业区 id={} code={} operator={}", id, old.getAreaCode(), operatorId);
    }

    @Override
    @Transactional
    public WorkArea changeStatus(Long id, String status, Long operatorId) {
        if (!StatusDict.isValid(StatusDict.AREA, status)) {
            throw new BizException(422, "状态不合法：" + status + "，只支持 ACTIVE / INACTIVE");
        }
        WorkArea old = requireArea(id);
        String fromStatus = old.getStatus();
        if (status.equals(fromStatus)) {
            throw new BizException(409, "当前已是「" + old.getStatusLabel() + "」，无需重复操作");
        }

        int rows = areaMapper.updateStatus(id, status, operatorId);
        if (rows == 0) {
            throw new BizException(409, "操作失败：该作业区可能已被删除，请刷新列表");
        }
        // 状态变化必须留痕（验收会查 biz_history）
        bizHistoryService.record(BizHistoryService.OBJ_WORK_AREA, id, fromStatus, status,
                "AREA_MANAGE", "ACTIVE".equals(status) ? "启用作业区" : "停用作业区");

        old.setStatus(status);
        old.setUpdateBy(operatorId);
        log.info("作业区状态变更 id={} {} -> {} operator={}",
                id, fromStatus, status, operatorId);
        return old;
    }

    /* ==================== 内部工具 ==================== */

    /** 取一条未删除的作业区，取不到抛 404 */
    private WorkArea requireArea(Long id) {
        if (id == null) {
            throw new BizException(422, "缺少作业区 id");
        }
        WorkArea area = areaMapper.selectById(id);
        if (area == null) {
            throw new BizException(404, "作业区不存在或已删除");
        }
        return area;
    }

    /**
     * 名称 + 边界类型 + 坐标校验，并把面积 / 中心点写回 form。
     *
     * <p>新建与编辑共用：两边规则必须完全一样，否则"新建能存的，编辑改一下就存不进去"，
     * 演示时最容易翻车。</p>
     *
     * @return 抽出来的顶点数组（用于日志和面积核对）
     */
    private List<double[]> validateAndMeasure(WorkArea form) {
        // ① 名称
        String name = trim(form.getAreaName());
        if (name.isEmpty()) {
            throw new BizException(422, "请填写区域名称");
        }
        if (name.length() > 100) {
            throw new BizException(422, "区域名称不能超过 100 字");
        }
        form.setAreaName(name);

        // ② 边界类型必须是状态字典里的合法值
        String boundaryType = trim(form.getBoundaryType());
        if (!StatusDict.isValid(StatusDict.BOUNDARY, boundaryType)) {
            throw new BizException(422, "边界类型不合法，只支持 多边形/矩形/圆形");
        }
        form.setBoundaryType(boundaryType);

        boolean circle = "CIRCLE".equals(boundaryType);
        List<double[]> points;

        if (circle) {
            // 圆形：中心点 + 半径必须有；GeoJSON 由前端按 64 边形生成，用于统一渲染与面积计算
            if (form.getCenterLng() == null || form.getCenterLat() == null) {
                throw new BizException(422, "圆形区域请先在地图上点击确定中心点");
            }
            if (form.getRadiusM() == null || form.getRadiusM() <= 0) {
                throw new BizException(422, "圆形区域请填写大于 0 的半径");
            }
            checkLngLat(form.getCenterLng(), form.getCenterLat());
            points = parsePoints(form.getBoundaryGeojson());
            if (points.size() < 3) {
                throw new BizException(422, "圆形区域的边界坐标缺失，请重新绘制");
            }
        } else {
            // 多边形 / 矩形：至少 3 个点才算一个面
            points = parsePoints(form.getBoundaryGeojson());
            if (points.size() < 3) {
                throw new BizException(422,
                        "边界至少需要 3 个点，当前只有 " + points.size() + " 个");
            }
            for (double[] p : points) {
                checkLngLat(p[0], p[1]);
            }
            // 中心点没传就取顶点平均，方便列表 / 后续按距离排序
            if (form.getCenterLng() == null || form.getCenterLat() == null) {
                double sx = 0, sy = 0;
                for (double[] p : points) {
                    sx += p[0];
                    sy += p[1];
                }
                form.setCenterLng(sx / points.size());
                form.setCenterLat(sy / points.size());
            }
        }

        // ③ 面积：服务端算，不信任前端传值（前端传的只当预览）
        form.setAreaSize(points.size() >= 3 ? computeArea(points) : null);
        return points;
    }

    /** 单位必填、项目可空且必须为正数 */
    private void checkOrg(WorkArea form) {
        if (form.getOrgId() == null || form.getOrgId() <= 0) {
            throw new BizException(422, "请选择所属单位");
        }
        if (form.getProjectId() != null && form.getProjectId() <= 0) {
            form.setProjectId(null);
        }
    }

    /**
     * 从 GeoJSON 文本里抽出所有 [经度, 纬度] 坐标对。
     *
     * <p>没有引入 JSON 解析器，用正则抽数对就够了——我们只需要"有哪些点"，
     * 不需要理解 GeoJSON 的层级结构。解析不出来返回空列表，由调用方统一报错。</p>
     */
    private List<double[]> parsePoints(String geojson) {
        List<double[]> list = new ArrayList<double[]>();
        if (geojson == null || geojson.trim().isEmpty()) {
            return list;
        }
        Matcher m = LNG_LAT_PAIR.matcher(geojson);
        while (m.find()) {
            try {
                double lng = Double.parseDouble(m.group(1));
                double lat = Double.parseDouble(m.group(2));
                list.add(new double[]{lng, lat});
            } catch (NumberFormatException ignore) {
                // 单个坐标坏了就跳过，不整单失败
            }
        }
        return list;
    }

    /**
     * 多边形面积（平方米）：先把经纬度按中心纬度投影成米制平面，再用鞋带公式。
     *
     * <p>几十平方公里以内误差 < 0.5%，课程演示足够；投影半径不取纬度平均值而取
     * 顶点平均纬度，避免南北跨度过大时面积偏小。</p>
     */
    private double computeArea(List<double[]> pts) {
        double latSum = 0;
        for (double[] p : pts) {
            latSum += p[1];
        }
        double lat0 = latSum / pts.size();
        double meterPerLng = EARTH_RADIUS_M * Math.cos(Math.toRadians(lat0)) * Math.PI / 180.0;
        double meterPerLat = EARTH_RADIUS_M * Math.PI / 180.0;

        double sum = 0;
        int n = pts.size();
        for (int i = 0; i < n; i++) {
            double[] a = pts.get(i);
            double[] b = pts.get((i + 1) % n);
            double x1 = a[0] * meterPerLng;
            double y1 = a[1] * meterPerLat;
            double x2 = b[0] * meterPerLng;
            double y2 = b[1] * meterPerLat;
            sum += x1 * y2 - x2 * y1;
        }
        return Math.abs(sum) / 2.0;
    }

    private void checkLngLat(double lng, double lat) {
        if (lng < -180 || lng > 180) {
            throw new BizException(422, "经度超出范围（-180 ~ 180）：" + lng);
        }
        if (lat < -90 || lat > 90) {
            throw new BizException(422, "纬度超出范围（-90 ~ 90）：" + lat);
        }
    }

    private String trim(String s) {
        return (s == null) ? "" : s.trim();
    }
}
