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
 private static final String NONCES="m2IdentifySubmissions";
 private final IdentifyPageService pages;
 @Autowired public IdentifyTaskPageController(IdentifyPageService pages){this.pages=pages;}
 private String csrf(HttpServletRequest r){HttpSession s=r.getSession();synchronized(s){Object v=s.getAttribute(IdentifyFileController.SESSION_CSRF);if(v==null){v=UUID.randomUUID().toString();s.setAttribute(IdentifyFileController.SESSION_CSRF,v);}return v.toString();}}
 @SuppressWarnings("unchecked") private Map<String,Submission> submissions(HttpSession s){Object v=s.getAttribute(NONCES);if(!(v instanceof Map)){v=new LinkedHashMap<String,Submission>();s.setAttribute(NONCES,v);}return (Map<String,Submission>)v;}
 @SuppressWarnings("unchecked") private void common(Model model,HttpServletRequest request){pages.requireActor();model.addAttribute("uploadCsrf",csrf(request));model.addAttribute("pageSizes",Arrays.asList(10,20,50,100));Object old=model.asMap().get("workbenchPermissions");Map<String,Boolean> permissions=old instanceof Map?new LinkedHashMap<>((Map<String,Boolean>)old):new LinkedHashMap<>();permissions.put("IDENTIFY",true);model.addAttribute("workbenchPermissions",permissions);}
 @GetMapping("/identify/task/new")
 public String createPage(@RequestParam(value="taskType",defaultValue="ANIMAL_ID")String type,@RequestParam(value="fileId",required=false)Long fileId,HttpServletRequest request,Model model){
  common(model,request);pages.validateType(type);model.addAttribute("selectedType",type);if(fileId!=null)model.addAttribute("uploadedFile",pages.image(fileId));
  HttpSession session=request.getSession();synchronized(session){Map<String,Submission> all=submissions(session);while(all.size()>=32)all.remove(all.keySet().iterator().next());String nonce=UUID.randomUUID().toString();all.put(nonce,new Submission());model.addAttribute("submissionToken",nonce);}return "identify/task_new";
 }
 @PostMapping("/identify/task")
 public String create(@RequestParam("taskType")String type,@RequestParam("fileId")Long fileId,@RequestParam("csrfToken")String token,@RequestParam("submissionToken")String nonce,HttpServletRequest request){
  pages.requireActor();HttpSession session=request.getSession(false);Object expected=session==null?null:session.getAttribute(IdentifyFileController.SESSION_CSRF);
  if(expected==null||token==null||!MessageDigest.isEqual(expected.toString().getBytes(StandardCharsets.UTF_8),token.getBytes(StandardCharsets.UTF_8)))throw new BizException(403,"页面已过期，请刷新后重新提交");
  synchronized(session){Submission state=submissions(session).get(nonce);if(state==null)throw new BizException(409,"提交凭证已失效，请重新打开创建页面");
   if(state.started){if(!Objects.equals(type,state.type)||!Objects.equals(fileId,state.file))throw new BizException(409,"同一提交凭证不能更换文件或任务类型");if(state.task==null)throw new BizException(409,"本次提交已处理，请先检查识别历史");return "redirect:/identify/task/"+state.task;}
   pages.validateType(type);pages.image(fileId);state.type=type;state.file=fileId;state.started=true;state.task=pages.create(type,fileId);return "redirect:/identify/task/"+state.task;
  }
 }
 @GetMapping("/identify/task/list")
 public String history(@RequestParam(value="pageNum",defaultValue="1")int pageNum,@RequestParam(value="pageSize",defaultValue="10")int pageSize,HttpServletRequest request,Model model){common(model,request);model.addAttribute("page",pages.history(new PageQuery(pageNum,pageSize)));return "identify/task_list";}
 @GetMapping("/identify/task/{id}")
 public String detail(@PathVariable("id")Long id,HttpServletRequest request,Model model){common(model,request);model.addAttribute("task",pages.detail(id));return "identify/task_detail";}
 @ExceptionHandler(BizException.class) public ModelAndView business(BizException e){ModelAndView v=new ModelAndView("error");v.setStatus(org.springframework.http.HttpStatus.valueOf(e.getCode()));v.addObject("code",e.getCode());v.addObject("message",e.getMessage());return v;}
 private static final class Submission implements Serializable {private static final long serialVersionUID=1;boolean started;String type;Long file,task;}
}
