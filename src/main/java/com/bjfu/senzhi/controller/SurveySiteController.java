package com.bjfu.senzhi.controller;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.dto.Result;
import com.bjfu.senzhi.entity.SurveySite;
import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.entity.WorkArea;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.service.RoleService;
import com.bjfu.senzhi.service.SurveySiteService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.servlet.http.HttpServletRequest;
import java.util.Arrays;
import java.util.List;

/**
 * 样点管理 Controller —— 成员7。
 *
 * <p>前缀按全组规范：</p>
 * <ul>
 *   <li>页面：{@code /admin/site/list}、{@code /admin/site/new}、{@code /admin/site/edit}</li>
 *   <li>JSON：{@code /api/site/list|save|update|delete|areas}</li>
 * </ul>
 *
 * <p>权限码用 {@code AREA}（样点是作业区的组成部分，初始化数据里作业区那一组权限就是 AREA），
 * 不另造新码。</p>
 */
@Controller
public class SurveySiteController {

    private static final Logger log = LoggerFactory.getLogger(SurveySiteController.class);

    private static final String PERM_SITE = "AREA";

    @Autowired
    private SurveySiteService siteService;

    @Autowired
    private RoleService roleService;

    /* ==================== 页面 ==================== */

    @RequestMapping(value = "/admin/site/list", method = RequestMethod.GET)
    public String list(@RequestParam(value = "pageNum", required = false, defaultValue = "1") int pageNum,
                       @RequestParam(value = "pageSize", required = false, defaultValue = "10") int pageSize,
                       @RequestParam(value = "orgId", required = false) Long orgId,
                       @RequestParam(value = "areaId", required = false) Long areaId,
                       @RequestParam(value = "keyword", required = false) String keyword,
                       Model model, HttpServletRequest request) {
        // 第一道：没有 AREA 功能位直接 403（页面走 error.jsp），同作业区列表
        requireFunc(request, PERM_SITE);
        PageResult<SurveySite> page = siteService.page(new PageQuery(pageNum, pageSize), orgId, areaId, keyword);
        model.addAttribute("page", page);
        model.addAttribute("pageSizes", Arrays.asList(10, 20, 50, 100));
        model.addAttribute("areas", siteService.areaOptions(orgId));
        model.addAttribute("filterOrgId", orgId);
        model.addAttribute("filterAreaId", areaId);
        model.addAttribute("filterKeyword", keyword);
        model.addAttribute("canManage", canManage(request));
        return "site/list";
    }

    @RequestMapping(value = "/admin/site/new", method = RequestMethod.GET)
    public String create(@RequestParam(value = "areaId", required = false) Long areaId,
                         Model model, HttpServletRequest request) {
        requireFunc(request, PERM_SITE);
        model.addAttribute("mode", "new");
        model.addAttribute("site", new SurveySite());
        model.addAttribute("presetAreaId", areaId);
        model.addAttribute("areas", siteService.areaOptions(null));
        return "site/form";
    }

    @RequestMapping(value = "/admin/site/edit", method = RequestMethod.GET)
    public String edit(@RequestParam(value = "id", required = false) Long id,
                       Model model, HttpServletRequest request) {
        requireFunc(request, PERM_SITE);
        if (id == null) {
            return "redirect:/admin/site/list";
        }
        model.addAttribute("site", siteService.detail(id));
        model.addAttribute("mode", "edit");
        model.addAttribute("areas", siteService.areaOptions(null));
        return "site/form";
    }

    /* ==================== JSON 接口 ==================== */

    @RequestMapping(value = "/api/site/list", method = RequestMethod.GET)
    @ResponseBody
    public Result<PageResult<SurveySite>> listData(
            @RequestParam(value = "pageNum", required = false, defaultValue = "1") int pageNum,
            @RequestParam(value = "pageSize", required = false, defaultValue = "10") int pageSize,
            @RequestParam(value = "orgId", required = false) Long orgId,
            @RequestParam(value = "areaId", required = false) Long areaId,
            @RequestParam(value = "keyword", required = false) String keyword,
            HttpServletRequest request) {
        try {
            requireFunc(request, PERM_SITE);
            return Result.ok(siteService.page(new PageQuery(pageNum, pageSize), orgId, areaId, keyword));
        } catch (BizException e) {
            return Result.fail(e.getCode(), e.getMessage());
        } catch (Exception e) {
            log.error("查询样点失败（系统）", e);
            return Result.fail(500, "查询失败：系统异常，请查看控制台日志");
        }
    }

