package com.bjfu.senzhi.controller.species;

import com.bjfu.senzhi.entity.SpeciesSuggestion;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.service.SpeciesSuggestionService;
import com.bjfu.senzhi.util.CurrentUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

/** 物种知识建议：专家提交（/expert/suggestion）与管理员审核（/admin/suggestion）。 */
@Controller
public class SpeciesSuggestionController {

    private final SpeciesSuggestionService service;

    @Autowired
    public SpeciesSuggestionController(SpeciesSuggestionService service) { this.service = service; }

    private void model(Model m, HttpServletRequest request) {
        m.addAttribute("csrfToken", SpeciesRequest.csrf(request));
        m.addAttribute("fields", SpeciesSuggestionService.fields());
        m.addAttribute("actorName", CurrentUser.get() == null ? "" : CurrentUser.get().getRealName());
    }

    /* ==================== 专家：我的建议 ==================== */

    @GetMapping("/expert/suggestion")
    public String mine(@RequestParam(value = "status", required = false) String status,
                       @RequestParam(value = "pageNum", defaultValue = "1") int pageNum,
                       @RequestParam(value = "pageSize", defaultValue = "10") int pageSize,
                       @RequestParam(value = "ok", required = false) String ok,
                       HttpServletRequest request, Model model) {
        if (CurrentUser.id() == null) return "redirect:/login?redirect=/expert/suggestion";
        model(model, request);
        long total = service.countMine(status);
        int size = Math.max(1, Math.min(pageSize, 100));
        model.addAttribute("total", total);
        model.addAttribute("pageNum", pageNum);
        model.addAttribute("pageSize", size);
        model.addAttribute("status", status == null ? "" : status);
        model.addAttribute("list", service.mine(status, pageNum, size));
        model.addAttribute("species", service.speciesOptions());
        model.addAttribute("canSuggest", service.canSuggest());
        model.addAttribute("submitted", "1".equals(ok));
        return "species/suggestion_mine";
    }

    @PostMapping("/expert/suggestion")
    public String submit(@RequestParam(value = "speciesId", required = false) Long speciesId,
                         @RequestParam(value = "speciesName", required = false) String speciesName,
                         @RequestParam(value = "fieldCode", required = false) String fieldCode,
                         @RequestParam(value = "suggestedValue", required = false) String suggestedValue,
                         @RequestParam(value = "reason", required = false) String reason,
                         HttpServletRequest request) {
        SpeciesRequest.verifyCsrf(request);
        service.submit(speciesId, speciesName, fieldCode, suggestedValue, reason);
        return "redirect:/expert/suggestion?ok=1";
    }

    /* ==================== 管理员：审核 ==================== */

    @GetMapping("/admin/suggestion/list")
    public String reviewList(@RequestParam(value = "status", required = false) String status,
                             @RequestParam(value = "pageNum", defaultValue = "1") int pageNum,
                             @RequestParam(value = "pageSize", defaultValue = "10") int pageSize,
                             HttpServletRequest request, Model model) {
        if (CurrentUser.id() == null) return "redirect:/login?redirect=/admin/suggestion/list";
        model(model, request);
        long total = service.countAll(status);
        int size = Math.max(1, Math.min(pageSize, 100));
        model.addAttribute("total", total);
        model.addAttribute("pageNum", pageNum);
        model.addAttribute("pageSize", size);
        model.addAttribute("status", status == null ? "" : status);
        model.addAttribute("list", service.all(status, pageNum, size));
        model.addAttribute("canReview", service.canReview());
        return "admin/suggestion_review";
    }

    @PostMapping("/admin/suggestion/{id}/review")
    public String review(@PathVariable("id") Long id,
                         @RequestParam(value = "decision", required = false) String decision,
                         @RequestParam(value = "note", required = false) String note,
                         HttpServletRequest request) {
        SpeciesRequest.verifyCsrf(request);
        service.review(id, "approve".equals(decision), note);
        return "redirect:/admin/suggestion/list?status=PENDING";
    }

    @ExceptionHandler(BizException.class)
    public String error(BizException e, Model model) {
        model.addAttribute("code", e.getCode());
        model.addAttribute("message", e.getMessage());
        return "error";
    }
}
