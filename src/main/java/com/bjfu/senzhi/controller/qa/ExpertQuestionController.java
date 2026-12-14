package com.bjfu.senzhi.controller.qa;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.entity.ExpertQuestion;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.service.ExpertQuestionService;
import com.bjfu.senzhi.util.CurrentUser;
import com.bjfu.senzhi.util.StatusDict;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import javax.servlet.http.*;
import java.util.*;

@Controller
@RequestMapping("/expert/question")
public class ExpertQuestionController {
    @Autowired private ExpertQuestionService service;
    @Autowired private com.bjfu.senzhi.mapper.PublicQaMapper publicQaMapper;
    @Autowired private com.bjfu.senzhi.service.identify.FileAccessService fileAccess;
    private static final String CSRF="m5QuestionCsrf",FORMS="m5QuestionForms";
    private String token(HttpServletRequest request){
        HttpSession s=request.getSession();
        synchronized(s){
            if(s.getAttribute(CSRF)==null)s.setAttribute(CSRF,UUID.randomUUID().toString());
            return (String)s.getAttribute(CSRF);
        }
    }
    private void verify(HttpServletRequest request,String csrf){
        HttpSession s=request.getSession(false);
        if(s==null || csrf==null || !csrf.equals(s.getAttribute(CSRF)))throw new BizException(403,"页面已失效，请刷新");
    }
    @SuppressWarnings("unchecked") private Map<String,Long> forms(HttpSession s){
        if(s.getAttribute(FORMS)==null)s.setAttribute(FORMS,new LinkedHashMap<String,Long>());
        return (Map<String,Long>)s.getAttribute(FORMS);
    }
    private void view(HttpServletRequest request,Model model){
        model.addAttribute("csrfToken",token(request));
        model.addAttribute("actorId",CurrentUser.id());
        model.addAttribute("canDispatch",service.canDispatch());
        model.addAttribute("canClose",service.canClose());
        model.addAttribute("isExpert",service.isExpert());
        model.addAttribute("canAsk",service.canAsk());
    }
    private String uploadCsrf(HttpServletRequest request){
        HttpSession session=request.getSession();
        synchronized(session){
            Object token=session.getAttribute(com.bjfu.senzhi.controller.identify.IdentifyFileController.SESSION_CSRF);
            if(token==null){
                token=UUID.randomUUID().toString();
                session.setAttribute(com.bjfu.senzhi.controller.identify.IdentifyFileController.SESSION_CSRF,token);
            }
            return token.toString();
        }
    }
    /** 逗号分隔的附件编号；空值返回空列表，非法格式或非正数一律 422。 */
    private List<Long> attachmentIds(String raw){
        if(raw==null || raw.trim().isEmpty())return Collections.emptyList();
        List<Long> ids=new ArrayList<Long>();
        for(String part:raw.split(",")){
            String value=part.trim();
            if(value.isEmpty())continue;
            try{
                long id=Long.parseLong(value);
                if(id<1)throw new NumberFormatException();
                ids.add(id);
            }
            catch(NumberFormatException invalid){
                throw new BizException(422,"附件编号格式不正确");
            }
        }
        return ids;
    }
    @ExceptionHandler(BizException.class) public ModelAndView error(BizException e){
        ModelAndView v=new ModelAndView("error");
        v.addObject("code",e.getCode());
        v.addObject("message",e.getMessage());
        v.setStatus(HttpStatus.valueOf(e.getCode()));
        return v;
    }
    /** 专家工作台「待我鉴定」：分配给我的问题（默认全部状态，可按状态筛选） */
    @RequestMapping(value="/verify",method=RequestMethod.GET)
    public String verify(@RequestParam(value="status",defaultValue="") String status,
                         @RequestParam(value="kind",defaultValue="") String kind,
                         @RequestParam(value="pageNum",defaultValue="1") int pageNum,
                         @RequestParam(value="pageSize",defaultValue="10") int pageSize,
                         HttpServletRequest request,Model model){
        view(request,model);
        model.addAttribute("page",service.page("assigned",status,kind,new PageQuery(pageNum,pageSize)));
        model.addAttribute("kind",kind==null?"":kind);
        model.addAttribute("scope","assigned");
        model.addAttribute("status",status);
        model.addAttribute("statusOptions",StatusDict.options(StatusDict.QUESTION));
        model.addAttribute("pageSizes",Arrays.asList(10,20,50,100));
        Map<String,String> filters=new LinkedHashMap<>();
        filters.put("scope","assigned");
        filters.put("status",status);
        model.addAttribute("listFilters",filters);
        return "qa/verify_list";
    }

