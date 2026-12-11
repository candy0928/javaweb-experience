package com.bjfu.senzhi.controller;

import com.bjfu.senzhi.dto.Result;
import com.bjfu.senzhi.entity.SurveySite;
import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.entity.WorkArea;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.site.SurveySiteMapper;
import com.bjfu.senzhi.service.RoleService;
import com.bjfu.senzhi.service.site.SurveySiteService;
import com.bjfu.senzhi.util.GeoUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

/**
 * GPS 上报接口 —— 成员7。
 *
 * <p>给移动端用：野外作业人员打开页面，浏览器 `navigator.geolocation` 拿到坐标，
 * POST 到 {@code /api/gps/report}，服务端校验落点后生成一条样点。</p>
 *
 * <ul>
 *   <li>{@code POST /api/gps/report}：{@code {areaId, lng, lat, elevation?, siteName?}} → 返回新建样点</li>
 *   <li>{@code GET  /api/gps/check}：{@code areaId & lng & lat} → 只判断在不在区域内，不落库</li>
 * </ul>
 *
 * <p>权限：{@code TASK_EXEC}（作业人员）或 {@code AREA}（单位管理者）任一即可——
 * 野外采集靠前者，管理端补录靠后者。</p>
 */
@Controller
public class GpsController {

    private static final Logger log = LoggerFactory.getLogger(GpsController.class);

    @Autowired
    private SurveySiteService siteService;

    @Autowired
    private SurveySiteMapper siteMapper;

    @Autowired
    private RoleService roleService;

    /** 上报并落成样点 */
    @RequestMapping(value = "/api/gps/report", method = RequestMethod.POST)
    @ResponseBody
    public Result<SurveySite> report(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        try {
            Long userId = requireFieldUser(request);
            Long areaId = toLong(body.get("areaId"));
            BigDecimal lng = toDecimal(body.get("lng"));
            BigDecimal lat = toDecimal(body.get("lat"));
            BigDecimal elevation = toDecimal(body.get("elevation"));
            Object name = body.get("siteName");

            SurveySite site = siteService.reportGps(areaId, lng, lat, elevation,
                    name == null ? null : String.valueOf(name), userId);
            return Result.ok(site);
        } catch (BizException e) {
            log.info("GPS 上报失败（业务）：{}", e.getMessage());
            return Result.fail(e.getCode(), e.getMessage());
        } catch (Exception e) {
            log.error("GPS 上报失败（系统）", e);
            return Result.fail(500, "上报失败：系统异常，请查看控制台日志");
        }
    }

    /** 只校验落点是否在区域内（移动端"到达确认"用，不写库） */
    @RequestMapping(value = "/api/gps/check", method = RequestMethod.GET)
    @ResponseBody
    public Result<Map<String, Object>> check(@RequestParam(value = "areaId", required = false) Long areaId,
                                             @RequestParam(value = "lng", required = false) BigDecimal lng,
                                             @RequestParam(value = "lat", required = false) BigDecimal lat,
                                             HttpServletRequest request) {
        try {
            requireFieldUser(request);
            WorkArea area = siteMapper.selectAreaById(areaId);
            if (area == null) {
                throw new BizException(404, "作业区不存在或已删除");
            }
            if (lng == null || lat == null) {
                throw new BizException(422, "缺少经纬度");
            }
            String geo = area.getBoundaryGeojson();
            if ((geo == null || geo.trim().isEmpty()) && "CIRCLE".equals(area.getBoundaryType())
                    && area.getCenterLng() != null && area.getCenterLat() != null && area.getRadiusM() != null) {
                geo = GeoUtil.circleGeoJson(area.getCenterLng().doubleValue(),
                        area.getCenterLat().doubleValue(), area.getRadiusM().doubleValue());
            }
            int inside = (geo == null || geo.trim().isEmpty()) ? 0 : siteMapper.countPointInside(geo, lng, lat);

            Map<String, Object> data = new HashMap<>();
            data.put("inside", inside > 0);
            data.put("areaId", area.getId());
            data.put("areaCode", area.getAreaCode());
            data.put("areaName", area.getAreaName());
            return Result.ok(data);
        } catch (BizException e) {
            log.info("GPS 落点校验失败（业务）：{}", e.getMessage());
            return Result.fail(e.getCode(), e.getMessage());
        } catch (Exception e) {
            log.error("GPS 落点校验失败（系统）", e);
            return Result.fail(500, "校验失败：系统异常，请查看控制台日志");
        }
    }

    /* ==================== 鉴权 ==================== */

    private Long requireFieldUser(HttpServletRequest request) {
        Object u = request.getAttribute("loginUser");
        SysUser user = (u instanceof SysUser) ? (SysUser) u
                : (SysUser) (request.getSession(false) == null ? null
                        : request.getSession(false).getAttribute("loginUser"));
        if (user == null) {
            throw new BizException(401, "登录已失效，请重新登录");
        }
        boolean allowed = roleService.hasFunc(user.getId(), "TASK_EXEC")
                || roleService.hasFunc(user.getId(), "AREA");
        if (!allowed) {
            throw new BizException(403, "没有权限上报 GPS（需要 TASK_EXEC 或 AREA）");
        }
        return user.getId();
    }

    private Long toLong(Object v) {
        if (v == null) {
            return null;
        }
        if (v instanceof Number) {
            return ((Number) v).longValue();
        }
        try {
            return Long.valueOf(String.valueOf(v).trim());
        } catch (NumberFormatException e) {
            throw new BizException(422, "areaId 不是合法数字：" + v);
        }
    }

    private BigDecimal toDecimal(Object v) {
        if (v == null) {
            return null;
        }
        if (v instanceof Number) {
            return BigDecimal.valueOf(((Number) v).doubleValue());
        }
        try {
            return new BigDecimal(String.valueOf(v).trim());
        } catch (NumberFormatException e) {
            throw new BizException(422, "经纬度不是合法数字：" + v);
        }
    }
}
