package com.bjfu.senzhi.controller;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.dto.Result;
import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.entity.WorkArea;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.service.AreaService;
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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * 作业区（区域 / 分区）Controller —— 成员7。
 *
 * <p>页面入口：</p>
 * <ol>
 *   <li>{@code GET /area/list}  区域列表（分页）</li>
 *   <li>{@code GET /area/map}   新建区域：地图绘制</li>
 *   <li>{@code GET /area/edit}  编辑区域：同一个地图页，回填已有边界</li>
 * </ol>
 *
 * <p>接口入口（全部返回统一 {@link Result}）：</p>
 * <ol>
 *   <li>{@code POST /area/api/save}        新建</li>
 *   <li>{@code POST /area/api/update}      编辑（版本号 +1）</li>
 *   <li>{@code POST /area/api/batchDelete} 批量删除（逻辑删，逐条校验）</li>
 *   <li>{@code POST /area/api/status}      启用 / 停用</li>
 * </ol>
 *
 * <p>路径里带 {@code /api/} 是故意的：登录拦截器见到 {@code /api/} 会返回 401 JSON
 * 而不是 302 跳登录页，否则 ajax 拿到一段 HTML 会解析失败。</p>
 *
 * <p><b>这些接口自己 try/catch 而不把异常抛给 GlobalExceptionHandler</b>：
 * 那个 handler 对 /api/ 只处理 MaxUploadSize / 参数类型错误 / 兜底 Exception，
 * BizException 仍然返回 ModelAndView（HTML 错误页），ajax 解析会失败。</p>
 */
@Controller
@RequestMapping("/area")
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

    /** 区域列表页 */
    @RequestMapping(value = "/list", method = RequestMethod.GET)
    public String list(@RequestParam(value = "pageNum", required = false, defaultValue = "1") int pageNum,
                       @RequestParam(value = "pageSize", required = false, defaultValue = "10") int pageSize,
                       Model model, HttpServletRequest request) {
        PageQuery query = new PageQuery(pageNum, pageSize);
        PageResult<WorkArea> page = areaService.page(query);
        model.addAttribute("page", page);
        model.addAttribute("pageSizes", Arrays.asList(10, 20, 50, 100));
        // 按钮显隐：只影响显示，接口里还会再校验一次
        model.addAttribute("canManage", canManage(request));
        return "area/list";
    }

    /** 新建区域：地图绘制页 */
    @RequestMapping(value = "/map", method = RequestMethod.GET)
    public String map(Model model, HttpServletRequest request) {
        requireFunc(request, PERM_AREA);
        model.addAttribute("projects", areaService.projectOptions());
        model.addAttribute("mode", "new");
        return "area/map";
    }

    /** 编辑区域：同一个地图页，回填已有边界 */
    @RequestMapping(value = "/edit", method = RequestMethod.GET)
    public String edit(@RequestParam(value = "id", required = false) Long id,
                       Model model, HttpServletRequest request) {
        requireFunc(request, PERM_AREA);
        if (id == null) {
            return "redirect:/area/list";
        }
        WorkArea area = areaService.detail(id);
        model.addAttribute("area", area);
        model.addAttribute("projects", areaService.projectOptions());
        model.addAttribute("mode", "edit");
        return "area/map";
    }

    /** 新建 */
    @RequestMapping(value = "/api/save", method = RequestMethod.POST)
    @ResponseBody
    public Result<WorkArea> save(@RequestBody WorkArea form, HttpServletRequest request) {
        try {
            requireFunc(request, PERM_AREA);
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
    @RequestMapping(value = "/api/update", method = RequestMethod.POST)
    @ResponseBody
    public Result<WorkArea> update(@RequestBody WorkArea form, HttpServletRequest request) {
        try {
            requireFunc(request, PERM_AREA);
            WorkArea saved = areaService.update(form, currentUserId(request));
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
    @RequestMapping(value = "/api/batchDelete", method = RequestMethod.POST)
    @ResponseBody
    public Result<Map<String, Object>> batchDelete(@RequestParam(value = "ids[]", required = false) List<Long> ids,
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

        Long operatorId = currentUserId(request);
        int success = 0;
        List<Map<String, Object>> failList = new ArrayList<Map<String, Object>>();
        // LinkedHashSet：重复 id 只处理一次，顺序稳定便于复现
        for (Long id : new LinkedHashSet<Long>(ids)) {
            try {
                areaService.remove(id, operatorId);
                success++;
            } catch (BizException e) {
                Map<String, Object> fail = new LinkedHashMap<String, Object>();
                fail.put("id", id);
                fail.put("reason", e.getMessage());
                failList.add(fail);
            } catch (Exception e) {
                log.error("删除作业区失败 id=" + id, e);
                Map<String, Object> fail = new LinkedHashMap<String, Object>();
                fail.put("id", id);
                fail.put("reason", "系统异常，请刷新后核实");
                failList.add(fail);
            }
        }

        Map<String, Object> data = new LinkedHashMap<String, Object>();
        data.put("successCount", success);
        data.put("failList", failList);
        return new Result<Map<String, Object>>(0, failList.isEmpty() ? "删除完成" : "部分成功", data);
    }

    /** 启用 / 停用：删除被拒时的替代动作 */
    @RequestMapping(value = "/api/status", method = RequestMethod.POST)
    @ResponseBody
    public Result<WorkArea> changeStatus(@RequestParam(value = "id", required = false) Long id,
                                         @RequestParam(value = "status", required = false) String status,
                                         HttpServletRequest request) {
        try {
            requireFunc(request, PERM_AREA);
            return Result.ok(areaService.changeStatus(id, status, currentUserId(request)));
        } catch (BizException e) {
            log.info("作业区启停失败（业务）：{}", e.getMessage());
            return Result.fail(e.getCode(), e.getMessage());
        } catch (Exception e) {
            log.error("作业区启停失败（系统）", e);
            return Result.fail(500, "操作失败：系统异常，请查看控制台日志");
        }
    }

    /* ==================== 内部工具 ==================== */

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
