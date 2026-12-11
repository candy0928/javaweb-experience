package com.bjfu.senzhi.controller.project;

import com.bjfu.senzhi.dto.DeleteResult;
import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.dto.Result;
import com.bjfu.senzhi.entity.SurveyProject;
import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.util.BatchDeleteRunner;
import com.bjfu.senzhi.service.DataScopeService;
import com.bjfu.senzhi.service.RoleService;
import com.bjfu.senzhi.service.project.SurveyProjectService;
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
import java.util.Map;

/**
 * 调查项目 Controller —— 成员7 · 任务包E。
 *
 * <p>前缀按全组 2026-12-04 规范：页面 {@code /admin/project/**}，
 * JSON {@code /api/project/**}——和单位、样点、作业区同一套，不留旧路径。</p>
 *
 * <ul>
 *   <li>页面：{@code /admin/project/list}、{@code /admin/project/new}、{@code /admin/project/edit}</li>
 *   <li>JSON：{@code /api/project/{list,orgs,leaders,areas,save,update,status,delete}}</li>
 * </ul>
 *
 * <p>权限码用 {@code PROJECT}（初始化数据里 ORG_MANAGER 角色的授权列表就有它）。</p>
 */
@Controller
public class ProjectController {

    private static final Logger log = LoggerFactory.getLogger(ProjectController.class);

    private static final String PERM_PROJECT = "PROJECT";

    @Autowired
    private SurveyProjectService projectService;

    @Autowired
    private RoleService roleService;

    @Autowired
    private DataScopeService dataScopeService;

    /* ==================== 页面 ==================== */

    /** 项目列表页（支持按单位、状态、关键词过滤；单位管理者强制只看本单位） */
    @RequestMapping(value = "/admin/project/list", method = RequestMethod.GET)
    public String list(@RequestParam(value = "pageNum", required = false, defaultValue = "1") int pageNum,
                       @RequestParam(value = "pageSize", required = false, defaultValue = "10") int pageSize,
                       @RequestParam(value = "orgId", required = false) Long orgId,
                       @RequestParam(value = "status", required = false) String status,
                       @RequestParam(value = "keyword", required = false) String keyword,
                       Model model, HttpServletRequest request) {
        Long userId = currentUserId(request);
        requireFunc(request, PERM_PROJECT);
        Long scopeOrgId = dataScopeService.readScope(userId, PERM_PROJECT);
        // 非超管：忽略前端传的 orgId，一律用本单位（防止改 URL 看别家单位的项目）
        Long effectiveOrgId = (scopeOrgId != null) ? scopeOrgId : orgId;

        PageQuery query = new PageQuery(pageNum, pageSize);
        model.addAttribute("page", projectService.page(query, effectiveOrgId, status, keyword));
        model.addAttribute("pageSizes", Arrays.asList(10, 20, 50, 100));
        model.addAttribute("orgs", projectService.orgOptions(scopeOrgId));
        model.addAttribute("filterOrgId", effectiveOrgId);
        model.addAttribute("filterStatus", status);
        model.addAttribute("filterKeyword", keyword);
        model.addAttribute("statusOptions", com.bjfu.senzhi.util.StatusDict.options(com.bjfu.senzhi.util.StatusDict.PROJECT));
        model.addAttribute("canManage", canManage(request));
        model.addAttribute("scopeOrgId", scopeOrgId);
        // 筛选面板默认收起：判据必须是"用户这次真的提交了筛选项"，不能用 effectiveOrgId。
        // effectiveOrgId 在单位管理者身上恒非空（等于本单位），拿它判断会让单位管理者一进页面
        // 就看到展开的筛选框（2026-12-11 orgmgrA 实测复现）。
        boolean filterSubmitted = (keyword != null && !keyword.trim().isEmpty())
                || (status != null && !status.trim().isEmpty())
                || orgId != null;
        model.addAttribute("filterSubmitted", filterSubmitted);
        return "project/list";
    }

