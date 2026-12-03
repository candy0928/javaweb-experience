package com.bjfu.senzhi.controller.identify;
import com.bjfu.senzhi.dto.*;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.service.identify.IdentifyTaskDeletionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import javax.servlet.http.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
@Controller
public class IdentifyTaskDeleteController {
 private final IdentifyTaskDeletionService tasks;
 @Autowired public IdentifyTaskDeleteController(IdentifyTaskDeletionService tasks){this.tasks=tasks;}
 @PostMapping("/api/identify/task/batchDelete") @ResponseBody
 public Result<DeleteResult> batchDelete(@RequestParam(value="ids[]",required=false)List<Long> ids,HttpServletRequest request){
  if(com.bjfu.senzhi.util.CurrentUser.id()==null)throw new BizException(401,"请先登录");
  HttpSession s=request.getSession(false);Object token=s==null?null:s.getAttribute(IdentifyFileController.SESSION_CSRF);
  String supplied=request.getHeader("X-CSRF-Token");
  if(token==null||supplied==null||!MessageDigest.isEqual(token.toString().getBytes(StandardCharsets.UTF_8),supplied.getBytes(StandardCharsets.UTF_8)))
   throw new BizException(403,"页面已过期，请刷新后重试");
  return Result.ok(tasks.deleteMine(ids));
 }
 @ExceptionHandler(BizException.class) @ResponseBody
 public ResponseEntity<Result<Object>> business(BizException e){return ResponseEntity.status(e.getCode()).body(Result.fail(e.getCode(),e.getMessage()));}
}
