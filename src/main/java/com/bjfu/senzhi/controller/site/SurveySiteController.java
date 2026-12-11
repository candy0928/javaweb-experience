package com.bjfu.senzhi.controller.site;

import com.bjfu.senzhi.dto.DeleteResult;
import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.dto.Result;
import com.bjfu.senzhi.entity.SurveySite;
import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.entity.WorkArea;
import com.bjfu.senzhi.util.BatchDeleteRunner;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.service.area.AreaService;
import com.bjfu.senzhi.service.DataScopeService;
import com.bjfu.senzhi.service.RoleService;
import com.bjfu.senzhi.service.site.SurveySiteService;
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

    /** 数据范围：单位管理者只能看/改本单位（任务书 91 行） */
    @Autowired
    private DataScopeService dataScopeService;

    /** 建/改样点时查目标区域的归属，用来判范围 */
    @Autowired
    private AreaService areaService;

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
        // 第二道：范围（null=全量）
        Long scopeOrgId = dataScopeService.readScope(currentUserId(request), PERM_SITE);
        PageResult<SurveySite> page = siteService.page(new PageQuery(pageNum, pageSize), scopeOrgId, orgId, areaId, keyword);
        model.addAttribute("page", page);
        model.addAttribute("pageSizes", Arrays.asList(10, 20, 50, 100));
        model.addAttribute("areas", siteService.areaOptions(scopeOrgId));
        model.addAttribute("filterOrgId", orgId);
        model.addAttribute("filterAreaId", areaId);
        model.addAttribute("filterKeyword", keyword);
        model.addAttribute("canManage", canManage(request));
        model.addAttribute("scopeOrgId", scopeOrgId);
        return "site/list";
    }

    /**
     * 样点区域地图：只读总览，把数据范围内所有样点画在一张图上。
     *
     * <p>和作业区的 /area/overview 是同一套做法，但看的是点要素而不是边界；
     * 一次取 300 条够演示用，取不完就在页面上提示。</p>
     */
    @RequestMapping(value = "/admin/site/overview", method = RequestMethod.GET)
    public String overview(Model model, HttpServletRequest request) {
        requireFunc(request, PERM_SITE);
        Long scopeOrgId = dataScopeService.readScope(currentUserId(request), PERM_SITE);
        PageResult<SurveySite> page = siteService.page(new PageQuery(1, 300), scopeOrgId, null, null, null);
        model.addAttribute("sites", page.getList());
        model.addAttribute("siteTotal", page.getTotal());
        return "site/overview";
    }

    @RequestMapping(value = "/admin/site/new", method = RequestMethod.GET)
    public String create(@RequestParam(value = "areaId", required = false) Long areaId,
                         Model model, HttpServletRequest request) {
        requireFunc(request, PERM_SITE);
        Long scopeOrgId = dataScopeService.readScope(currentUserId(request), PERM_SITE);
        if (areaId != null) {
            // 从"某区域下加点"跳过来时，先确认这个区域在本单位范围
            dataScopeService.requireSameOrg(currentUserId(request), areaService.detail(areaId).getOrgId());
        }
        model.addAttribute("mode", "new");
        model.addAttribute("site", new SurveySite());
        model.addAttribute("presetAreaId", areaId);
        model.addAttribute("areas", siteService.areaOptions(scopeOrgId));
        return "site/form";
    }

    @RequestMapping(value = "/admin/site/edit", method = RequestMethod.GET)
    public String edit(@RequestParam(value = "id", required = false) Long id,
                       Model model, HttpServletRequest request) {
        requireFunc(request, PERM_SITE);
        if (id == null) {
            return "redirect:/admin/site/list";
        }
        Long scopeOrgId = dataScopeService.readScope(currentUserId(request), PERM_SITE);
        SurveySite site = siteService.detail(id);
        dataScopeService.requireSameOrg(currentUserId(request), site.getOrgId());
        model.addAttribute("site", site);
        model.addAttribute("mode", "edit");
        model.addAttribute("areas", siteService.areaOptions(scopeOrgId));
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
            Long scopeOrgId = dataScopeService.readScope(currentUserId(request), PERM_SITE);
            return Result.ok(siteService.page(new PageQuery(pageNum, pageSize), scopeOrgId, orgId, areaId, keyword));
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
            // 前端传的 orgId 只当"想筛哪个单位"，真正取数的范围以 readScope 为准
            Long scopeOrgId = dataScopeService.readScope(currentUserId(request), PERM_SITE);
            return Result.ok(siteService.areaOptions(scopeOrgId != null ? scopeOrgId : orgId));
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
            // 归属由区域继承，所以只要目标区域在本单位范围内就不会越界；
            // 换 areaId 挂到别人单位的区域，在这里就被拦
            if (form != null) {
                dataScopeService.requireSameOrg(currentUserId(request),
                        areaService.detail(form.getAreaId()).getOrgId());
            }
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
            Long userId = currentUserId(request);
            // 目标校验先看库里的样点归属，再看新选区域是否本单位：两道都过才允许改
            if (form != null && form.getId() != null) {
                dataScopeService.requireSameOrg(userId, siteService.detail(form.getId()).getOrgId());
            }
            if (form != null && form.getAreaId() != null) {
                dataScopeService.requireSameOrg(userId, areaService.detail(form.getAreaId()).getOrgId());
            }
            return Result.ok(siteService.update(form, userId));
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
            Long userId = currentUserId(request);
            dataScopeService.requireSameOrg(userId, siteService.detail(id).getOrgId());
            siteService.remove(id, userId);
            return Result.ok("已删除");
        } catch (BizException e) {
            log.info("删除样点失败（业务）：{}", e.getMessage());
            return Result.fail(e.getCode(), e.getMessage());
        } catch (Exception e) {
            log.error("删除样点失败（系统）", e);
            return Result.fail(500, "删除失败：系统异常，请查看控制台日志");
        }
    }

    /**
     * 批量删除样点：接口形状与 {@code /api/area/batchDelete} 完全一致，
     * 前端公共 ListUI 直接复用——提交几条就保证 成功数+失败数 == 条数。
     * 逐条判数据范围，一条越权不影响其他条，原因进 failList。
     */
    @RequestMapping(value = "/api/site/batchDelete", method = RequestMethod.POST)
    @ResponseBody
    public Result<DeleteResult> batchDelete(@RequestParam(value = "ids[]", required = false) List<Long> ids,
                                            HttpServletRequest request) {
        if (!canManage(request)) {
            return Result.fail(403, "没有权限删除样点");
        }
        if (ids == null || ids.isEmpty()) {
            return Result.fail(422, "请先选择要删除的样点");
        }
        if (ids.size() > 100) {
            return Result.fail(422, "一次最多删除 100 条，请分批操作");
        }
        if (ids.contains(null)) {
            return Result.fail(422, "参数不合法：存在空 id");
        }
        final Long operatorId = currentUserId(request);
        DeleteResult result = BatchDeleteRunner.run(ids, new BatchDeleteRunner.Deleter() {
            @Override
            public String deleteOne(Long id) {
                try {
                    dataScopeService.requireSameOrg(operatorId, siteService.detail(id).getOrgId());
                    siteService.remove(id, operatorId);
                    return null;
                } catch (BizException e) {
                    return e.getMessage();
                } catch (Exception e) {
                    log.error("删除样点失败 id=" + id, e);
                    return "系统异常，请刷新后核实";
                }
            }
        });
        return Result.ok(result);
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