    /** 可选作业区（带边界，供表单地图画轮廓；也供移动端选择作业区） */
    @RequestMapping(value = "/api/site/areas", method = RequestMethod.GET)
    @ResponseBody
    public Result<List<WorkArea>> areas(@RequestParam(value = "orgId", required = false) Long orgId,
                                        HttpServletRequest request) {
        try {
            requireFunc(request, PERM_SITE);
            return Result.ok(siteService.areaOptions(orgId));
        } catch (BizException e) {
            return Result.fail(e.getCode(), e.getMessage());
        } catch (Exception e) {
            log.error("查询可选区域失败（系统）", e);
            return Result.fail(500, "查询失败：系统异常，请查看控制台日志");
        }
    }

    @RequestMapping(value = "/api/site/save", method = RequestMethod.POST)
    @ResponseBody
    public Result<SurveySite> save(@RequestBody SurveySite form, HttpServletRequest request) {
        try {
            requireFunc(request, PERM_SITE);
            return Result.ok(siteService.create(form, currentUserId(request)));
        } catch (BizException e) {
            log.info("新建样点失败（业务）：{}", e.getMessage());
            return Result.fail(e.getCode(), e.getMessage());
        } catch (Exception e) {
            log.error("新建样点失败（系统）", e);
            return Result.fail(500, "保存失败：系统异常，请查看控制台日志");
        }
    }

    @RequestMapping(value = "/api/site/update", method = RequestMethod.POST)
    @ResponseBody
    public Result<SurveySite> update(@RequestBody SurveySite form, HttpServletRequest request) {
        try {
            requireFunc(request, PERM_SITE);
            return Result.ok(siteService.update(form, currentUserId(request)));
        } catch (BizException e) {
            log.info("编辑样点失败（业务）：{}", e.getMessage());
            return Result.fail(e.getCode(), e.getMessage());
        } catch (Exception e) {
            log.error("编辑样点失败（系统）", e);
            return Result.fail(500, "保存失败：系统异常，请查看控制台日志");
        }
    }

    @RequestMapping(value = "/api/site/delete", method = RequestMethod.POST)
    @ResponseBody
    public Result<String> delete(@RequestParam(value = "id", required = false) Long id,
                                 HttpServletRequest request) {
        try {
            requireFunc(request, PERM_SITE);
            siteService.remove(id, currentUserId(request));
            return Result.ok("已删除");
        } catch (BizException e) {
            log.info("删除样点失败（业务）：{}", e.getMessage());
            return Result.fail(e.getCode(), e.getMessage());
        } catch (Exception e) {
            log.error("删除样点失败（系统）", e);
            return Result.fail(500, "删除失败：系统异常，请查看控制台日志");
        }
    }

    /* ==================== 鉴权 ==================== */

    private boolean canManage(HttpServletRequest request) {
        Long userId = currentUserId(request);
        return userId != null && roleService.hasFunc(userId, PERM_SITE);
    }

    private void requireFunc(HttpServletRequest request, String permCode) {
        Long userId = currentUserId(request);
        if (userId == null) {
            throw new BizException(401, "登录已失效，请重新登录");
        }
        if (!roleService.hasFunc(userId, permCode)) {
            throw new BizException(403, "没有权限执行该操作（缺少 " + permCode + "）");
        }
    }

    private Long currentUserId(HttpServletRequest request) {
        Object u = request.getAttribute("loginUser");
        if (u instanceof SysUser) {
            return ((SysUser) u).getId();
        }
        javax.servlet.http.HttpSession session = request.getSession(false);
        Object fromSession = (session == null) ? null : session.getAttribute("loginUser");
        return (fromSession instanceof SysUser) ? ((SysUser) fromSession).getId() : null;
    }
}
