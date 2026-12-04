package com.bjfu.senzhi.controller.community;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.dto.Result;
import com.bjfu.senzhi.entity.ReportRecord;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.service.ReportService;
import com.bjfu.senzhi.util.StatusDict;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageNotReadableException;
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
import java.util.LinkedHashMap;
import java.util.Map;

import static com.bjfu.senzhi.controller.community.CommunityRequest.*;

@Controller
public class ReportController {
    private static final String LIST = "/admin/community/report/list";
    private final ReportService reports;

    public ReportController(ReportService reports) {
        this.reports = reports;
    }

    @PostMapping(value = "/api/report/submit", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public Result<Map<String, Object>> submitJson(@RequestBody SubmitRequest body, HttpServletRequest request) {
        verifyCsrf(request);
        return saved(reports.submit(actor(), body.getBizType(), parseId(body.getBizId()), body.getReason()));
    }

    @PostMapping(value = "/api/report/submit", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    @ResponseBody
    public Result<Map<String, Object>> submitApiForm(@RequestParam("bizType") String type,
            @RequestParam("bizId") String id, @RequestParam("reason") String reason, HttpServletRequest request) {
        verifyCsrf(request);
        return saved(reports.submit(actor(), type, parseId(id), reason));
    }

    @PostMapping("/community/posts/{id}/report")
    public String submitForm(@PathVariable("id") String id, @RequestParam("reason") String reason,
                             HttpServletRequest request, RedirectAttributes flash) {
        verifyCsrf(request);
        Long postId = parseId(id);
        reports.submit(actor(), "POST", postId, reason);
        flash.addFlashAttribute("notice", "举报已提交");
        return "redirect:/community/posts/" + postId;
    }

    @GetMapping("/api/admin/report/list")
    @ResponseBody
    public Result<PageResult<ReportRecord>> listApi(@RequestParam(value = "status", defaultValue = "PENDING") String status,
            @RequestParam(value = "bizType", required = false) String type,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "pageNum", defaultValue = "1") int pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") int pageSize) {
        return Result.ok(reports.page(actor(), status, type, keyword, new PageQuery(pageNum, pageSize)));
    }

    @GetMapping(LIST)
    public String list(@RequestParam(value = "status", defaultValue = "PENDING") String status,
                       @RequestParam(value = "bizType", defaultValue = "POST") String type,
                       @RequestParam(value = "keyword", required = false) String keyword,
                       @RequestParam(value = "pageNum", defaultValue = "1") int pageNum,
                       @RequestParam(value = "pageSize", defaultValue = "10") int pageSize, Model model) {
        model.addAttribute("page", reports.page(actor(), status, type, keyword, new PageQuery(pageNum, pageSize)));
        model.addAttribute("pageSizes", Arrays.asList(10, 20, 50, 100));
        model.addAttribute("listBasePath", LIST);
        Map<String, String> filters = new LinkedHashMap<>();
        filters.put("status", status);
        filters.put("bizType", type);
        if (keyword != null && !keyword.trim().isEmpty()) filters.put("keyword", keyword.trim());
        model.addAttribute("listFilters", filters);
        model.addAttribute("statusOptions", StatusDict.options(StatusDict.REPORT));
        return "community/report_list";
    }

    @GetMapping("/admin/community/report/{id}")
    public String detail(@PathVariable("id") String id, HttpServletRequest request, Model model) {
        model.addAttribute("report", reports.get(actor(), parseId(id)));
        model.addAttribute("csrfToken", csrf(request));
        return "community/report_detail";
    }

    @PostMapping(value = "/api/admin/report/handle", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public Result<ReportRecord> handleJson(@RequestBody HandleRequest body, HttpServletRequest request) {
        verifyCsrf(request);
        return Result.ok(reports.handle(actor(), parseId(body.getReportId()), body.getStatus(), body.getOpinion()));
    }

    @PostMapping(value = "/api/admin/report/handle", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    @ResponseBody
    public Result<ReportRecord> handleApiForm(@RequestParam("reportId") String id,
            @RequestParam("status") String status, @RequestParam("opinion") String opinion,
            HttpServletRequest request) {
        verifyCsrf(request);
        return Result.ok(reports.handle(actor(), parseId(id), status, opinion));
    }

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

    @ExceptionHandler(BizException.class)
    public Object handleBiz(BizException e, HttpServletRequest request) {
        return error(e, request);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MissingServletRequestParameterException.class,
            MethodArgumentTypeMismatchException.class})
    public Object invalidRequest(HttpServletRequest request) {
        return error(new BizException(422, "请求格式或参数不正确"), request);
    }

    private Result<Map<String, Object>> saved(Long id) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", id);
        data.put("status", "PENDING");
        return Result.ok(data);
    }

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
