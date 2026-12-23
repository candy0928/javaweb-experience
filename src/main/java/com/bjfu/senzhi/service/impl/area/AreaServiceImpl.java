package com.bjfu.senzhi.service.impl.area;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.entity.WorkArea;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.AreaMapper;
import com.bjfu.senzhi.service.area.AreaService;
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

    /**
     * 面积下限（平方米）：小于 1 ㎡ 视为"围不出面"的退化图形。
     * 取 1 而不是更大，是为了不误伤真正的小样地（10m×10m=100㎡ 远大于阈值），
     * 同时能挡住"三点几乎共线"这种面积≈0 的脏数据。
     */
    private static final double MIN_AREA_M2 = 1.0;

    @Autowired
    private AreaMapper areaMapper;

    @Autowired
    private BizHistoryService bizHistoryService;

    @Override
    public PageResult<WorkArea> page(PageQuery query, Long orgId) {
        return page(query, orgId, null, null);
    }

    @Override
    public PageResult<WorkArea> page(PageQuery query, Long orgId, String keyword, String status) {
        PageQuery q = (query == null) ? new PageQuery() : query;
        // 关键词两端空格去掉；列表页允许空着查，不把空串传进 SQL 免得 LIKE '%%' 白扫一遍
        String kw = (keyword == null) ? null : keyword.trim();
        if (kw != null && kw.isEmpty()) { kw = null; }
        String st = (status == null) ? null : status.trim();
        if (st != null && st.isEmpty()) { st = null; }

        int total = areaMapper.countFiltered(orgId, kw, st);//统计符合条件的记录数，前端分页用
        List<WorkArea> list = areaMapper.selectPageFiltered(q.getOffset(), q.getPageSize(), orgId, kw, st);
        return PageResult.of(total, q, list);
    }

    @Override
    public List<WorkArea> listAll() {
        return areaMapper.selectAll();
    }

    @Override
    public List<WorkArea> projectOptions(Long orgId) {
        return areaMapper.selectProjectOptions(orgId);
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

        // ②' 分区编辑必须重跑包含校验：编辑能改边界，不校验就能把分区拖到父区外面去
        //     （组长评审指出的正确性问题）。区域自己编辑不需要，因为它没有父区。
        if ("ZONE".equals(old.getNodeType())) {
            if (old.getParentId() == null) {
                throw new BizException(409, "该分区没有所属区域，数据异常，请刷新列表核实");
            }
            assertInsideParent(requireArea(old.getParentId()), form.getBoundaryGeojson());
        }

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
        form.setChangeReason(("ZONE".equals(old.getNodeType()) ? "编辑分区（更新至 v" : "编辑作业区（边界/信息更新至 v")
                + nextVersion + "）");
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

        int sites = areaMapper.countSites(id);
        if (sites > 0) {
            throw new BizException(409, "该区域下还有 " + sites + " 个样点，请先删除样点；"
                    + "如果要停止使用，请改成「停用」");
        }

        int tasks = areaMapper.countFieldTasks(id);
        if (tasks > 0) {
            throw new BizException(409, "已有 " + tasks + " 个野外任务引用该作业区，按规范只能停用，不能删除");
        }

        // 多对多另一端：被项目挂在 project_area 里。直接删会让项目的中间表留下指向空区域的绑定，
        // 项目详情虽然查不到它，但 project_area 会变成脏数据，所以先要求解绑。
        int bindings = areaMapper.countProjectBindings(id);
        if (bindings > 0) {
            throw new BizException(409, "该作业区已被 " + bindings
                    + " 个项目引用，请先在项目里取消勾选（或先删除项目）再删区域");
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

    /* ==================== 分区（任务包 B） ==================== */

    @Override
    public List<WorkArea> listZones(Long parentId) {
        if (parentId == null) {
            return new ArrayList<WorkArea>();
        }
        return areaMapper.selectZones(parentId);
    }

    /**
     * 新建分区：父区可用性 → 归属一致 → 边界合法 → 落在父区内 → 生成编码 → 落库 + 版本。
     *
     * <p>最容易漏的是第 4 步。前端地图只是"提示"，用户完全可以用 Postman 直接发一个
     * 覆盖整个北京市的多边形；所以包含校验必须在服务端用 {@code ST_Contains} 再做一次。</p>
     */
    @Override
    @Transactional
    public WorkArea createZone(WorkArea form, Long operatorId) {
        if (form == null) {
            throw new BizException(422, "提交内容为空");
        }
        if (form.getParentId() == null) {
            throw new BizException(422, "请先选择所属区域：分区必须挂在某个区域下面");
        }

        // ① 父区必须可用：存在、是区域、没停用、有边界可比
        WorkArea parent = requireArea(form.getParentId());
        if (!"AREA".equals(parent.getNodeType())) {
            throw new BizException(422, "只能在「区域」下面建分区，分区不能再嵌分区");
        }
        if (!"ACTIVE".equals(parent.getStatus())) {
            throw new BizException(409,
                    "所属区域「" + parent.getAreaName() + "」已停用，请先启用再建分区");
        }

        // ② 归属只能继承，不能自己挑：分区跑到别的单位/项目下，后面统计全乱
        if (form.getOrgId() != null && !form.getOrgId().equals(parent.getOrgId())) {
            throw new BizException(422, "分区的所属单位必须与区域一致，不能单独修改");
        }
        if (form.getProjectId() != null && parent.getProjectId() != null
                && !form.getProjectId().equals(parent.getProjectId())) {
            throw new BizException(422, "分区的所属项目必须与区域一致，不能单独修改");
        }
        form.setOrgId(parent.getOrgId());
        form.setProjectId(parent.getProjectId());

        // ③ 名称 / 边界类型 / 坐标：和新建区域同一套规则
        List<double[]> points = validateAndMeasure(form);
        Double areaSize = form.getAreaSize();

        // ④ 空间包含校验（服务端兜底）
        assertInsideParent(parent, form.getBoundaryGeojson());

        // ⑤ 编码：父区编码 + -Z + 序号
        form.setAreaCode(nextZoneCode(parent));
        form.setNodeType("ZONE");
        form.setStatus("ACTIVE");
        form.setVersionNo(1);
        form.setAreaSize(areaSize);
        form.setCreateBy(operatorId);
        form.setDeleted(0);

        areaMapper.insert(form);

        // ⑥ 有边界就有版本留痕，和主表同一事务
        form.setChangeReason("新建分区（所属区域 " + parent.getAreaCode() + "）");
        areaMapper.insertVersion(form);

        log.info("新建分区 id={} code={} name={} parent={} points={} area={}㎡ operator={}",
                form.getId(), form.getAreaCode(), form.getAreaName(),
                parent.getAreaCode(), points.size(), areaSize, operatorId);
        return form;
    }

    /**
     * 校验「子边界是否完全落在父区范围内」，新建分区与编辑分区共用这一处。
     *
     * <p>为什么必须在服务端做：前端地图只是"提示"，用户完全可以用 Postman 直接发一个
     * 覆盖整个北京市的多边形；所以真值判定要交给数据库的 {@code ST_Contains}。</p>
     */
    private void assertInsideParent(WorkArea parent, String childGeo) {
        String parentGeo = parentGeometry(parent);
        int inside;
        try {
            inside = areaMapper.countZoneInside(parentGeo, childGeo);
        } catch (Exception e) {
            // 几何非法（环没闭合、自交）会在这里抛 SQL 异常，转成用户看得懂的话
            log.warn("分区包含校验失败 parentId={} : {}", parent.getId(), e.getMessage());
            throw new BizException(422, "分区边界无法识别，请重新绘制（多边形必须首尾闭合且不自交）");
        }
        if (inside <= 0) {
            throw new BizException(422,
                    "分区超出所属区域「" + parent.getAreaName() + "」的范围，请把分区画在区域内");
        }
    }

    /**
     * 生成下一个分区编码：{@code WA-001} → {@code WA-001-Z3}。
     *
     * <p>规则和种子数据 {@code WA-001-Z1 / -Z2} 保持一致：不补零。
     * 所以不能直接用 {@code MAX(area_code)} 字符串比较（Z10 会排到 Z2 前面），
     * 要把后缀里的数字取出来比大小。</p>
     */
    private String nextZoneCode(WorkArea parent) {
        String parentCode = parent.getAreaCode();
        Pattern zoneRule = Pattern.compile("^" + Pattern.quote(parentCode) + "-Z(\\d+)$");
        int max = 0;
        List<String> codes = areaMapper.selectChildCodes(parent.getId());
        if (codes != null) {
            for (String code : codes) {
                if (code == null) {
                    continue;
                }
                Matcher m = zoneRule.matcher(code.trim());
                if (m.matches()) {
                    try {
                        max = Math.max(max, Integer.parseInt(m.group(1)));
                    } catch (NumberFormatException ignore) {
                        // 后缀不是数字就跳过，不影响生成
                    }
                }
            }
        }

        int seq = max + 1;
        String candidate = parentCode + "-Z" + seq;
        // 兜底：编码是全局唯一键，极端情况（别处手工建过同码）继续顺延
        while (areaMapper.countByCode(candidate) > 0) {
            seq++;
            candidate = parentCode + "-Z" + seq;
        }
        return candidate;
    }

    /**
     * 取一份能直接喂给 {@code ST_GeomFromGeoJSON} 的父区几何。
     *
     * <p>优先用库里存的 {@code boundary_geojson}。按组长评审要求，圆形在保存时
     * 已由服务端写入 64 边形快照，所以正常情况直接命中第一分支；只有历史数据
     * （如种子 {@code WA-003}，当时没存快照）才会走"按圆心+半径现算"的兜底。</p>
     */
    private String parentGeometry(WorkArea parent) {
        String geo = trim(parent.getBoundaryGeojson());
        if (!geo.isEmpty()) {
            return geo;
        }
        boolean circle = "CIRCLE".equals(parent.getBoundaryType());
        if (circle && parent.getCenterLng() != null && parent.getCenterLat() != null
                && parent.getRadiusM() != null && parent.getRadiusM() > 0) {
            return circleGeoJson(parent.getCenterLng(), parent.getCenterLat(), parent.getRadiusM());
        }
        throw new BizException(409, "所属区域「" + parent.getAreaName()
                + "」没有可用的边界坐标，无法校验分区范围，请先补绘父区边界");
    }

    /**
     * 圆 → 64 边形 GeoJSON（首尾闭合）。
     *
     * <p>半径换算成度数时除以"每度多少米"，<b>不要再乘 180/π</b>——前端 area-map.js。</p>
     */
    private String circleGeoJson(double lng, double lat, double radiusM) {
        final int n = 64;
        double meterPerLat = EARTH_RADIUS_M * Math.PI / 180.0;
        double meterPerLng = EARTH_RADIUS_M * Math.cos(Math.toRadians(lat)) * Math.PI / 180.0;
        double dLat = radiusM / meterPerLat;
        double dLng = radiusM / meterPerLng;

        double[][] pts = new double[n][2];
        for (int i = 0; i < n; i++) {
            double t = 2 * Math.PI * i / n;
            pts[i][0] = lng + dLng * Math.cos(t);
            pts[i][1] = lat + dLat * Math.sin(t);
        }

        StringBuilder sb = new StringBuilder(1024);
        sb.append("{\"type\":\"Polygon\",\"coordinates\":[[");
        for (int i = 0; i < n; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append('[').append(round6(pts[i][0])).append(',').append(round6(pts[i][1])).append(']');
        }
        // GeoJSON 要求环闭合：最后一个点回到起点
        sb.append(",[").append(round6(pts[0][0])).append(',').append(round6(pts[0][1])).append("]]]}");
        return sb.toString();
    }

    private double round6(double v) {
        return Math.round(v * 1e6) / 1e6;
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
            // 圆的几何一律由服务端按「圆心 + 半径」现算 64 边形作为快照落库，
            // 不采信前端传来的环：保存圆形 与 分区包含校验 必须是同一套算法（组长评审要求），
            // 否则前端算的大一点、服务端算的小一点，会出现"页面能画进去、接口说越界"。
            // 圆心/半径仍是唯一权威参数，每次保存都重算覆盖，改半径不会和历史几何打架。
            String circleSnapshot = circleGeoJson(form.getCenterLng(), form.getCenterLat(), form.getRadiusM());
            form.setBoundaryGeojson(circleSnapshot);
            points = parsePoints(circleSnapshot);
            if (points.size() < 3) {
                throw new BizException(422, "圆形区域的边界坐标生成失败，请检查圆心与半径");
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
            // 自交校验：轮廓线与自身交叉（"8 字形"、"蝴蝶结"）在库里能存，
            // 但面积、包含关系、分区边界全是错的，必须在这里挡掉。
            // 放在服务端而不是只放前端：前端能绕过（Postman 直接发 GeoJSON）。
            if (hasSelfIntersection(points)) {
                throw new BizException(422,
                        "边界轮廓存在自交（线与自身交叉），面积和所属关系都无法计算，请重新绘制");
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
        double areaSize = (points.size() >= 3) ? computeArea(points) : 0;
        // 面积下限：三个点几乎在一条直线上时面积趋近 0。这种"退化图形"能存进库，
        // 但列表里显示 0.00 公顷、成员8 拿去画任务范围等于没有范围，属于脏数据，必须挡在入口。
        if (areaSize < MIN_AREA_M2) {
            throw new BizException(422,
                    "这块地围不出有效面积（" + String.format(java.util.Locale.US, "%.2f", areaSize)
                            + " ㎡）：顶点几乎在一条直线上，请把点拉开、重新围出一个面");
        }
        form.setAreaSize(areaSize);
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

    /**
     * 判断多边形轮廓是否自交（除相邻边共端点外的任意两条边相交即为自交）。
     *
     * <p>为什么不直接用 MySQL 的 {@code ST_IsValid}：那要多一次库往返，而且
     * 建区域时父区还不存在，纯几何判断在 Java 里做完更快、也更好写单测。
     * 顶点数在几十到几百量级，O(n²) 完全够用。</p>
     */
    private boolean hasSelfIntersection(List<double[]> pts) {
        List<double[]> ring = new ArrayList<double[]>(pts);
        // 去掉首尾重复的闭合点：闭合是 GeoJSON 的写法约定，不参与相交判断
        if (ring.size() > 1) {
            double[] first = ring.get(0);
            double[] last = ring.get(ring.size() - 1);
            if (Math.abs(first[0] - last[0]) < 1e-9 && Math.abs(first[1] - last[1]) < 1e-9) {
                ring.remove(ring.size() - 1);
            }
        }
        int n = ring.size();
        if (n < 4) {
            return false;   // 三角形不可能自交
        }
        for (int i = 0; i < n; i++) {
            double[] a = ring.get(i);
            double[] b = ring.get((i + 1) % n);
            if (samePoint(a, b)) {
                continue;
            }
            for (int j = i + 1; j < n; j++) {
                // 相邻边共享端点，跳过（否则每个顶点都会被误判成自交）
                if (j == (i + 1) % n || (j + 1) % n == i) {
                    continue;
                }
                double[] c = ring.get(j);
                double[] d = ring.get((j + 1) % n);
                if (samePoint(c, d)) {
                    continue;
                }
                if (segmentsCross(a, b, c, d)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean samePoint(double[] p, double[] q) {
        return Math.abs(p[0] - q[0]) < 1e-9 && Math.abs(p[1] - q[1]) < 1e-9;
    }

    /**
     * 两条线段是否相交（含共线重叠）。标准"跨立 + 端点落在对方段上"判定。
     */
    private boolean segmentsCross(double[] p1, double[] p2, double[] p3, double[] p4) {
        double d1 = cross(p3, p4, p1);
        double d2 = cross(p3, p4, p2);
        double d3 = cross(p1, p2, p3);
        double d4 = cross(p1, p2, p4);
        // 严格跨立：p1、p2 分居 p3p4 两侧，且 p3、p4 分居 p1p2 两侧
        if (((d1 > 0 && d2 < 0) || (d1 < 0 && d2 > 0))
                && ((d3 > 0 && d4 < 0) || (d3 < 0 && d4 > 0))) {
            return true;
        }
        // 共线或端点触线：只要有一条边的端点落在另一条边上就算相交
        return (Math.abs(d1) < 1e-12 && onSegment(p3, p4, p1))
                || (Math.abs(d2) < 1e-12 && onSegment(p3, p4, p2))
                || (Math.abs(d3) < 1e-12 && onSegment(p1, p2, p3))
                || (Math.abs(d4) < 1e-12 && onSegment(p1, p2, p4));
    }

    /** 叉积 (b-a) × (c-a)，用符号判断点 c 在有向线段 ab 的哪一侧 */
    private double cross(double[] a, double[] b, double[] c) {
        return (b[0] - a[0]) * (c[1] - a[1]) - (b[1] - a[1]) * (c[0] - a[0]);
    }

    /** 已知 p 与线段 ab 共线，判断 p 是否落在 a、b 之间 */
    private boolean onSegment(double[] a, double[] b, double[] p) {
        return Math.min(a[0], b[0]) - 1e-12 <= p[0] && p[0] <= Math.max(a[0], b[0]) + 1e-12
                && Math.min(a[1], b[1]) - 1e-12 <= p[1] && p[1] <= Math.max(a[1], b[1]) + 1e-12;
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
