package com.bjfu.senzhi.controller.notice;

import com.bjfu.senzhi.dto.DeleteResult;
import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.dto.Result;
import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.dto.NotifyRow;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.service.NotifyService;
import com.bjfu.senzhi.util.CurrentUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 站内通知列表（成员1 模块）。
 *
 * <p>同时作为「批量删除」的参考实现：接口返回 {@link DeleteResult}，
 * 与成员3 的 {@code list-ui.js} 契约一致，其他模块照抄即可。</p>
 */
@Controller
@RequestMapping("/notice")
public class NoticeController {

    @Autowired
    private NotifyService notifyService;

    private Long me() {
        SysUser user = CurrentUser.get();
        if (user == null) {
            throw new BizException(401, "请先登录");
        }
        return user.getId();
    }

    /** 通知列表：支持已读/未读筛选、分页 */
    @GetMapping("/list")
    public String list(@RequestParam(value = "status", required = false) String status,
                       @RequestParam(value = "keyword", required = false) String keyword,
                       @RequestParam(value = "pageNum", defaultValue = "1") int pageNum,
                       @RequestParam(value = "pageSize", defaultValue = "10") int pageSize,
                       Model model) {
        Long me = me();
        PageResult<NotifyRow> page = notifyService.page(me, status, new PageQuery(pageNum, pageSize));
        model.addAttribute("page", page);
        model.addAttribute("unreadCount", notifyService.unreadCount(me));
        model.addAttribute("pageSizes", java.util.Arrays.asList(10, 20, 50, 100));

        // 供公共分页组件拼接链接：翻页/切换每页条数时不丢筛选条件
        java.util.Map<String, String> listFilters = new java.util.LinkedHashMap<String, String>();
        if (keyword != null && !keyword.trim().isEmpty()) {
            listFilters.put("keyword", keyword.trim());
        }
        if (status != null && !status.trim().isEmpty()) {
            listFilters.put("status", status.trim());
        }
        model.addAttribute("listFilters", listFilters);
        // 公共筛选组件按 Map.Entry 取 key/value
        java.util.Map<String, String> options = new java.util.LinkedHashMap<String, String>();
        options.put("0", "未读");
        options.put("1", "已读");
        model.addAttribute("statusOptions", options);
        return "notice/list";
    }

    /** 点开通知：先标记已读，再跳到对应业务页面 */
    @GetMapping("/{id}/open")
    public String open(@PathVariable("id") Long id) {
        Long me = me();
        NotifyRow row = notifyService.get(me, id);
        if (row == null) {
            return "redirect:/notice/list";
        }
        notifyService.markRead(me, java.util.Collections.singletonList(id));
        String type = row.getBizType();
        Long bizId = row.getBizId();
        String target = "/notice/list";
        if (NotifyService.BIZ_TASK_ASSIGN.equals(type) && bizId != null) {
            target = "/field/task?id=" + bizId;
        } else if (NotifyService.BIZ_EXPERT_AUDIT.equals(type) || NotifyService.BIZ_EXPERT_REAUDIT.equals(type)) {
            target = "/expert/cert/mine";
        } else if (NotifyService.BIZ_REPLY.equals(type) || NotifyService.BIZ_SUPPLEMENT.equals(type)
                || NotifyService.BIZ_SUPPLEMENT_DONE.equals(type) || NotifyService.BIZ_EXPERT_ASSIGN.equals(type)
                || NotifyService.BIZ_EXPERT_CLOSE.equals(type)) {
            if (bizId != null) {
                target = "/expert/question/" + bizId;
            }
        } else if (NotifyService.BIZ_REVIEW_RETURN.equals(type) && bizId != null) {
            target = "/community/post/edit?id=" + bizId;
        }
        return "redirect:" + target;
    }

    /** 批量删除（POST + ids[] 表单，返回 JSON，供 list-ui.js 使用） */
    @PostMapping("/batchDelete")
    @ResponseBody
    public Result<DeleteResult> batchDelete(@RequestParam(value = "ids[]", required = false) List<Long> ids) {
        Long me = me();
        if (ids == null || ids.isEmpty()) {
            throw new BizException(422, "请选择要删除的通知");
        }
        if (ids.size() > 200) {
            throw new BizException(422, "一次最多删除 200 条");
        }
        return Result.ok(notifyService.deleteMine(me, ids));
    }

    /** 批量标记已读 */
    @PostMapping("/read")
    @ResponseBody
    public Result<Integer> read(@RequestParam(value = "ids[]", required = false) List<Long> ids) {
        Long me = me();
        if (ids == null || ids.isEmpty()) {
            throw new BizException(422, "请选择要标记的通知");
        }
        return Result.ok(notifyService.markRead(me, ids));
    }
}
