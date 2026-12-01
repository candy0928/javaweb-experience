package com.bjfu.senzhi.controller;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.dto.Result;
import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.entity.WorkArea;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.service.AreaService;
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
 * 作业区（区域 / 分区）Controller —— 成员7 第一轮竖切。
 *
 * <p>三个入口：</p>
 * <ol>
 *   <li>{@code GET /area/list}  区域列表（分页，照抄 AdminUserController 的写法）</li>
 *   <li>{@code GET /area/map}   地图绘页面</li>
 *   <li>{@code POST /area/api/save} 保存区域，返回统一 {@link Result}</li>
 * </ol>
 *
 * <p>路径里带 {@code /api/} 是故意的：登录拦截器见到 {@code /api/} 会返回 401 JSON
 * 而不是 302 跳登录页，否则 ajax 拿到一段 HTML 会解析失败。</p>
 */
@Controller
@RequestMapping("/area")
public class AreaController {

    private static final Logger log = LoggerFactory.getLogger(AreaController.class);

    @Autowired
    private AreaService areaService;

    /** 区域列表页 */
    @RequestMapping(value = "/list", method = RequestMethod.GET)
    public String list(@RequestParam(value = "pageNum", required = false, defaultValue = "1") int pageNum,
                       @RequestParam(value = "pageSize", required = false, defaultValue = "10") int pageSize,
                       Model model) {
        PageQuery query = new PageQuery(pageNum, pageSize);
        PageResult<WorkArea> page = areaService.page(query);
        model.addAttribute("page", page);
        model.addAttribute("pageSizes", Arrays.asList(10, 20, 50, 100));
        return "area/list";
    }

    /** 地图绘页面：把项目下拉框的数据带过去 */
    @RequestMapping(value = "/map", method = RequestMethod.GET)
    public String map(Model model) {
        model.addAttribute("projects", areaService.projectOptions());
        return "area/map";
    }

    /**
     * 保存区域（竖切的核心：页面点一下 → 数据进库）。
     *
     * <p>这里自己 try/catch 而不交给 GlobalExceptionHandler：那边返回的是
     * ModelAndView（错误页），对 @ResponseBody 接口不适用。</p>
     */
    @RequestMapping(value = "/api/save", method = RequestMethod.POST)
    @ResponseBody
    public Result<WorkArea> save(@RequestBody WorkArea form, HttpServletRequest request) {
        try {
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

    /** 从拦截器塞进 request 的登录用户里取 id */
    private Long currentUserId(HttpServletRequest request) {
        Object u = request.getAttribute("loginUser");
        return (u instanceof SysUser) ? ((SysUser) u).getId() : null;
    }
}
