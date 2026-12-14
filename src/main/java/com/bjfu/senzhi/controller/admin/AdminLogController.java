package com.bjfu.senzhi.controller.admin;

import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.OperationLogMapper;
import com.bjfu.senzhi.util.CurrentUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import javax.servlet.http.HttpServletRequest;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * 操作日志查询（任务书 8(2)）。
 *
 * <p>数据来源是 {@code operation_log}，由 {@code OperationLogAspect} 自动写入。
 * 支持按操作人（账号/姓名）、业务类型、结果、日期区间筛选，分页浏览。</p>
 *
 * <p>只有持有 {@code LOG} 功能位的账号可进（管理员 / 超管）。</p>
 */
@Controller
public class AdminLogController {

    private static final String PERM_LOG = "LOG";
    private static final int DEFAULT_PAGE_SIZE = 20;

    @Autowired
    private OperationLogMapper operationLogMapper;

    @Autowired
    private com.bjfu.senzhi.service.RoleService roleService;

    @GetMapping("/admin/log")
    //从 operation_log 表里读数据，渲染成后台页面。
    public String list(@RequestParam(value = "operator", required = false) String operator,
                       @RequestParam(value = "bizType", required = false) String bizType,
                       @RequestParam(value = "result", required = false) String result,
                       @RequestParam(value = "from", required = false) String from,
                       @RequestParam(value = "to", required = false) String to,
                       @RequestParam(value = "pageNum", required = false, defaultValue = "1") int pageNum,
                       @RequestParam(value = "pageSize", required = false, defaultValue = "20") int pageSize,
                       HttpServletRequest request,
                       Model model) {
        SysUser me = CurrentUser.get();
        if (me == null) {
            throw new BizException(401, "登录已失效，请重新登录");
        }
        if (!roleService.hasFunc(me.getId(), PERM_LOG)) {
            throw new BizException(403, "没有权限查看操作日志（缺少 " + PERM_LOG + "）");
        }
        int size = normalizeSize(pageSize);
        int page = pageNum < 1 ? 1 : pageNum;
        String kw = blankToNull(operator);
        String bt = blankToNull(bizType);
        String rs = blankToNull(result);
        String df = blankToNull(from);
        String dt = blankToNull(to);

        int total = operationLogMapper.countAll(kw, bt, rs, df, dt);
        int totalPages = total == 0 ? 1 : (total + size - 1) / size;
        if (page > totalPages) {
            page = totalPages;
        }
        List<Map<String, Object>> rows =
                operationLogMapper.selectPage((page - 1) * size, size, kw, bt, rs, df, dt);

        model.addAttribute("rows", rows);
        model.addAttribute("total", total);
        model.addAttribute("pageNum", page);
        model.addAttribute("pageSize", size);
        model.addAttribute("totalPages", totalPages);
        model.addAttribute("filters", filters(kw, bt, rs, df, dt));
        model.addAttribute("bizTypes", operationLogMapper.distinctBizTypes());
        model.addAttribute("resultOptions", Arrays.asList("SUCCESS", "FAIL"));
        model.addAttribute("pageSizes", Arrays.asList(10, 20, 50, 100));
        return "admin/log";
    }

    private Map<String, Object> filters(String kw, String bt, String rs, String df, String dt) {
        Map<String, Object> map = new java.util.LinkedHashMap<String, Object>();
        map.put("operator", kw);
        map.put("bizType", bt);
        map.put("result", rs);
        map.put("from", df);
        map.put("to", dt);
        map.put("active", kw != null || bt != null || rs != null || df != null || dt != null);
        return map;
    }

    private int normalizeSize(int size) {
        // 与公共分页规范一致：只允许 10 / 20 / 50 / 100
        return (size == 10 || size == 20 || size == 50 || size == 100) ? size : DEFAULT_PAGE_SIZE;
    }

    private String blankToNull(String value) {
        return value == null || value.trim().isEmpty() ? null : value.trim();
    }
}
