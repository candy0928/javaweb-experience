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
 * <p>页面入口：</p>
 * <ol>
 *   <li>{@code GET /org/list}  单位列表（分页）</li>
 *   <li>{@code GET /org/new}   新建单位</li>
 *   <li>{@code GET /org/edit}  编辑单位资料</li>
 * </ol>
 *
 * <p>接口入口（统一返回 {@link Result}）：</p>
 * <ol>
 *   <li>{@code POST /org/api/save}   新建</li>
 *   <li>{@code POST /org/api/update} 修改资料（不改状态）</li>
 *   <li>{@code POST /org/api/status} 启用 / 停用</li>
 * </ol>
 *
 * <p>路径里带 {@code /api/} 是照作业区模块的约定：登录拦截器见到 {@code /api/}
 * 返回 401 JSON 而不是 302 跳登录页，ajax 才好处理。</p>
 *
 * <p><b>不提供删除</b>：单位下面挂着成员、项目、作业区，删了这些行的 org_id 就指空，
 * 按《批量删除规范》只能停用。</p>
 */
@Controller
@RequestMapping("/org")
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

    /** 单位列表页 */
    @RequestMapping(value = "/list", method = RequestMethod.GET)
    public String list(@RequestParam(value = "pageNum", required = false, defaultValue = "1") int pageNum,
                       @RequestParam(value = "pageSize", required = false, defaultValue = "10") int pageSize,
                       Model model, HttpServletRequest request) {
        PageQuery query = new PageQuery(pageNum, pageSize);
        PageResult<SysOrg> page = orgService.page(query);
        model.addAttribute("page", page);
        model.addAttribute("pageSizes", Arrays.asList(10, 20, 50, 100));
        // 按钮显隐：只影响显示，接口里还会再校验一次
        model.addAttribute("canManage", canManage(request));
        return "org/list";
    }

    /** 新建单位表单 */
    @RequestMapping(value = "/new", method = RequestMethod.GET)
    public String create(Model model, HttpServletRequest request) {
        requireFunc(request, PERM_ORG);
        model.addAttribute("mode", "new");
        model.addAttribute("org", new SysOrg());
        return "org/form";
    }

    /** 编辑单位表单 */
    @RequestMapping(value = "/edit", method = RequestMethod.GET)
    public String edit(@RequestParam(value = "id", required = false) Long id,
                       Model model, HttpServletRequest request) {
        requireFunc(request, PERM_ORG);
        if (id == null) {
            return "redirect:/org/list";
        }
        model.addAttribute("org", orgService.detail(id));
        model.addAttribute("mode", "edit");
        return "org/form";
    }

    /** 新建 */
    @RequestMapping(value = "/api/save", method = RequestMethod.POST)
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
    @RequestMapping(value = "/api/update", method = RequestMethod.POST)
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
    @RequestMapping(value = "/api/status", method = RequestMethod.POST)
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
