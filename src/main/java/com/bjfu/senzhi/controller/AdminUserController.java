package com.bjfu.senzhi.controller;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.dto.UserRow;
import com.bjfu.senzhi.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;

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
        return "admin/user_list";
    }
}