    /** 新建项目 */
    @RequestMapping(value = "/admin/project/new", method = RequestMethod.GET)
    public String create(@RequestParam(value = "orgId", required = false) Long orgId,
                         Model model, HttpServletRequest request) {
        requireFunc(request, PERM_PROJECT);
        Long scopeOrgId = dataScopeService.readScope(currentUserId(request), PERM_PROJECT);
        model.addAttribute("mode", "new");
        model.addAttribute("project", new SurveyProject());
        // 单位管理者：承担单位只能是本单位，直接预选
        model.addAttribute("presetOrgId", scopeOrgId != null ? scopeOrgId : orgId);
        model.addAttribute("orgs", projectService.orgOptions(scopeOrgId));
        model.addAttribute("scopeOrgId", scopeOrgId);
        return "project/form";
    }

    /** 编辑项目 */
    @RequestMapping(value = "/admin/project/edit", method = RequestMethod.GET)
    public String edit(@RequestParam(value = "id", required = false) Long id,
                       Model model, HttpServletRequest request) {
        requireFunc(request, PERM_PROJECT);
        if (id == null) {
            return "redirect:/admin/project/list";
        }
        Long userId = currentUserId(request);
        SurveyProject project;
        try {
            project = projectService.detail(id);
        } catch (BizException e) {
            return "redirect:/admin/project/list";
        }
        // 数据范围：别家单位的项目直接 403，不能靠列表里不显示按钮
        dataScopeService.requireSameOrg(userId, project.getOrgId());

        Long scopeOrgId = dataScopeService.readScope(userId, PERM_PROJECT);
        model.addAttribute("mode", "edit");
        model.addAttribute("project", project);
        model.addAttribute("orgs", projectService.orgOptions(scopeOrgId));
        model.addAttribute("scopeOrgId", scopeOrgId);
        // 编辑页需要把已绑定的区域勾上
        model.addAttribute("checkedAreaIds", project.getAreaIds());
        return "project/form";
    }

    /* ==================== JSON 接口 ==================== */

