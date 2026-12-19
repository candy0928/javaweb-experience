package com.bjfu.senzhi.controller.community;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.dto.Result;
import com.bjfu.senzhi.entity.ReportRecord;
import com.bjfu.senzhi.entity.Post;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.service.PostService;
import com.bjfu.senzhi.service.ReportService;
import com.bjfu.senzhi.util.StatusDict;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import javax.servlet.http.HttpServletRequest;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

import static com.bjfu.senzhi.controller.community.CommunityRequest.*;

@Controller
public class ReportController {
    private static final String LIST = "/admin/community/report/list";
    private final ReportService reports;
    private final PostService posts;

    // 注入举报业务服务及只读帖子查询服务
    @Autowired
    public ReportController(ReportService reports, PostService posts) {
        this.reports = reports;
        this.posts = posts;
    }

    // 保留既有隔离测试使用的单参数构造方法。
    public ReportController(ReportService reports) {
        this(reports, null);
    }

    // 接收 JSON 格式的举报 API 请求
    @PostMapping(value = "/api/report/submit", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public Result<Map<String, Object>> submitJson(@RequestBody SubmitRequest body, HttpServletRequest request) {
        verifyCsrf(request);
        return saved(reports.submit(actor(), body.getBizType(), parseId(body.getBizId()), body.getReason()));
    }

    // 接收表单格式的举报 API 请求
    @PostMapping(value = "/api/report/submit", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    @ResponseBody
    public Result<Map<String, Object>> submitApiForm(@RequestParam("bizType") String type,
            @RequestParam("bizId") String id, @RequestParam("reason") String reason, HttpServletRequest request) {
        verifyCsrf(request);
        return saved(reports.submit(actor(), type, parseId(id), reason));
    }

    // 处理帖子详情页的举报表单，成功后返回原帖子
    @PostMapping("/community/posts/{id}/report")
    public String submitForm(@PathVariable("id") String id, @RequestParam("reason") String reason,
                             HttpServletRequest request, RedirectAttributes flash) {
        verifyCsrf(request);
        Long postId = parseId(id);
        reports.submit(actor(), "POST", postId, reason);
        flash.addFlashAttribute("notice", "举报已提交");
        return "redirect:/community/posts/" + postId;
    }

    // 举报列表查询 API，返回分页 JSON 数据
    @GetMapping("/api/admin/report/list")
    @ResponseBody
    public Result<PageResult<ReportRecord>> listApi(@RequestParam(value = "status", defaultValue = "PENDING") String status,
            @RequestParam(value = "bizType", required = false) String type,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "pageNum", defaultValue = "1") int pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") int pageSize) {
        return Result.ok(reports.page(actor(), status, type, keyword, new PageQuery(pageNum, pageSize)));
    }

    // 打开管理员举报列表，默认查询待处理举报
    @GetMapping(LIST)
    public String list(@RequestParam(value = "status", defaultValue = "PENDING") String status,
                       @RequestParam(value = "bizType", defaultValue = "POST") String type,
                       @RequestParam(value = "keyword", required = false) String keyword,
                       @RequestParam(value = "pageNum", defaultValue = "1") int pageNum,
                       @RequestParam(value = "pageSize", defaultValue = "10") int pageSize, Model model) {

        // 准备分页结果及分页组件参数
        model.addAttribute("page", reports.page(actor(), status, type, keyword, new PageQuery(pageNum, pageSize)));
        model.addAttribute("pageSizes", Arrays.asList(10, 20, 50, 100));
        model.addAttribute("listBasePath", LIST);

        // 封装筛选条件及状态选项，用于页面展示和回显
        Map<String, String> filters = new LinkedHashMap<>();
        filters.put("status", status);
        filters.put("bizType", type);
        if (keyword != null && !keyword.trim().isEmpty()) filters.put("keyword", keyword.trim());
        model.addAttribute("listFilters", filters);
        model.addAttribute("statusOptions", StatusDict.options(StatusDict.REPORT));
        return "community/report_list";
    }

    // 打开举报详情，准备举报对象及 CSRF Token
    @GetMapping("/admin/community/report/{id}")
    public String detail(@PathVariable("id") String id, HttpServletRequest request, Model model) {
        ReportRecord report = reports.get(actor(), parseId(id));
        model.addAttribute("report", report);
        // 仅补充目标帖子的当前公开版本，举报处理仍由 ReportService.handle 完成。
        if (posts != null && report.getBizId() != null && report.getPostTitle() != null) {
            try {
                Post targetPost = posts.getForReview(actor(), report.getBizId());
                model.addAttribute("targetPost", targetPost);
                model.addAttribute("targetPostImages", posts.imageFileIds(targetPost.getId()));
            } catch (BizException e) {
                // 帖子可能在打开详情前被删除；保留举报记录并由页面显示不可用提示。
                if (e.getCode() != 404) throw e;
            }
        }
        model.addAttribute("csrfToken", csrf(request));
        return "community/report_detail";
    }

    // 接收 JSON 格式的举报处理 API 请求
    @PostMapping(value = "/api/admin/report/handle", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public Result<ReportRecord> handleJson(@RequestBody HandleRequest body, HttpServletRequest request) {
        verifyCsrf(request);
        return Result.ok(reports.handle(actor(), parseId(body.getReportId()), body.getStatus(), body.getOpinion()));
    }

    // 接收表单格式的举报处理 API 请求
    @PostMapping(value = "/api/admin/report/handle", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    @ResponseBody
    public Result<ReportRecord> handleApiForm(@RequestParam("reportId") String id,
            @RequestParam("status") String status, @RequestParam("opinion") String opinion,
            HttpServletRequest request) {
        verifyCsrf(request);
        return Result.ok(reports.handle(actor(), parseId(id), status, opinion));
    }

    // 处理管理员举报处理表单，成功后返回举报详情
    @PostMapping("/admin/community/report/handle")
    public String handleForm(@RequestParam("reportId") String id, @RequestParam("status") String status,
                             @RequestParam("opinion") String opinion, HttpServletRequest request,
                             RedirectAttributes flash) {
        verifyCsrf(request);
        Long reportId = parseId(id);
        reports.handle(actor(), reportId, status, opinion);
        flash.addFlashAttribute("notice", "举报处理已保存");
        return "redirect:/admin/community/report/" + reportId;
    }

    // 统一处理业务异常
    @ExceptionHandler(BizException.class)
    public Object handleBiz(BizException e, HttpServletRequest request) {
        return error(e, request);
    }

    // 统一处理请求格式及参数异常
    @ExceptionHandler({HttpMessageNotReadableException.class, MissingServletRequestParameterException.class,
            MethodArgumentTypeMismatchException.class})
    public Object invalidRequest(HttpServletRequest request) {
        return error(new BizException(422, "请求格式或参数不正确"), request);
    }

    // 封装举报提交成功的 API 响应
    private Result<Map<String, Object>> saved(Long id) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", id);
        data.put("status", "PENDING");
        return Result.ok(data);
    }

    // 举报提交请求 DTO
    public static class SubmitRequest {
        private String bizType;
        private String bizId;
        private String reason;
        public String getBizType() { return bizType; }
        public void setBizType(String bizType) { this.bizType = bizType; }
        public String getBizId() { return bizId; }
        public void setBizId(String bizId) { this.bizId = bizId; }
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
    }

    // 举报处理请求 DTO
    public static class HandleRequest {
        private String reportId;
        private String status;
        private String opinion;
        public String getReportId() { return reportId; }
        public void setReportId(String reportId) { this.reportId = reportId; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public String getOpinion() { return opinion; }
        public void setOpinion(String opinion) { this.opinion = opinion; }
    }
}
