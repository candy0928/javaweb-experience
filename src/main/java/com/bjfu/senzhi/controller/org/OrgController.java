package com.bjfu.senzhi.controller.org;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.dto.Result;
import com.bjfu.senzhi.entity.SysOrg;
import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.service.DataScopeService;
import com.bjfu.senzhi.service.org.OrgService;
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
 * 单位管理 Controller —— 成员7 · 任务包C。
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
 *
 * <h3>数据范围（2026-12-04 组长裁定）</h3>
 * <ol>
 *   <li>没有 {@code ORG_MEMBER} 权限 → 页面 403 错误页、接口 403 JSON，<b>不再给只读视图</b>。
 *       约定是"菜单隐藏 ≠ 授权"，给没权限的人一个只读页等于把授权判断放到前端。</li>
 *   <li>单位管理者只看本单位：列表按 {@code sys_org_member} 里自己在岗的单位过滤；
 *       编辑 / 启停先校验"目标单位 = 本单位"，不等 → 403。超管看全部。</li>
 *   <li>新建单位只有超级管理员能做。</li>
 * </ol>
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

    @Autowired
    private DataScopeService dataScopeService;

    /* ==================== 页面 ==================== */

    /** 单位列表页 */
    @RequestMapping(value = "/admin/org/list", method = RequestMethod.GET)
    public String list(@RequestParam(value = "pageNum", required = false, defaultValue = "1") int pageNum,
                       @RequestParam(value = "pageSize", required = false, defaultValue = "10") int pageSize,
                       @RequestParam(value = "keyword", required = false) String keyword,
                       @RequestParam(value = "status", required = false) String status,
                       Model model, HttpServletRequest request) {
        Long userId = currentUserId(request);
        // 第一道：没有 ORG_MEMBER 直接 403（页面走 error.jsp，接口走 JSON）
        requireFunc(request, PERM_ORG);
        Long scopeOrgId = dataScopeService.readScope(userId, PERM_ORG);

        PageQuery query = new PageQuery(pageNum, pageSize);
        model.addAttribute("page", orgService.page(query, scopeOrgId, keyword, status));
        model.addAttribute("pageSizes", Arrays.asList(10, 20, 50, 100));
        // 列表筛选：关键词（名称/编号）+ 状态，拼回查询串由 list-toolbar.jsp 负责
        model.addAttribute("filterKeyword", keyword);
        model.addAttribute("filterStatus", status);
        model.addAttribute("statusOptions", com.bjfu.senzhi.util.StatusDict.options(com.bjfu.senzhi.util.StatusDict.ORG));
        model.addAttribute("canManage", true);
        // 新建按钮只给超管与系统管理员（任务书 8(1)「维护单位」含新建）；
        // 判据统一走 DataScopeService，别在这里再写一遍 hasRole("ADMIN")
        model.addAttribute("canCreate", dataScopeService.isAdminOrSuper(userId));
        model.addAttribute("scopeOrgId", scopeOrgId);
        return "org/list";
    }

    /** 新建单位表单：超级管理员与系统管理员（单位管理者只维护本单位，不能新建） */
    @RequestMapping(value = "/admin/org/new", method = RequestMethod.GET)
    public String create(Model model, HttpServletRequest request) {
        requireFunc(request, PERM_ORG);
        requireAdminOrSuper(request);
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
        // 数据范围：编辑别人单位的 id 直接 403，不能靠列表里不显示按钮
        dataScopeService.requireSameOrg(currentUserId(request), id);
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
            Long scopeOrgId = dataScopeService.readScope(currentUserId(request), PERM_ORG);
            return Result.ok(orgService.page(new PageQuery(pageNum, pageSize), scopeOrgId, null, null));
        } catch (BizException e) {
            if (e.getCode() == 401 || e.getCode() == 403) { throw e; }
            return Result.fail(e.getCode(), e.getMessage());
        } catch (Exception e) {
            log.error("查询单位列表失败（系统）", e);
            return Result.fail(500, "查询失败：系统异常，请查看控制台日志");
        }
    }

    /** 新建：超级管理员与系统管理员（任务书 8(1)「维护单位」含新建） */
    @RequestMapping(value = "/api/org/save", method = RequestMethod.POST)
    @ResponseBody
    public Result<SysOrg> save(@RequestBody SysOrg form, HttpServletRequest request) {
        try {
            requireFunc(request, PERM_ORG);
            requireAdminOrSuper(request);
            return Result.ok(orgService.create(form, currentUserId(request)));
        } catch (BizException e) {
            // 401/403 交给 GlobalExceptionHandler：/api/ 返回真正的 403 JSON，页面返回错误页
            if (e.getCode() == 401 || e.getCode() == 403) { throw e; }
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
            if (form == null || form.getId() == null) {
                throw new BizException(422, "缺少要编辑的单位 id");
            }
            dataScopeService.requireSameOrg(currentUserId(request), form.getId());
            return Result.ok(orgService.update(form, currentUserId(request)));
        } catch (BizException e) {
            // 401/403 交给 GlobalExceptionHandler：/api/ 返回真正的 403 JSON，页面返回错误页
            if (e.getCode() == 401 || e.getCode() == 403) { throw e; }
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
            if (id == null) {
                throw new BizException(422, "缺少单位 id");
            }
            dataScopeService.requireSameOrg(currentUserId(request), id);
            return Result.ok(orgService.changeStatus(id, status, currentUserId(request)));
        } catch (BizException e) {
            // 401/403 交给 GlobalExceptionHandler：/api/ 返回真正的 403 JSON，页面返回错误页
            if (e.getCode() == 401 || e.getCode() == 403) { throw e; }
            log.info("单位状态变更失败（业务）：{}", e.getMessage());
            return Result.fail(e.getCode(), e.getMessage());
        } catch (Exception e) {
            log.error("单位状态变更失败（系统）", e);
            return Result.fail(500, "操作失败：系统异常，请查看控制台日志");
        }
    }

    /* ==================== 登录用户 / 鉴权 ==================== */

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

    /**
     * 超级管理员或系统管理员（判据统一在 {@link com.bjfu.senzhi.service.DataScopeService#isAdminOrSuper}）。
     *
     * <p>只回答"能不能新建单位"，不代表这几个账号就一定看得见单位菜单——
     * 入口的 {@code requireFunc(ORG_MEMBER)} 仍然是唯一的功能开关。</p>
     */
    private void requireAdminOrSuper(HttpServletRequest request) {
        Long userId = currentUserId(request);
        if (userId == null) {
            throw new BizException(401, "登录已失效，请重新登录");
        }
        if (!dataScopeService.isAdminOrSuper(userId)) {
            throw new BizException(403, "只有超级管理员或系统管理员可以新建单位");
        }
    }

    /**
     * 仅超级管理员。
     *
     * <p><b>已停用</b>：新建单位的权限按任务书 8(1)「维护单位」放开到系统管理员，
     * {@code /admin/org/new} 与 {@code /api/org/save} 已改用 {@link #requireAdminOrSuper}。
     * 本方法全仓已无调用点，保留仅为对照历史，<b>禁止再被调用</b>——
     * 否则会出现"列表里能点新建、按钮却 403"的第三种口径。</p>
     */
    private void requireSuperAdmin(HttpServletRequest request) {
        Long userId = currentUserId(request);
        if (userId == null) {
            throw new BizException(401, "登录已失效，请重新登录");
        }
        if (!dataScopeService.isSuperAdmin(userId)) {
            throw new BizException(403, "只有超级管理员可以新建单位");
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
