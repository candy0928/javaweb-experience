package com.bjfu.senzhi.controller.area;

import com.bjfu.senzhi.dto.DeleteResult;
import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.dto.Result;
import com.bjfu.senzhi.entity.SysOrg;
import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.entity.WorkArea;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.service.area.AreaService;
import com.bjfu.senzhi.service.DataScopeService;
import com.bjfu.senzhi.service.org.OrgService;
import com.bjfu.senzhi.service.RoleService;
import com.bjfu.senzhi.util.BatchDeleteRunner;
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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 作业区（区域 / 分区）Controller —— 成员7。
 *
 * <p>页面入口（页面路由不带 /api/）：</p>
 * <ol>
 *   <li>{@code GET /area/list}  区域列表（分页）</li>
 *   <li>{@code GET /area/map}   新建区域：地图绘制</li>
 *   <li>{@code GET /area/edit}  编辑区域：同一个地图页，回填已有边界</li>
 *   <li>{@code GET /area/zone/new} 新建分区：父区边界 + 分区绘制</li>
 * </ol>
 *
 * <p>接口入口（全部返回统一 {@link Result}）：</p>
 * <ol>
 *   <li>{@code POST /api/area/save}        新建</li>
 *   <li>{@code POST /api/area/update}      编辑（版本号 +1）</li>
 *   <li>{@code POST /api/area/batchDelete} 批量删除（逻辑删，逐条校验）</li>
 *   <li>{@code POST /api/area/status}      启用 / 停用</li>
 *   <li>{@code POST /api/area/zone/save}   新建 / 编辑分区</li>
 *   <li>{@code GET  /api/area/zones}       某父区下的分区列表</li>
 * </ol>
 *
 * <p><b>前缀统一（2026-12-04 组长裁定）</b>：全组 JSON 接口统一为 {@code /api/{模块}/**}，
 * 页面为 {@code /{模块}/**}，管理端页面为 {@code /admin/{模块}/**}。
 * 本类此前用的是 {@code /area/api/**}，为不打断已测通的前端（{@code area-map.js} / {@code area-list.js}），
 * 每个 JSON 接口同时挂新旧两个路径（{@code @RequestMapping} 的 value 数组），
 * <b>旧路径保留到验收后再删</b>。新写的模块（单位 / 项目）只写 {@code /api/**}，不再挂旧路径。</p>
 *
 * <p>路径里带 {@code /api/} 是故意的：登录拦截器见到 {@code /api/} 会返回 401 JSON
 * 而不是 302 跳登录页，否则 ajax 拿到一段 HTML 会解析失败。</p>
 *
 * <p><b>接口里的 try/catch 保留</b>：main 上的 {@code GlobalExceptionHandler.handleBiz}
 * 已经改成对 /api/ 返回 JSON，但本模块的失败是"逐条"语义——单条失败要继续处理下一条，
 * 所以异常在本地消化成 failList，不交给全局处理器。</p>
 */
@Controller
public class AreaController {

    private static final Logger log = LoggerFactory.getLogger(AreaController.class);

    /** 作业区模块的功能权限码，与 MenuRegistry 里 area 菜单登记的一致 */
    private static final String PERM_AREA = "AREA";

    /** 单次批量删除上限（《批量删除规范》§3.1：一次最多 100 条） */
    private static final int MAX_BATCH = 100;

    @Autowired
    private AreaService areaService;

    @Autowired
    private RoleService roleService;

    /** 数据范围：单位管理者只能看/改本单位（任务书 91 行） */
    @Autowired
    private DataScopeService dataScopeService;

    /** 表单里的单位下拉：只用来给超管列出全部单位，成员1 的单位模块 */
    @Autowired
    private OrgService orgService;

    /** 区域列表页 */
    @RequestMapping(value = "/area/list", method = RequestMethod.GET)
    public String list(@RequestParam(value = "pageNum", required = false, defaultValue = "1") int pageNum,
                       @RequestParam(value = "pageSize", required = false, defaultValue = "10") int pageSize,
                       @RequestParam(value = "keyword", required = false) String keyword,
                       @RequestParam(value = "status", required = false) String status,
                       Model model, HttpServletRequest request) {
        // 第一道：没有 AREA 功能位直接 403（页面走 error.jsp）。漏了这一道的话，
        // 普通用户手输 URL 就能看到全部作业区，菜单隐藏挡不住。
        requireFunc(request, PERM_AREA);
        // 第二道：范围。null=全量（超管），非空=本单位
        Long scopeOrgId = dataScopeService.readScope(currentUserId(request), PERM_AREA);
        PageQuery query = new PageQuery(pageNum, pageSize);
        PageResult<WorkArea> page = areaService.page(query, scopeOrgId, keyword, status);
        model.addAttribute("page", page);
        model.addAttribute("pageSizes", Arrays.asList(10, 20, 50, 100));
        // 按钮显隐：只影响显示，接口里还会再校验一次
        model.addAttribute("canManage", canManage(request));
        model.addAttribute("scopeOrgId", scopeOrgId);
        model.addAttribute("filterKeyword", keyword);
        model.addAttribute("filterStatus", status);
        return "area/list";
    }

    /** 区域地图：只读总览，把本数据范围内所有作业区/分区的边界画在同一张图上 */
    @RequestMapping(value = "/area/overview", method = RequestMethod.GET)
    public String overview(Model model, HttpServletRequest request) {
        requireFunc(request, PERM_AREA);
        // 超管看全量、单位管理者只看本单位，和列表页同一套范围口径
        Long scopeOrgId = dataScopeService.readScope(currentUserId(request), PERM_AREA);
        // 课设数据量在几百条以内，一次取全量画图；超过 300 条时按 id 顺序截断，页面会提示
        PageResult<WorkArea> page = areaService.page(new PageQuery(1, 300), scopeOrgId);
        model.addAttribute("areas", page.getList());
        model.addAttribute("areaTotal", page.getTotal());
        model.addAttribute("scopeOrgId", scopeOrgId);
        return "area/overview";
    }

    /** 新建区域：地图绘制页 */
    @RequestMapping(value = "/area/map", method = RequestMethod.GET)
    public String map(Model model, HttpServletRequest request) {
        requireFunc(request, PERM_AREA);
        Long scopeOrgId = dataScopeService.readScope(currentUserId(request), PERM_AREA);
        model.addAttribute("projects", areaService.projectOptions(scopeOrgId));
        model.addAttribute("orgOptions", orgOptions(scopeOrgId));
        model.addAttribute("scopeOrgId", scopeOrgId);
        model.addAttribute("mode", "new");
        return "area/map";
    }

    /** 编辑区域：同一个地图页，回填已有边界 */
    @RequestMapping(value = "/area/edit", method = RequestMethod.GET)
    public String edit(@RequestParam(value = "id", required = false) Long id,
                       Model model, HttpServletRequest request) {
        requireFunc(request, PERM_AREA);
        if (id == null) {
            return "redirect:/area/list";
        }
        Long scopeOrgId = dataScopeService.readScope(currentUserId(request), PERM_AREA);
        WorkArea area = areaService.detail(id);
        // 目标校验：拿他单位的 id 直接改 URL 也进不来
        dataScopeService.requireSameOrg(currentUserId(request), area.getOrgId());
        model.addAttribute("area", area);
        model.addAttribute("projects", areaService.projectOptions(scopeOrgId));
        model.addAttribute("orgOptions", orgOptions(scopeOrgId));
        model.addAttribute("scopeOrgId", scopeOrgId);
        model.addAttribute("mode", "edit");
        return "area/map";
    }

    /** 新建 */
    @RequestMapping(value = {"/api/area/save", "/area/api/save"}, method = RequestMethod.POST)
    @ResponseBody
    public Result<WorkArea> save(@RequestBody WorkArea form, HttpServletRequest request) {
        try {
            requireFunc(request, PERM_AREA);
            // 归属校验：只能建到本单位（超管/系统管理员不限）。前端下拉可被改，必须服务端判
            dataScopeService.requireSubmitOrg(currentUserId(request), form == null ? null : form.getOrgId());
            WorkArea saved = areaService.create(form, currentUserId(request));
            return Result.ok(saved);
        } catch (BizException e) {
            log.info("保存作业区失败（业务）：{}", e.getMessage());
            return Result.fail(e.getCode(), e.getMessage());
        } catch (Exception e) {
            log.error("保存作业区失败（系统）", e);
            return Result.fail(500, "保存失败：系统异常，请查看控制台日志");
        }
    }

    /** 编辑：版本号 +1，并写一条新的边界版本 */
    @RequestMapping(value = {"/api/area/update", "/area/api/update"}, method = RequestMethod.POST)
    @ResponseBody
    public Result<WorkArea> update(@RequestBody WorkArea form, HttpServletRequest request) {
        try {
            requireFunc(request, PERM_AREA);
            Long userId = currentUserId(request);
            // 目标校验按"库里的真实归属"判，不信请求里的 orgId；顺便禁止借编辑把作业区挪到别的单位
            WorkArea origin = areaService.detail(form == null ? null : form.getId());
            dataScopeService.requireSameOrg(userId, origin.getOrgId());
            if (form.getOrgId() != null && !form.getOrgId().equals(origin.getOrgId())) {
                throw new BizException(422, "不能修改作业区所属单位，如需调整请新建后停用原作业区");
            }
            form.setOrgId(origin.getOrgId());
            WorkArea saved = areaService.update(form, userId);
            return Result.ok(saved);
        } catch (BizException e) {
            log.info("编辑作业区失败（业务）：{}", e.getMessage());
            return Result.fail(e.getCode(), e.getMessage());
        } catch (Exception e) {
            log.error("编辑作业区失败（系统）", e);
            return Result.fail(500, "保存失败：系统异常，请查看控制台日志");
        }
    }

    /**
     * 批量删除（逻辑删），契约照《批量删除规范》§3：
     * <pre>
     *   POST ids[]
     *   { code:0, data:{ successCount:3, failList:[{id:12, reason:"..."}] } }
     * </pre>
     *
     * <p>逐条处理、单条事务：某一条失败不影响其他条，失败原因汇总进 failList。
     * 参数与权限问题直接返回 fail，不抛异常——抛了会变成 HTML 错误页，前端解析不了。</p>
     */
    @RequestMapping(value = {"/api/area/batchDelete", "/area/api/batchDelete"}, method = RequestMethod.POST)
    @ResponseBody
    public Result<DeleteResult> batchDelete(@RequestParam(value = "ids[]", required = false) List<Long> ids,
                                            HttpServletRequest request) {
        if (!canManage(request)) {
            return Result.fail(403, "没有权限删除作业区（缺少 " + PERM_AREA + "）");
        }
        if (ids == null || ids.isEmpty()) {
            return Result.fail(422, "请先选择要删除的作业区");
        }
        if (ids.size() > MAX_BATCH) {
            return Result.fail(422, "一次最多删除 " + MAX_BATCH + " 条，请分批操作");
        }
        if (ids.contains(null)) {
            return Result.fail(422, "参数不合法：存在空 id");
        }

        final Long operatorId = currentUserId(request);
        // 复用全组公共批删执行器：提交几条就一定有 成功数+失败数 == 条数，
        // 前端 ListUI 会校验这个等式，自己写循环很容易在去重时把它破坏。
        DeleteResult result = BatchDeleteRunner.run(ids, new BatchDeleteRunner.Deleter() {
            @Override
            public String deleteOne(Long id) {
                try {
                    // 逐条判范围：一条越权不影响其他条，原因进 failList
                    dataScopeService.requireSameOrg(operatorId, areaService.detail(id).getOrgId());
                    areaService.remove(id, operatorId);
                    return null;
                } catch (BizException e) {
                    return e.getMessage();
                } catch (Exception e) {
                    log.error("删除作业区失败 id=" + id, e);
                    return "系统异常，请刷新后核实";
                }
            }
        });
        return Result.ok(result);
    }

    /** 启用 / 停用：删除被拒时的替代动作 */
    @RequestMapping(value = {"/api/area/status", "/area/api/status"}, method = RequestMethod.POST)
    @ResponseBody
    public Result<WorkArea> changeStatus(@RequestParam(value = "id", required = false) Long id,
                                         @RequestParam(value = "status", required = false) String status,
                                         HttpServletRequest request) {
        try {
            requireFunc(request, PERM_AREA);
            Long userId = currentUserId(request);
            dataScopeService.requireSameOrg(userId, areaService.detail(id).getOrgId());
            return Result.ok(areaService.changeStatus(id, status, userId));
        } catch (BizException e) {
            log.info("作业区启停失败（业务）：{}", e.getMessage());
            return Result.fail(e.getCode(), e.getMessage());
        } catch (Exception e) {
            log.error("作业区启停失败（系统）", e);
            return Result.fail(500, "操作失败：系统异常，请查看控制台日志");
        }
    }

    /**
     * 新建分区：地图页（{@code GET /area/zone/new?parentId=1}）。
     *
     * <p>复用 {@code area/map.jsp}，靠 {@code mode=zone} 切换文案、隐藏"所属单位/项目"
     * 两个下拉（分区只能继承父区归属，不给改），并通过 {@code parent} 把父区轮廓传到前端。</p>
     */
    @RequestMapping(value = "/area/zone/new", method = RequestMethod.GET)
    public String newZone(@RequestParam(value = "parentId", required = false) Long parentId,
                          Model model, HttpServletRequest request) {
        requireFunc(request, PERM_AREA);
        if (parentId == null) {
            return "redirect:/area/list";
        }
        WorkArea parent = areaService.detail(parentId);
        // 目标校验：只能在自家区域下建分区
        dataScopeService.requireSameOrg(currentUserId(request), parent.getOrgId());
        if (!"AREA".equals(parent.getNodeType())) {
            // 分区下面不能再建分区，直接回列表
            return "redirect:/area/list";
        }
        if (!"ACTIVE".equals(parent.getStatus())) {
            // 停用的区域不给建分区（新建分区接口里也会再拦一次）
            return "redirect:/area/list";
        }
        model.addAttribute("parent", parent);
        model.addAttribute("mode", "zone");
        // 分区继承父区归属，projects 按父区所属单位过滤
        model.addAttribute("projects", areaService.projectOptions(parent.getOrgId()));
        return "area/map";
    }

    /* ==================== 分区（任务包 B） ==================== */

    /**
     * 新建分区：{@code POST /area/api/zone/save}，JSON 体同新建区域，但必须带 {@code parentId}。
     *
     * <p>和 {@code /api/save} 分开而不是加个 nodeType 参数：分区多了一道"必须落在父区内"
     * 的空间校验，混在同一个方法里，判断分支会越加越乱。</p>
     */
    @RequestMapping(value = {"/api/area/zone/save", "/area/api/zone/save"}, method = RequestMethod.POST)
    @ResponseBody
    public Result<WorkArea> saveZone(@RequestBody WorkArea form, HttpServletRequest request) {
        try {
            requireFunc(request, PERM_AREA);
            if (form == null || form.getParentId() == null) {
                throw new BizException(422, "请先选择上级区域");
            }
            // 分区归属必须等于父区归属：先按父区真实 orgId 判范围，再强制继承，避免挂到别单位
            WorkArea parent = areaService.detail(form.getParentId());
            dataScopeService.requireSameOrg(currentUserId(request), parent.getOrgId());
            form.setOrgId(parent.getOrgId());
            return Result.ok(areaService.createZone(form, currentUserId(request)));
        } catch (BizException e) {
            log.info("新建分区失败（业务）：{}", e.getMessage());
            return Result.fail(e.getCode(), e.getMessage());
        } catch (Exception e) {
            log.error("新建分区失败（系统）", e);
            return Result.fail(500, "保存失败：系统异常，请查看控制台日志");
        }
    }

    /**
     * 某区域下的分区列表：{@code GET /area/api/zones?parentId=1}
     *
     * <p>成员8 建野外任务时挑分区用。parentId 为空返回空数组，不报错。</p>
     */
    @RequestMapping(value = {"/api/area/zones", "/area/api/zones"}, method = RequestMethod.GET)
    @ResponseBody
    public Result<List<WorkArea>> zones(@RequestParam(value = "parentId", required = false) Long parentId,
                                        HttpServletRequest request) {
        try {
            requireFunc(request, PERM_AREA);
            if (parentId == null) {
                return Result.ok(new ArrayList<WorkArea>());
            }
            // 父区不在本单位范围 → 直接 403，避免"换 parentId 拉别单位分区"
            dataScopeService.requireSameOrg(currentUserId(request), areaService.detail(parentId).getOrgId());
            return Result.ok(areaService.listZones(parentId));
        } catch (BizException e) {
            return Result.fail(e.getCode(), e.getMessage());
        } catch (Exception e) {
            log.error("查询分区列表失败", e);
            return Result.fail(500, "查询失败：系统异常");
        }
    }

    /* ==================== 内部工具 ==================== */

    /**
     * 表单里的单位下拉：单位管理者只给本单位一条，超管/系统管理员给全部启用单位。
     *
     * <p>页面据此把下拉渲染成"单条只读"，避免出现"能选、选了又被服务端拒"的错觉。</p>
     */
    private List<SysOrg> orgOptions(Long scopeOrgId) {
        return orgService.page(new PageQuery(1, 100), scopeOrgId, null, "ACTIVE").getList();
    }

    /** 是否有作业区管理权限（超级管理员的 * 也算） */
    private boolean canManage(HttpServletRequest request) {
        Long userId = currentUserId(request);
        return userId != null && roleService.hasFunc(userId, PERM_AREA);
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
