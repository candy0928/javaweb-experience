package com.bjfu.senzhi.controller.qa;
import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.service.ExpertCertificationService;
import com.bjfu.senzhi.util.StatusDict;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.util.UUID;
@Controller
@RequestMapping("/expert/cert")
public class ExpertCertificationController {
    private static final String KEY="m5ExpertCertCsrf";
    @Autowired private ExpertCertificationService service;
    private String token(HttpServletRequest request) {
        HttpSession session=request.getSession();
        synchronized(session) {
            if (session.getAttribute(KEY)==null) { session.setAttribute(KEY,UUID.randomUUID().toString()); }
            return (String)session.getAttribute(KEY);
        }
    }
    private void verify(HttpServletRequest request,String csrfToken) {
        HttpSession session=request.getSession(false);
        Object expected=session==null ? null : session.getAttribute(KEY);
        if (!(expected instanceof String) || !expected.equals(csrfToken)) { throw new BizException(403,"页面已失效，请刷新重试"); }
    }
    @ExceptionHandler(BizException.class)
    public ModelAndView error(BizException e) {
        ModelAndView view=new ModelAndView("error");
        view.addObject("code",e.getCode());
        view.addObject("message",e.getMessage());
        view.setStatus(HttpStatus.valueOf(e.getCode()));
        return view;
    }
    @RequestMapping(value="/mine",method=RequestMethod.GET)
    public String mine(HttpServletRequest request,Model model) {
        model.addAttribute("profile",service.mine());
        model.addAttribute("canAudit",service.canAudit());
        model.addAttribute("csrfToken",token(request));
        return "qa/expert_cert_mine";
    }
    @RequestMapping(value="/apply",method=RequestMethod.POST)
    public String apply(@RequestParam(value="direction",required=false) String direction,
                        @RequestParam(value="intro",required=false) String intro,
                        @RequestParam(value="csrfToken",required=false) String csrfToken,
                        HttpServletRequest request,RedirectAttributes flash) {
        verify(request,csrfToken);
        service.apply(direction,intro);
        flash.addFlashAttribute("successMessage","申请已提交，请查看当前状态");
        return "redirect:/expert/cert/mine";
    }
    @RequestMapping(value="/review",method=RequestMethod.GET)
    public String review(@RequestParam(value="status",defaultValue="PENDING") String status,
                         @RequestParam(value="pageNum",defaultValue="1") int pageNum,
                         @RequestParam(value="pageSize",defaultValue="10") int pageSize,
                         HttpServletRequest request,Model model) {
        model.addAttribute("page",service.page(status,new PageQuery(pageNum,pageSize)));
        model.addAttribute("status",status);
        model.addAttribute("statusOptions",StatusDict.options(StatusDict.CERT));
        model.addAttribute("csrfToken",token(request));
        return "qa/expert_cert_review";
    }
    @RequestMapping(value="/{id}/audit",method=RequestMethod.POST)
    public String audit(@PathVariable("id") Long id,@RequestParam(value="decision",required=false) String decision,
                        @RequestParam(value="opinion",required=false) String opinion,
                        @RequestParam(value="csrfToken",required=false) String csrfToken,
                        HttpServletRequest request,RedirectAttributes flash) {
        verify(request,csrfToken);
        service.audit(id,decision,opinion);
        flash.addFlashAttribute("successMessage","审核已保存；后续结果以申请状态页为准");
        return "redirect:/expert/cert/review";
    }
}
