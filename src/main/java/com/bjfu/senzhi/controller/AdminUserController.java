package com.bjfu.senzhi.controller;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.dto.UserRow;
import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import javax.servlet.http.HttpServletRequest;

/**
 * 管理员账号列表 —— 用来验证「未登录访问 → 被拦截」这条验收标准。
 *
 * <p>本页演示 MyBatis LIMIT 分页 + 统一 PageQuery/PageResult 的用法，
 * 后面 8 个模块的分页一律照抄这个写法，禁止各写一套。
 * 复选 / 全选 / 批量删除 由成员3 的统一列表组件接入（P3）。</p>
 */
@Controller
@RequestMapping("/admin/user")
public class AdminUserController {

    @Autowired
    private UserService userService;

    @RequestMapping(value = "/list", method = RequestMethod.GET)
    public String list(@RequestParam(value = "pageNum", required = false, defaultValue = "1") int pageNum,
                       @RequestParam(value = "pageSize", required = false, defaultValue = "10") int pageSize,
                       Model model) {
        PageQuery query = new PageQuery(pageNum, pageSize);
        PageResult<UserRow> page = userService.page(query);
        model.addAttribute("page", page);
        // 每页条数选项放 model，避免在 JSP 里写 EL 列表字面量（部分容器/校验器不支持）
        model.addAttribute("pageSizes", java.util.Arrays.asList(10, 20, 50, 100));
        return "admin/user_list";
    }

    /**
     * 禁用 / 启用账号（POST 写入，禁止用 GET）。
     * 成功后重定向回列表，用 flash 属性带提示，避免刷新重复提交。
     */
    @RequestMapping(value = "/status", method = RequestMethod.POST)
    public String updateStatus(@RequestParam("id") Long id,
                               @RequestParam("status") String status,
                               HttpServletRequest request,
                               RedirectAttributes ra) {
        SysUser loginUser = (SysUser) request.getAttribute("loginUser");
        Long operatorId = (loginUser == null) ? null : loginUser.getId();
        try {
            userService.updateStatus(id, status, operatorId);
            ra.addFlashAttribute("okMsg", "DISABLED".equals(status)
                    ? "已禁用账号 " + id + "，该账号下一次请求即失效"
                    : "已启用账号 " + id);
        } catch (BizException e) {
            ra.addFlashAttribute("errMsg", e.getMessage());
        }
        return "redirect:/admin/user/list";
    }
}
