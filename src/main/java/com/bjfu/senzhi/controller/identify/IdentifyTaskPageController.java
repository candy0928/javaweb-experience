package com.bjfu.senzhi.controller.identify;
import com.bjfu.senzhi.service.identify.IdentifyPageService;
import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.exception.BizException;
import org.springframework.stereotype.Controller;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.ui.Model;
import org.springframework.web.servlet.ModelAndView;
import javax.servlet.http.*;
import java.util.*;import java.io.Serializable;
import java.nio.charset.StandardCharsets;import java.security.MessageDigest;
@Controller
public class IdentifyTaskPageController {
 @Autowired private com.bjfu.senzhi.service.SpeciesService species;
 @Autowired private com.bjfu.senzhi.service.identify.IdentifyFileService files;
 private static final String NONCES="m2IdentifySubmissions";
 private final IdentifyPageService pages;
 @Autowired public IdentifyTaskPageController(IdentifyPageService pages){this.pages=pages;}
 private String csrf(HttpServletRequest r){HttpSession s=r.getSession();synchronized(s){Object v=s.getAttribute(IdentifyFileController.SESSION_CSRF);if(v==null){v=UUID.randomUUID().toString();s.setAttribute(IdentifyFileController.SESSION_CSRF,v);}return v.toString();}}
 @SuppressWarnings("unchecked") private Map<String,Submission> submissions(HttpSession s){Object v=s.getAttribute(NONCES);if(!(v instanceof Map)){v=new LinkedHashMap<String,Submission>();s.setAttribute(NONCES,v);}return (Map<String,Submission>)v;}
 @SuppressWarnings("unchecked") private void common(Model model,HttpServletRequest request){
     // 游客可以"看"识图页（上传与创建仍要求登录）：不抛 401，只标记访客模式
     boolean guest = com.bjfu.senzhi.util.CurrentUser.get() == null;
     if (!guest) {
         try { pages.requireActor(); }
         catch (com.bjfu.senzhi.exception.BizException denied) {
             // 已登录但无识图权限（如系统管理员）：同样降级为只读浏览，不给错误页
             if (denied.getCode() == 401 || denied.getCode() == 403) guest = true; else throw denied;
         }
     }
     model.addAttribute("guestMode", guest);
     if (!guest) model.addAttribute("uploadCsrf",csrf(request));
     model.addAttribute("pageSizes",Arrays.asList(10,20,50,100));
     Object old=model.asMap().get("workbenchPermissions");Map<String,Boolean> permissions=old instanceof Map?new LinkedHashMap<>((Map<String,Boolean>)old):new LinkedHashMap<>();permissions.put("IDENTIFY",!guest);model.addAttribute("workbenchPermissions",permissions);}
 @GetMapping("/identify/task")
 public String resumeExpiredSubmission(){return "redirect:/identify/task/new?recover=1";}
 @GetMapping("/identify/task/new")
 public String createPage(@RequestParam(value="taskType",defaultValue="ANIMAL_ID")String type,@RequestParam(value="fileId",required=false)Long fileId,HttpServletRequest request,Model model){
  common(model,request);pages.validateType(type);model.addAttribute("selectedType",type);if(!Boolean.TRUE.equals(model.asMap().get("guestMode"))){if(species!=null)model.addAttribute("individualSpecies",species.page(null,null,null,new PageQuery(1,100)).getList());if(files!=null)model.addAttribute("referenceFiles",files.pageMine(com.bjfu.senzhi.util.CurrentUser.id(),new PageQuery(1,100)).getList());if(fileId!=null)model.addAttribute("uploadedFile",pages.image(fileId));}
  HttpSession session=request.getSession();synchronized(session){Map<String,Submission> all=submissions(session);while(all.size()>=32)all.remove(all.keySet().iterator().next());String nonce=UUID.randomUUID().toString();all.put(nonce,new Submission());model.addAttribute("submissionToken",nonce);}return "identify/task_new";
 }
 public String create(String type,Long fileId,String token,String nonce,HttpServletRequest request){return createWithReference(type,fileId,token,nonce,null,null,request);}
 @PostMapping("/identify/task")
 public String createWithReference(@RequestParam("taskType")String type,@RequestParam("fileId")Long fileId,@RequestParam("csrfToken")String token,@RequestParam("submissionToken")String nonce,@RequestParam(value="individualId",required=false)Long individualId,@RequestParam(value="referenceFileId",required=false)Long referenceFileId,HttpServletRequest request){
  pages.requireActor();HttpSession session=request.getSession(false);Object expected=session==null?null:session.getAttribute(IdentifyFileController.SESSION_CSRF);
  if(expected==null||token==null||!MessageDigest.isEqual(expected.toString().getBytes(StandardCharsets.UTF_8),token.getBytes(StandardCharsets.UTF_8)))throw new BizException(403,"页面已过期，请刷新后重新提交");
  synchronized(session){Submission state=submissions(session).get(nonce);if(state==null)throw new BizException(409,"提交凭证已失效，请重新打开创建页面");
   if(state.started){if(!Objects.equals(type,state.type)||!Objects.equals(fileId,state.file)||!Objects.equals(individualId,state.individual)||!Objects.equals(referenceFileId,state.reference))throw new BizException(409,"同一提交凭证不能更换文件或任务类型");if(state.task==null)throw new BizException(409,"本次提交已处理，请先检查识别历史");return "redirect:/identify/task/"+state.task;}
   pages.validateType(type);pages.image(fileId);state.type=type;state.file=fileId;state.individual=individualId;state.reference=referenceFileId;state.started=true;state.task=pages.createWithReference(type,fileId,individualId,referenceFileId);return "redirect:/identify/task/"+state.task;
  }
 }
 @GetMapping("/identify/task/list")
 public String history(@RequestParam(value="pageNum",defaultValue="1")int pageNum,@RequestParam(value="pageSize",defaultValue="10")int pageSize,@RequestParam(value="keyword",required=false)String keyword,@RequestParam(value="module",required=false)String module,HttpServletRequest request,Model model){common(model,request);String mediaType="audio".equalsIgnoreCase(module==null?"":module)?"AUDIO":("workbench".equals(request.getParameter("shell"))?null:"IMAGE");Map<String,Object> filters=new LinkedHashMap<String,Object>();filters.put("keyword",keyword==null?"":keyword);if(module!=null&&!module.isEmpty())filters.put("module",module);model.addAttribute("listFilters",filters);model.addAttribute("page",pages.history(new PageQuery(pageNum,pageSize),keyword,mediaType));return "identify/task_list";}
 @GetMapping("/identify/task/{id}")
 public String detail(@PathVariable("id")Long id,HttpServletRequest request,Model model){common(model,request);model.addAttribute("task",pages.detail(id));return "identify/task_detail";}
 @ExceptionHandler(BizException.class) public ModelAndView business(BizException e){ModelAndView v=new ModelAndView("error");v.setStatus(org.springframework.http.HttpStatus.valueOf(e.getCode()));v.addObject("code",e.getCode());v.addObject("message",e.getMessage());return v;}
 private static final class Submission implements Serializable {private static final long serialVersionUID=1;boolean started;String type;Long file,task,individual,reference;}
}
