package com.bjfu.senzhi.controller;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.dto.Result;
import com.bjfu.senzhi.entity.SurveyProject;
import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.service.RoleService;
import com.bjfu.senzhi.service.SurveyProjectService;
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

    /* ==================== 页面 ==================== */

    /** 项目列表页（支持按单位、状态、关键词过滤） */
    @RequestMapping(value = "/admin/project/list", method = RequestMethod.GET)
    public String list(@RequestParam(value = "pageNum", required = false, defaultValue = "1") int pageNum,
                       @RequestParam(value = "pageSize", required = false, defaultValue = "10") int pageSize,
                       @RequestParam(value = "orgId", required = false) Long orgId,
                       @RequestParam(value = "status", required = false) String status,
                       @RequestParam(value = "keyword", required = false) String keyword,
                       Model model, HttpServletRequest request) {
        PageQuery query = new PageQuery(pageNum, pageSize);
        model.addAttribute("page", projectService.page(query, orgId, status, keyword));
        model.addAttribute("pageSizes", Arrays.asList(10, 20, 50, 100));
        model.addAttribute("orgs", projectService.orgOptions());
        model.addAttribute("filterOrgId", orgId);
        model.addAttribute("filterStatus", status);
        model.addAttribute("filterKeyword", keyword);
        model.addAttribute("statusOptions", com.bjfu.senzhi.util.StatusDict.options(com.bjfu.senzhi.util.StatusDict.PROJECT));
        model.addAttribute("canManage", canManage(request));
        return "project/list";
    }

    /** 新建项目 */
    @RequestMapping(value = "/admin/project/new", method = RequestMethod.GET)
    public String create(@RequestParam(value = "orgId", required = false) Long orgId,
                         Model model, HttpServletRequest request) {
        requireFunc(request, PERM_PROJECT);
        model.addAttribute("mode", "new");
        model.addAttribute("project", new SurveyProject());
        model.addAttribute("presetOrgId", orgId);
        model.addAttribute("orgs", projectService.orgOptions());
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
        SurveyProject project;
        try {
            project = projectService.detail(id);
        } catch (BizException e) {
            return "redirect:/admin/project/list";
        }
        model.addAttribute("mode", "edit");
        model.addAttribute("project", project);
        model.addAttribute("orgs", projectService.orgOptions());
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
            return Result.ok(projectService.page(new PageQuery(pageNum, pageSize), orgId, status, keyword));
        } catch (BizException e) {
            return Result.fail(e.getCode(), e.getMessage());
        } catch (Exception e) {
            log.error("查询项目列表失败（系统）", e);
            return Result.fail(500, "查询失败：系统异常，请查看控制台日志");
        }
    }

    /** 承担单位下拉 */
    @RequestMapping(value = "/api/project/orgs", method = RequestMethod.GET)
    @ResponseBody
    public Result<java.util.List<Map<String, Object>>> orgs(HttpServletRequest request) {
        try {
            requireFunc(request, PERM_PROJECT);
            return Result.ok(projectService.orgOptions());
        } catch (BizException e) {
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
            return Result.ok(projectService.leaderOptions(orgId));
        } catch (BizException e) {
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
            return Result.ok(projectService.areaOptions(orgId));
        } catch (BizException e) {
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
            return Result.ok(projectService.create(form, currentUserId(request)));
        } catch (BizException e) {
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
            return Result.ok(projectService.update(form, currentUserId(request)));
        } catch (BizException e) {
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
            return Result.ok(projectService.changeStatus(id, status, currentUserId(request)));
        } catch (BizException e) {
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
            projectService.remove(id, currentUserId(request));
            return Result.ok("已删除");
        } catch (BizException e) {
            log.info("删除项目失败（业务）：{}", e.getMessage());
            return Result.fail(e.getCode(), e.getMessage());
        } catch (Exception e) {
            log.error("删除项目失败（系统）", e);
            return Result.fail(500, "删除失败：系统异常，请查看控制台日志");
        }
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