    @RequestMapping(value = "/api/project/list", method = RequestMethod.GET)
    @ResponseBody
    public Result<PageResult<SurveyProject>> listData(
            @RequestParam(value = "pageNum", required = false, defaultValue = "1") int pageNum,
            @RequestParam(value = "pageSize", required = false, defaultValue = "10") int pageSize,
            @RequestParam(value = "orgId", required = false) Long orgId,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "keyword", required = false) String keyword,
            HttpServletRequest request) {
        try {
            requireFunc(request, PERM_PROJECT);
            Long scopeOrgId = dataScopeService.readScope(currentUserId(request), PERM_PROJECT);
            Long effectiveOrgId = (scopeOrgId != null) ? scopeOrgId : orgId;
            return Result.ok(projectService.page(new PageQuery(pageNum, pageSize), effectiveOrgId, status, keyword));
        } catch (BizException e) {
            if (e.getCode() == 401 || e.getCode() == 403) { throw e; }
            return Result.fail(e.getCode(), e.getMessage());
        } catch (Exception e) {
            log.error("查询项目列表失败（系统）", e);
            return Result.fail(500, "查询失败：系统异常，请查看控制台日志");
        }
    }

    /** 承担单位下拉（单位管理者只返回本单位） */
    @RequestMapping(value = "/api/project/orgs", method = RequestMethod.GET)
    @ResponseBody
    public Result<java.util.List<Map<String, Object>>> orgs(HttpServletRequest request) {
        try {
            requireFunc(request, PERM_PROJECT);
            Long scopeOrgId = dataScopeService.readScope(currentUserId(request), PERM_PROJECT);
            return Result.ok(projectService.orgOptions(scopeOrgId));
        } catch (BizException e) {
            if (e.getCode() == 401 || e.getCode() == 403) { throw e; }
            return Result.fail(e.getCode(), e.getMessage());
        } catch (Exception e) {
            log.error("查询承担单位失败（系统）", e);
            return Result.fail(500, "查询失败：系统异常，请查看控制台日志");
        }
    }

    /** 负责人候选（按单位取在岗成员） */
    @RequestMapping(value = "/api/project/leaders", method = RequestMethod.GET)
    @ResponseBody
    public Result<java.util.List<Map<String, Object>>> leaders(
            @RequestParam(value = "orgId", required = false) Long orgId, HttpServletRequest request) {
        try {
            requireFunc(request, PERM_PROJECT);
            // 数据范围：非超管只能查本单位的成员候选
            dataScopeService.requireSameOrg(currentUserId(request), orgId);
            return Result.ok(projectService.leaderOptions(orgId));
        } catch (BizException e) {
            if (e.getCode() == 401 || e.getCode() == 403) { throw e; }
            return Result.fail(e.getCode(), e.getMessage());
        } catch (Exception e) {
            log.error("查询负责人候选失败（系统）", e);
            return Result.fail(500, "查询失败：系统异常，请查看控制台日志");
        }
    }

    /** 作业区候选（按单位过滤，只给 AREA） */
    @RequestMapping(value = "/api/project/areas", method = RequestMethod.GET)
    @ResponseBody
    public Result<java.util.List<Map<String, Object>>> areas(
            @RequestParam(value = "orgId", required = false) Long orgId, HttpServletRequest request) {
        try {
            requireFunc(request, PERM_PROJECT);
            dataScopeService.requireSameOrg(currentUserId(request), orgId);
            return Result.ok(projectService.areaOptions(orgId));
        } catch (BizException e) {
            if (e.getCode() == 401 || e.getCode() == 403) { throw e; }
            return Result.fail(e.getCode(), e.getMessage());
        } catch (Exception e) {
            log.error("查询作业区候选失败（系统）", e);
            return Result.fail(500, "查询失败：系统异常，请查看控制台日志");
        }
    }

    @RequestMapping(value = "/api/project/save", method = RequestMethod.POST)
    @ResponseBody
    public Result<SurveyProject> save(@RequestBody SurveyProject form, HttpServletRequest request) {
        try {
            requireFunc(request, PERM_PROJECT);
            if (form == null) {
                throw new BizException(422, "提交内容为空");
            }
            // 数据范围：单位管理者只能把项目挂到本单位下
            dataScopeService.requireSubmitOrg(currentUserId(request), form.getOrgId());
            return Result.ok(projectService.create(form, currentUserId(request)));
        } catch (BizException e) {
            // 401/403 交给 GlobalExceptionHandler：/api/ 返回真正的 403 JSON，页面返回错误页
            if (e.getCode() == 401 || e.getCode() == 403) { throw e; }
            log.info("新建项目失败（业务）：{}", e.getMessage());
            return Result.fail(e.getCode(), e.getMessage());
        } catch (Exception e) {
            log.error("新建项目失败（系统）", e);
            return Result.fail(500, "保存失败：系统异常，请查看控制台日志");
        }
    }

    @RequestMapping(value = "/api/project/update", method = RequestMethod.POST)
    @ResponseBody
    public Result<SurveyProject> update(@RequestBody SurveyProject form, HttpServletRequest request) {
        try {
            requireFunc(request, PERM_PROJECT);
            if (form == null || form.getId() == null) {
                throw new BizException(422, "缺少要编辑的项目 id");
            }
            Long userId = currentUserId(request);
            // 目标项目属于哪个单位要先查出来，不能信前端传的 orgId
            dataScopeService.requireSameOrg(userId, projectService.detail(form.getId()).getOrgId());
            dataScopeService.requireSubmitOrg(userId, form.getOrgId());
            return Result.ok(projectService.update(form, currentUserId(request)));
        } catch (BizException e) {
            // 401/403 交给 GlobalExceptionHandler：/api/ 返回真正的 403 JSON，页面返回错误页
            if (e.getCode() == 401 || e.getCode() == 403) { throw e; }
            log.info("编辑项目失败（业务）：{}", e.getMessage());
            return Result.fail(e.getCode(), e.getMessage());
        } catch (Exception e) {
            log.error("编辑项目失败（系统）", e);
            return Result.fail(500, "保存失败：系统异常，请查看控制台日志");
        }
    }

    @RequestMapping(value = "/api/project/status", method = RequestMethod.POST)
    @ResponseBody
    public Result<SurveyProject> changeStatus(@RequestParam(value = "id", required = false) Long id,
                                              @RequestParam(value = "status", required = false) String status,
                                              HttpServletRequest request) {
        try {
            requireFunc(request, PERM_PROJECT);
            if (id == null) {
                throw new BizException(422, "缺少项目 id");
            }
            dataScopeService.requireSameOrg(currentUserId(request), projectService.detail(id).getOrgId());
            return Result.ok(projectService.changeStatus(id, status, currentUserId(request)));
        } catch (BizException e) {
            // 401/403 交给 GlobalExceptionHandler：/api/ 返回真正的 403 JSON，页面返回错误页
            if (e.getCode() == 401 || e.getCode() == 403) { throw e; }
            log.info("项目状态变更失败（业务）：{}", e.getMessage());
            return Result.fail(e.getCode(), e.getMessage());
        } catch (Exception e) {
            log.error("项目状态变更失败（系统）", e);
            return Result.fail(500, "操作失败：系统异常，请查看控制台日志");
        }
    }

    @RequestMapping(value = "/api/project/delete", method = RequestMethod.POST)
    @ResponseBody
    public Result<String> delete(@RequestParam(value = "id", required = false) Long id,
                                 HttpServletRequest request) {
        try {
            requireFunc(request, PERM_PROJECT);
            if (id == null) {
                throw new BizException(422, "缺少项目 id");
            }
            dataScopeService.requireSameOrg(currentUserId(request), projectService.detail(id).getOrgId());
            projectService.remove(id, currentUserId(request));
            return Result.ok("已删除");
        } catch (BizException e) {
            // 401/403 交给 GlobalExceptionHandler：/api/ 返回真正的 403 JSON，页面返回错误页
            if (e.getCode() == 401 || e.getCode() == 403) { throw e; }
            log.info("删除项目失败（业务）：{}", e.getMessage());
            return Result.fail(e.getCode(), e.getMessage());
        } catch (Exception e) {
            log.error("删除项目失败（系统）", e);
            return Result.fail(500, "删除失败：系统异常，请查看控制台日志");
        }
    }

    /**
     * 批量删除项目：接口形状与 {@code /api/area/batchDelete} 一致，前端公共 ListUI 直接复用。
     * 逐条判数据范围与关联校验（有野外任务的项目会被拒绝，原因进 failList）。
     */
    @RequestMapping(value = "/api/project/batchDelete", method = RequestMethod.POST)
    @ResponseBody
    public Result<DeleteResult> batchDelete(@RequestParam(value = "ids[]", required = false) java.util.List<Long> ids,
                                            HttpServletRequest request) {
        if (!canManage(request)) {
            return Result.fail(403, "没有权限删除项目");
        }
        if (ids == null || ids.isEmpty()) {
            return Result.fail(422, "请先选择要删除的项目");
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
                    dataScopeService.requireSameOrg(operatorId, projectService.detail(id).getOrgId());
                    projectService.remove(id, operatorId);
                    return null;
                } catch (BizException e) {
                    return e.getMessage();
                } catch (Exception e) {
                    log.error("删除项目失败 id=" + id, e);
                    return "系统异常，请刷新后核实";
                }
            }
        });
        return Result.ok(result);
    }

    /* ==================== 登录用户 / 鉴权 ==================== */

    private boolean canManage(HttpServletRequest request) {
        Long userId = currentUserId(request);
        return userId != null && roleService.hasFunc(userId, PERM_PROJECT);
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
