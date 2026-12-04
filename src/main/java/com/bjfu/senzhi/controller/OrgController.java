package com.bjfu.senzhi.controller;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.dto.Result;
import com.bjfu.senzhi.entity.SysOrg;
import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.service.OrgService;
import com.bjfu.senzhi.service.RoleService;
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

/**
 * 单位管理 Controller —— 成员7 · 任务包C 第一版。
 *
 * <p>前缀按 2026-12-04 全组统一规范（页面 / 接口分开）：</p>
 * <ol>
 *   <li>页面：{@code GET /admin/org/list}、{@code /admin/org/new}、{@code /admin/org/edit}
 *       ——管理端页面在 L2 工作台，统一挂 {@code /admin/}</li>
 *   <li>JSON：{@code GET /api/org/list}、{@code POST /api/org/save}、
 *       {@code POST /api/org/update}、{@code POST /api/org/status}</li>
 * </ol>
 *
 * <p>为什么接口必须带 {@code /api/}：登录拦截器和 {@code GlobalExceptionHandler}
 * 都按 uri 里有没有 {@code /api/} 来区分"返回 JSON 还是错误页"，
 * 统一前缀后不必给每个模块单独配规则。</p>
 *
 * <p><b>不提供删除</b>：单位下面挂着成员、项目、作业区，删了这些行的 org_id 就指空，
 * 按《批量删除规范》只能停用。</p>
 */
@Controller
public class OrgController {

    private static final Logger log = LoggerFactory.getLogger(OrgController.class);

    /**
     * 单位（含成员）管理的功能权限码。
     *
     * <p>取值来自初始化数据里 {@code ORG_MANAGER} 角色的授权列表
     * （{@code ORG_MEMBER,PROJECT,AREA,TASK_MANAGE,ACCEPT,EXPORT}）——
     * 和"作业区"用 {@code AREA} 是同一套口径，别再发明新权限码。</p>
     */
    private static final String PERM_ORG = "ORG_MEMBER";

    @Autowired
    private OrgService orgService;

    @Autowired
    private RoleService roleService;

    /* ==================== 页面 ==================== */

    /** 单位列表页 */
    @RequestMapping(value = "/admin/org/list", method = RequestMethod.GET)
    public String list(@RequestParam(value = "pageNum", required = false, defaultValue = "1") int pageNum,
                       @RequestParam(value = "pageSize", required = false, defaultValue = "10") int pageSize,
                       Model model, HttpServletRequest request) {
        PageQuery query = new PageQuery(pageNum, pageSize);
        model.addAttribute("page", orgService.page(query));
        model.addAttribute("pageSizes", Arrays.asList(10, 20, 50, 100));
        // 按钮显隐：只影响显示，接口里还会再校验一次
        model.addAttribute("canManage", canManage(request));
        return "org/list";
    }

    /** 新建单位表单 */
    @RequestMapping(value = "/admin/org/new", method = RequestMethod.GET)
    public String create(Model model, HttpServletRequest request) {
        requireFunc(request, PERM_ORG);
        model.addAttribute("mode", "new");
        model.addAttribute("org", new SysOrg());
        return "org/form";
    }

    /** 编辑单位表单 */
    @RequestMapping(value = "/admin/org/edit", method = RequestMethod.GET)
    public String edit(@RequestParam(value = "id", required = false) Long id,
                       Model model, HttpServletRequest request) {
        requireFunc(request, PERM_ORG);
        if (id == null) {
            return "redirect:/admin/org/list";
        }
        model.addAttribute("org", orgService.detail(id));
        model.addAttribute("mode", "edit");
        return "org/form";
    }

    /* ==================== JSON 接口 ==================== */

    /** 列表数据（分页）。页面用 JSP 直出，这个接口留给后续"单位下拉框 / 成员选择"复用 */
    @RequestMapping(value = "/api/org/list", method = RequestMethod.GET)
    @ResponseBody
    public Result<PageResult<SysOrg>> listData(
            @RequestParam(value = "pageNum", required = false, defaultValue = "1") int pageNum,
            @RequestParam(value = "pageSize", required = false, defaultValue = "10") int pageSize,
            HttpServletRequest request) {
        try {
            requireFunc(request, PERM_ORG);
            return Result.ok(orgService.page(new PageQuery(pageNum, pageSize)));
        } catch (BizException e) {
            return Result.fail(e.getCode(), e.getMessage());
        } catch (Exception e) {
            log.error("查询单位列表失败（系统）", e);
            return Result.fail(500, "查询失败：系统异常，请查看控制台日志");
        }
    }

    /** 新建 */
    @RequestMapping(value = "/api/org/save", method = RequestMethod.POST)
    @ResponseBody
    public Result<SysOrg> save(@RequestBody SysOrg form, HttpServletRequest request) {
        try {
            requireFunc(request, PERM_ORG);
            return Result.ok(orgService.create(form, currentUserId(request)));
        } catch (BizException e) {
            log.info("保存单位失败（业务）：{}", e.getMessage());
            return Result.fail(e.getCode(), e.getMessage());
        } catch (Exception e) {
            log.error("保存单位失败（系统）", e);
            return Result.fail(500, "保存失败：系统异常，请查看控制台日志");
        }
    }

    /** 修改资料 */
    @RequestMapping(value = "/api/org/update", method = RequestMethod.POST)
    @ResponseBody
    public Result<SysOrg> update(@RequestBody SysOrg form, HttpServletRequest request) {
        try {
            requireFunc(request, PERM_ORG);
            return Result.ok(orgService.update(form, currentUserId(request)));
        } catch (BizException e) {
            log.info("修改单位失败（业务）：{}", e.getMessage());
            return Result.fail(e.getCode(), e.getMessage());
        } catch (Exception e) {
            log.error("修改单位失败（系统）", e);
            return Result.fail(500, "保存失败：系统异常，请查看控制台日志");
        }
    }

    /** 启用 / 停用 */
    @RequestMapping(value = "/api/org/status", method = RequestMethod.POST)
    @ResponseBody
    public Result<SysOrg> changeStatus(@RequestParam(value = "id", required = false) Long id,
                                       @RequestParam(value = "status", required = false) String status,
                                       HttpServletRequest request) {
        try {
            requireFunc(request, PERM_ORG);
            return Result.ok(orgService.changeStatus(id, status, currentUserId(request)));
        } catch (BizException e) {
            log.info("单位状态变更失败（业务）：{}", e.getMessage());
            return Result.fail(e.getCode(), e.getMessage());
        } catch (Exception e) {
            log.error("单位状态变更失败（系统）", e);
            return Result.fail(500, "操作失败：系统异常，请查看控制台日志");
        }
    }

    /* ==================== 登录用户 / 鉴权 ==================== */

    /** 是否有单位管理权限（超级管理员的 * 也算） */
    private boolean canManage(HttpServletRequest request) {
        Long userId = currentUserId(request);
        return userId != null && roleService.hasFunc(userId, PERM_ORG);
    }

    /** 服务端鉴权：菜单只影响显示，接口必须自己拦 */
    private void requireFunc(HttpServletRequest request, String permCode) {
        Long userId = currentUserId(request);
        if (userId == null) {
            throw new BizException(401, "登录已失效，请重新登录");
        }
        if (!roleService.hasFunc(userId, permCode)) {
            throw new BizException(403, "没有权限执行该操作（缺少 " + permCode + "）");
        }
    }

    /** 从拦截器塞进 request 的登录用户里取 id */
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