    /** 顶部导航进入的公开页：介绍 + 已公开问答（游客可看） */
    @RequestMapping(value="/hub",method=RequestMethod.GET)
    public String hub(HttpServletRequest request,Model model){
        model.addAttribute("publicQuestions",publicQaMapper.selectPublic(5));
        model.addAttribute("publicTitle","专家问答");
        model.addAttribute("publicActive","expertQ");
        if(request.getAttribute("loginUser")!=null){
            model.addAttribute("canAsk",service.canAsk());
        }
        return "qa/question_hub";
    }

    @RequestMapping(value="/list",method=RequestMethod.GET)
    public String list(@RequestParam(value="shell",required=false) String shell,
                       @RequestParam(value="scope",defaultValue="") String scope,
                       @RequestParam(value="status",defaultValue="") String status,
                       @RequestParam(value="kind",defaultValue="") String kind,
                       @RequestParam(value="pageNum",defaultValue="1") int pageNum,
                       @RequestParam(value="pageSize",defaultValue="10") int pageSize,
                       HttpServletRequest request,Model model){
        // 默认范围按权限决定：有分派/关闭权限的账号默认看"全部管理"，普通用户看"我的问题"
        if(scope==null || scope.trim().isEmpty()){
            scope=(service.canDispatch()||service.canClose())?"manage":"mine";
        }
        // 顶部导航进入（shell=public）：公开页——介绍 + 已公开问答；工作台只保留记录列表
        Object shellFlag=request.getAttribute("shellPublic");
        if(Boolean.TRUE.equals(shellFlag) || "public".equals(shell)){
            view(request,model);
            model.addAttribute("publicQuestions",publicQaMapper.selectPublic(5));
            model.addAttribute("publicTitle","专家问答");
            model.addAttribute("publicActive","expertQ");
            return "qa/question_hub";
        }
        model.addAttribute("page",service.page(scope,status,kind,new PageQuery(pageNum,pageSize)));
        view(request,model);
        model.addAttribute("kind",kind==null?"":kind);
        model.addAttribute("scope",scope);
        model.addAttribute("status",status);
        model.addAttribute("statusOptions",StatusDict.options(StatusDict.QUESTION));
        model.addAttribute("pageSizes",Arrays.asList(10,20,50,100));
        Map<String,String> filters=new LinkedHashMap<>();
        filters.put("scope",scope);
        filters.put("status",status);
        filters.put("kind",kind==null?"":kind);
        model.addAttribute("listFilters",filters);
        HttpSession s=request.getSession();
        synchronized(s){
            Map<String,Long> pending=forms(s);
            String nonce=UUID.randomUUID().toString();
            pending.put(CurrentUser.id()+":"+nonce,null);
            while(pending.size()>100)pending.remove(pending.keySet().iterator().next());
            model.addAttribute("formToken",nonce);
        }
        return "qa/question_list";
    }
    @RequestMapping(value="/create",method=RequestMethod.POST)
    public String create(@RequestParam(value="title",required=false) String title,
                         @RequestParam(value="direction",required=false) String direction,
                         @RequestParam(value="background",required=false) String background,
                         @RequestParam(value="csrfToken",required=false) String csrf,
                         @RequestParam(value="formToken",required=false) String nonce,
                         HttpServletRequest request){
        verify(request,csrf);
        requireQuestionFields(direction, background);
        HttpSession s=request.getSession();
        Long id;
        synchronized(s){
            Map<String,Long> pending=forms(s);
            String key=CurrentUser.id()+":"+nonce;
            if(nonce==null || !pending.containsKey(key))throw new BizException(409,"提问表单已失效，请刷新");
            id=pending.get(key);
            if(id==null){
                id=createWithRetry(title,direction,background);
                pending.put(key,id);
            }
        }
        return "redirect:/expert/question/"+id;
    }
    /** 页面三颗星与后端校验保持一致：标题、方向、背景都必填。 */
    private void requireQuestionFields(String direction,String background){
        if(direction==null || direction.trim().isEmpty())throw new BizException(422,"请选择专业方向");
        if(background==null || background.trim().isEmpty())throw new BizException(422,"请填写背景说明");
    }
    private Long createWithRetry(String title,String direction,String background){
        for(int attempt=0;attempt<3;attempt++){
            try{
                return service.create(title,direction,background);
            }
            catch(DuplicateKeyException error){
                if(error.getMessage()==null || !error.getMessage().contains("uk_eq_no"))throw error;
            }
        }
        throw new BizException(503,"问题编号生成冲突，请重试");
    }
    @RequestMapping(value="/new",method=RequestMethod.GET)
    public String newQuestion(@RequestParam(value="sourceType",required=false) String sourceType,
            @RequestParam(value="sourceId",required=false) Long sourceId,
            @RequestParam(value="speciesId",required=false) Long speciesId,
            @RequestParam(value="fileId",required=false) Long fileId,
            @RequestParam(value="title",required=false) String title,HttpServletRequest request,Model model){
        model.addAttribute("prefill",service.prefill(sourceType,sourceId,speciesId,fileId,title));
        view(request,model);
        model.addAttribute("uploadCsrf",uploadCsrf(request));
        HttpSession session=request.getSession();
        synchronized(session){
            Map<String,Long> pending=forms(session);
            String nonce=UUID.randomUUID().toString();
            pending.put(CurrentUser.id()+":"+nonce,null);
            while(pending.size()>100)pending.remove(pending.keySet().iterator().next());
            model.addAttribute("formToken",nonce);
        }
        return "qa/question_new";
    }
    @RequestMapping(value="/create-from-source",method=RequestMethod.POST)
    public String createFromSource(@RequestParam(value="title",required=false) String title,
            @RequestParam(value="direction",required=false) String direction,
            @RequestParam(value="background",required=false) String background,
            @RequestParam(value="sourceType",required=false) String sourceType,
            @RequestParam(value="sourceId",required=false) Long sourceId,
            @RequestParam(value="speciesId",required=false) Long speciesId,
            @RequestParam(value="fileId",required=false) Long fileId,
            @RequestParam(value="fileIds",required=false) String fileIds,
            @RequestParam(value="csrfToken",required=false) String csrf,
            @RequestParam(value="formToken",required=false) String nonce,
            HttpServletRequest request){
        verify(request,csrf);
        requireQuestionFields(direction, background);
        HttpSession session=request.getSession();
        Long id;
        synchronized(session){
            Map<String,Long> pending=forms(session);
            String key=CurrentUser.id()+":"+nonce;
            if(nonce==null || !pending.containsKey(key))throw new BizException(409,"提问表单已失效，请刷新");
            id=pending.get(key);
            if(id==null){
                for(int attempt=0;attempt<3;attempt++){
                    try{
                        id=service.createFromSource(title,direction,background,sourceType,sourceId,speciesId,fileId,attachmentIds(fileIds));
                        break;
                    }
                    catch(DuplicateKeyException error){
                        if(error.getMessage()==null || !error.getMessage().contains("uk_eq_no"))throw error;
                    }
                }
                if(id==null)throw new BizException(503,"问题编号生成冲突，请重试");
                pending.put(key,id);
            }
        }
        return "redirect:/expert/question/"+id;
    }
    @RequestMapping(value="/{id}",method=RequestMethod.GET)
    public String detail(@PathVariable("id") Long id,HttpServletRequest request,Model model){
        ExpertQuestion q=service.detail(id);
        model.addAttribute("question",q);
        model.addAttribute("replies",service.replies(id));
        model.addAttribute("supplements",service.supplements(id));
        model.addAttribute("attachments",fileAccess.listRelated(CurrentUser.id(),"QUESTION",id));
        model.addAttribute("uploadCsrf",uploadCsrf(request));
        view(request,model);
        if(service.canDispatch() && "UNASSIGNED".equals(q.getStatus()))
            model.addAttribute("experts",service.eligibleExpertsWithDirection());
        return "qa/question_detail";
    }

    @RequestMapping(value="/{id}/assign",method=RequestMethod.POST)
    public String assign(@PathVariable("id") Long id,
                         @RequestParam(value="expertId",required=false) Long expertId,
                         @RequestParam(value="csrfToken",required=false) String csrf,
                         @RequestParam(value="expectedVersion",required=false) Long version,
                         HttpServletRequest request,RedirectAttributes flash){
        verify(request,csrf);
        service.execute(id,"ASSIGN",expertId,null,version);
        flash.addFlashAttribute("successMessage","已分派专家");
        return "redirect:/expert/question/"+id;
    }
    @RequestMapping(value="/{id}/accept",method=RequestMethod.POST)
    public String accept(@PathVariable("id") Long id,
                         @RequestParam(value="csrfToken",required=false) String csrf,
                         @RequestParam(value="expectedVersion",required=false) Long version,
                         HttpServletRequest request,RedirectAttributes flash){
        verify(request,csrf);
        service.execute(id,"ACCEPT",null,null,version);
        flash.addFlashAttribute("successMessage","已接收问题");
        return "redirect:/expert/question/"+id;
    }
    @RequestMapping(value="/{id}/reject",method=RequestMethod.POST)
    public String reject(@PathVariable("id") Long id,
                         @RequestParam(value="reason",required=false) String reason,
                         @RequestParam(value="csrfToken",required=false) String csrf,
                         @RequestParam(value="expectedVersion",required=false) Long version,
                         HttpServletRequest request){
        verify(request,csrf);
        service.execute(id,"REJECT",null,reason,version);
        return "redirect:/expert/question/list?scope=assigned";
    }
    @RequestMapping(value="/{id}/request-supplement",method=RequestMethod.POST)
    public String request(@PathVariable("id") Long id,
                         @RequestParam(value="content",required=false) String content,
                         @RequestParam(value="csrfToken",required=false) String csrf,
                         @RequestParam(value="expectedVersion",required=false) Long version,
                         HttpServletRequest request){
        verify(request,csrf);
        service.execute(id,"REQUEST",null,content,version);
        return "redirect:/expert/question/"+id;
    }
    @RequestMapping(value="/{id}/supplement",method=RequestMethod.POST)
    public String supplement(@PathVariable("id") Long id,
                         @RequestParam(value="content",required=false) String content,
                         @RequestParam(value="fileIds",required=false) String fileIds,
                         @RequestParam(value="csrfToken",required=false) String csrf,
                         @RequestParam(value="expectedVersion",required=false) Long version,
                         HttpServletRequest request){
        verify(request,csrf);
        service.execute(id,"SUPPLEMENT",null,content,version,attachmentIds(fileIds));
        return "redirect:/expert/question/"+id;
    }
    @RequestMapping(value="/{id}/answer",method=RequestMethod.POST)
    public String answer(@PathVariable("id") Long id,
                         @RequestParam(value="content",required=false) String content,
                         @RequestParam(value="csrfToken",required=false) String csrf,
                         @RequestParam(value="expectedVersion",required=false) Long version,
                         HttpServletRequest request){
        verify(request,csrf);
        service.execute(id,"ANSWER",null,content,version);
        return "redirect:/expert/question/"+id;
    }
    @RequestMapping(value="/{id}/public",method=RequestMethod.POST)
    public String setPublic(@PathVariable("id") Long id,
                         @RequestParam(value="isPublic",required=false,defaultValue="0") String isPublic,
                         @RequestParam(value="csrfToken",required=false) String csrf,
                         HttpServletRequest request){
        verify(request,csrf);
        service.setPublic(id,"1".equals(isPublic));
        return "redirect:/expert/question/"+id;
    }
    @RequestMapping(value="/{id}/close",method=RequestMethod.POST)
    public String close(@PathVariable("id") Long id,
                         @RequestParam(value="reason",required=false) String content,
                         @RequestParam(value="csrfToken",required=false) String csrf,
                         @RequestParam(value="expectedVersion",required=false) Long version,
                         HttpServletRequest request){
        verify(request,csrf);
        service.execute(id,"CLOSE",null,content,version);
        return "redirect:/expert/question/"+id;
    }
}
