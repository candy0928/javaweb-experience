package com.bjfu.senzhi.controller.field;

import com.bjfu.senzhi.dto.*;
import com.bjfu.senzhi.entity.*;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.service.FieldTaskService;
import com.bjfu.senzhi.service.impl.FieldRules;
import com.bjfu.senzhi.util.StatusDict;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.propertyeditors.CustomDateEditor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.servlet.view.RedirectView;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import javax.servlet.http.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.io.*;

/** 所有页面位于/field下，包含移动页，避免基线/mobile白名单。 */
@Controller
public class FieldController {
    @Autowired private FieldTaskService service;
    @Autowired private com.bjfu.senzhi.service.identify.IndividualService individuals;
    @Autowired private com.bjfu.senzhi.service.FieldIntegration references;
    @Autowired private com.bjfu.senzhi.service.RoleService roles;
    @InitBinder public void dates(WebDataBinder binder){
        SimpleDateFormat format=new SimpleDateFormat("yyyy-MM-dd'T'HH:mm");format.setLenient(false);format.setTimeZone(TimeZone.getTimeZone("Asia/Shanghai"));
        binder.registerCustomEditor(Date.class,new CustomDateEditor(format,true));
    }
    @ModelAttribute public void common(HttpServletRequest r,Model model){
        if(r.getSession().getAttribute("m8Csrf")==null)r.getSession().setAttribute("m8Csrf",UUID.randomUUID().toString());
        model.addAttribute("csrf",r.getSession().getAttribute("m8Csrf"));
        model.addAttribute("statuses",StatusDict.options(StatusDict.TASK));
        model.addAttribute("pointTypes",StatusDict.options(StatusDict.POINT_TYPE));
        model.addAttribute("execTypes",StatusDict.options(StatusDict.EXEC_TYPE));
        model.addAttribute("priorities",StatusDict.options(StatusDict.PRIORITY));
        model.addAttribute("locations",StatusDict.options(StatusDict.LOCATION_SOURCE));
        model.addAttribute("resultSources",StatusDict.options(StatusDict.RESULT_SOURCE));
    }
    private Long actor(HttpServletRequest r){SysUser user=(SysUser)r.getAttribute("loginUser");if(user==null)throw new BizException(401,"登录已失效，请重新登录");return user.getId();}
    private Long writeActor(HttpServletRequest r){
        Object expected=r.getSession().getAttribute("m8Csrf");String got=r.getParameter("csrf");if(got==null)got=r.getHeader("X-CSRF-Token");
        if(expected==null||!expected.equals(got))throw new BizException(403,"表单已过期，请刷新后重试");return actor(r);
    }
    private Map<String,Object> filters(String keyword,String status,Long area,String type){Map<String,Object> f=new HashMap<>();f.put("keyword",keyword);f.put("status",status);f.put("workAreaId",area);f.put("execType",type);return f;}
    private void extraFilters(Map<String,Object> f,HttpServletRequest r){
        for(String key:Arrays.asList("projectId","surveySiteId","executorId","speciesId")){
            String s=r.getParameter(key);if(s!=null&&!s.isEmpty())try{long id=Long.parseLong(s);if(id<1)throw new NumberFormatException();f.put(key,id);}catch(NumberFormatException e){throw new BizException(422,"筛选ID须为正整数");}
        }
        for(String key:Arrays.asList("dateFrom","dateTo")){
            String s=r.getParameter(key);if(s!=null&&!s.isEmpty())try{SimpleDateFormat fmt=new SimpleDateFormat("yyyy-MM-dd");fmt.setLenient(false);if(!s.matches("\\d{4}-\\d{2}-\\d{2}"))throw new Exception();fmt.parse(s);f.put(key,s);}catch(Exception e){throw new BizException(422,"日期筛选格式应为yyyy-MM-dd");}
        }
        if(f.get("dateFrom")!=null&&f.get("dateTo")!=null&&f.get("dateFrom").toString().compareTo(f.get("dateTo").toString())>0)throw new BizException(422,"筛选开始日期不能晚于结束日期");
    }
    @GetMapping({"/field/tasks","/field/mobile"})
    public String list(@RequestParam(defaultValue="1") int pageNum,@RequestParam(defaultValue="10") int pageSize,
                       @RequestParam(required=false) String keyword,@RequestParam(required=false) String status,
                       @RequestParam(required=false) Long workAreaId,@RequestParam(required=false) String execType,Model m,HttpServletRequest r){
        Map<String,Object> f=filters(keyword,status,workAreaId,execType);extraFilters(f,r);Long u=actor(r);
        m.addAttribute("page",service.page(new PageQuery(pageNum,pageSize),f,u));m.addAttribute("filter",f);
        m.addAttribute("stats",service.statistics(f,u));m.addAttribute("statsTime",new Date());m.addAttribute("dependencies",service.dependencies());
        return r.getServletPath().endsWith("mobile")?"field/mobile":"field/list";
    }
    @GetMapping("/field/task") public String detail(@RequestParam(required=false) Long id,Model m,HttpServletRequest r){if(id==null)return "redirect:/field/tasks";Map<String,Integer> pages=new HashMap<>();for(String key:Arrays.asList("points","lines","observations","checks","flights","acceptances")){String value=r.getParameter(key+"PageNum");if(value!=null)try{pages.put(key,Integer.parseInt(value));}catch(NumberFormatException e){throw new BizException(422,"分页参数须为整数");}}m.addAllAttributes(service.pageDetail(id,pages,actor(r)));
        FieldTask t=service.get(id,actor(r));
        boolean manage=roles.hasFunc(actor(r),"TASK_MANAGE")&&(roles.hasRole(actor(r),"SUPER_ADMIN")||references.managedOrganizations(actor(r)).contains(t.getOrgId()));
        boolean execute=actor(r).equals(t.getExecutorId())&&roles.hasFunc(actor(r),"TASK_EXEC")&&references.mayExecute(actor(r),t.getOrgId(),t.getWorkAreaId());
        boolean collecting=execute&&Arrays.asList("EXECUTING","CORRECTING").contains(t.getStatus());
        m.addAttribute("canManage",manage);m.addAttribute("canExecute",execute);m.addAttribute("canCollect",collecting);
        m.addAttribute("canAccept",manage&&roles.hasFunc(actor(r),"ACCEPT")&&!actor(r).equals(t.getExecutorId()));
        m.addAttribute("canApproveException",manage&&!actor(r).equals(t.getExecutorId())&&Arrays.asList("EXECUTING","CORRECTING").contains(t.getStatus()));
        m.addAttribute("canEditPlan",(manage||actor(r).equals(t.getCreateBy()))&&"DRAFT".equals(t.getStatus()));
        if(manage&&t.getOrgId()!=null)m.addAttribute("workers",references.workers(t.getOrgId()));
        return "field/detail";}
    @GetMapping("/field/observations") public String observationList(@RequestParam(defaultValue="1") int pageNum,@RequestParam(defaultValue="10") int pageSize,@RequestParam(required=false) String keyword,Model m,HttpServletRequest r){
        m.addAttribute("page",service.observations(new PageQuery(pageNum,pageSize),keyword,actor(r)));m.addAttribute("keyword",keyword);return "field/observations";
    }
    @GetMapping("/field/task/edit") public String edit(@RequestParam(required=false) Long id,Model m,HttpServletRequest r){
        if(id!=null)m.addAttribute("task",service.get(id,actor(r)));else actor(r);m.addAttribute("speciesOptions",references.speciesOptions());return "field/edit";
    }
    @GetMapping("/field/api/draft-area") @ResponseBody
    public Result<String> draftArea(@RequestParam Long workAreaId, @RequestParam Long projectId, HttpServletRequest request) {
        Long user = actor(request);
        boolean admin = roles.hasRole(user, "SUPER_ADMIN");
        if (!roles.hasFunc(user, "TASK_MANAGE") || (!admin && !roles.hasRole(user, "ORG_MANAGER"))) {
            throw new BizException(403, "需要任务管理权限");
        }
        com.bjfu.senzhi.service.FieldIntegration.Area area = references.area(workAreaId, null, projectId, user);
        if (area == null || area.boundaryJson == null) {
            throw new BizException(422, "未找到该区域边界，请核对项目 ID 和区域 / 分区 ID");
        }
        if (!admin && !references.managedOrganizations(user).contains(area.orgId)) {
            throw new BizException(403, "不在本单位授权范围");
        }
        return Result.ok(area.boundaryJson);
    }
    @PostMapping("/field/task/revise") public RedirectView revise(@RequestParam Long id,@RequestParam String reason,HttpServletRequest r){return back(service.revise(id,reason,writeActor(r)));}
    @PostMapping("/field/task/save") public RedirectView save(@RequestParam(required=false) Long id,@ModelAttribute FieldTask input,HttpServletRequest r){return back(service.saveDraft(id,input,writeActor(r)));}
    @PostMapping("/field/task/action") public RedirectView action(@RequestParam Long id,@RequestParam String action,@RequestParam(required=false) Long executorId,
             @RequestParam(required=false) String reason,@RequestParam int version,HttpServletRequest r){service.action(id,action,executorId,reason,version,writeActor(r));return back(id);}
    @PostMapping("/field/point/save")
    public RedirectView point(@RequestParam Long taskId,@ModelAttribute TaskPlanPoint input,HttpServletRequest r){
        service.savePoint(taskId,input,writeActor(r));
        return redirect("/field/task?id="+taskId+"#task-points");
    }
    @PostMapping("/field/line/save")
    public RedirectView line(@RequestParam Long taskId,@ModelAttribute TaskPlanLine input,HttpServletRequest r){
        service.saveLine(taskId,input,writeActor(r));
        return redirect("/field/task?id="+taskId+"#task-lines");
    }
    @PostMapping("/field/plan/remove")
    public RedirectView remove(@RequestParam Long taskId,@RequestParam Long itemId,@RequestParam boolean line,HttpServletRequest r){
        service.removePlanItem(taskId,itemId,line,writeActor(r));
        return redirect("/field/task?id="+taskId+(line?"#task-lines":"#task-points"));
    }
    @PostMapping("/field/check")
    public RedirectView check(@RequestParam Long taskId,@ModelAttribute PointCheck input,HttpServletRequest r){
        service.check(taskId,input,writeActor(r));
        return redirect("/field/task?id="+taskId+"#task-checks");
    }
    @PostMapping("/field/check/approve") public RedirectView approve(@RequestParam Long taskId,@RequestParam Long checkId,@RequestParam String reason,HttpServletRequest r){
        service.get(taskId,actor(r));service.approveException(checkId,reason,writeActor(r));
        return redirect("/field/task?id="+taskId+"#task-checks");
    }
    @PostMapping("/field/flight") public RedirectView flight(@RequestParam Long taskId,@RequestParam(required=false) Long flightId,@RequestParam String action,
             @RequestParam(required=false) String flightNo,@RequestParam String notes,@RequestParam(required=false) String reason,HttpServletRequest r){
        service.flight(taskId,flightId,action,flightNo,notes,reason,writeActor(r));return back(taskId);
    }
    @GetMapping("/field/observation/edit") public String observation(@RequestParam(required=false) Long id,@RequestParam(required=false) Long taskId,@RequestParam(required=false) Long sourceId,@RequestParam(required=false) Long speciesId,@RequestParam(required=false) Long fileId,Model m,HttpServletRequest r){
        if(sourceId!=null){
            if(id!=null||taskId!=null)throw new BizException(422,"识别转存必须新建个人观察");
            Long original=references.identificationFile(sourceId,actor(r));
            if(!original.equals(fileId)||!references.speciesExists(speciesId))throw new BizException(422,"请确认有效物种和识别原文件");
            m.addAttribute("identifySourceId",sourceId);m.addAttribute("identifyFileId",original);m.addAttribute("confirmedSpeciesId",speciesId);
        }
        Observation current=id==null?null:service.getObservation(id,actor(r));
        if(current!=null){m.addAttribute("observation",current);taskId=current.getTaskId();}
        if(taskId!=null)m.addAllAttributes(service.detail(taskId,actor(r)));m.addAttribute("taskId",taskId);m.addAttribute("speciesOptions",references.speciesOptions());
        m.addAttribute("media",id==null?new com.bjfu.senzhi.service.FieldIntegration.Media():service.observationMedia(id,actor(r)));
        FieldTask t=taskId==null?null:service.get(taskId,actor(r));
        Long user=actor(r);
        boolean owner=current!=null&&user.equals(current.getUserId());
        boolean collecting=t!=null&&user.equals(t.getExecutorId())&&roles.hasFunc(user,"TASK_EXEC")
                &&references.mayExecute(user,t.getOrgId(),t.getWorkAreaId())
                &&Arrays.asList("EXECUTING","CORRECTING").contains(t.getStatus());
        boolean editable=(current==null||(owner&&Arrays.asList("DRAFT","CORRECTING").contains(current.getStatus())))
                &&(t==null||collecting);
        m.addAttribute("canEditObservation",editable);m.addAttribute("canSubmitObservation",editable&&current!=null);
        m.addAttribute("canUploadObservationMedia",owner&&(t==null||collecting)
                &&FieldRules.canAddObservationMedia(current.getStatus(),t!=null));
        m.addAttribute("canCreateIndividual",editable&&collecting);
        return "field/observation";
    }
    @PostMapping("/field/observation/save") public RedirectView saveObservation(@RequestParam(required=false) Long id,@ModelAttribute Observation input,
           @RequestParam(required=false,name="fileIds") List<Long> files,@RequestParam(required=false) Long fileId,HttpServletRequest r){
        if(fileId!=null){if(files!=null&&!files.isEmpty())throw new BizException(422,"fileId与fileIds不能同时提交");files=Collections.singletonList(fileId);}
        Long u=writeActor(r);if(id==null)id=service.createObservation(input,files,u);else service.editObservation(id,input,files,u);
        return redirect("/field/observation/edit?id="+id);
    }
    @PostMapping("/field/observation/submit") public RedirectView submitObservation(@RequestParam Long id,HttpServletRequest r){service.submitObservation(id,writeActor(r));return redirect("/field/observation/edit?id="+id);}
    @GetMapping("/field/api/task") @ResponseBody public Result<Map<String,Object>> data(@RequestParam Long id,HttpServletRequest r){return Result.ok(service.detail(id,actor(r)));}
    @PostMapping("/field/api/observation/media") @ResponseBody
    public Result<Long> upload(@RequestParam Long id,@RequestParam String filename,@RequestParam String mediaType,HttpServletRequest r)throws IOException{
        return Result.ok(service.uploadMedia(id,r.getInputStream(),r.getContentLengthLong(),filename,mediaType,writeActor(r)));
    }
    @PostMapping("/field/observation/unbind")
    public RedirectView unbind(@RequestParam Long id,@RequestParam Long fileId,HttpServletRequest r){service.unbindObservationFile(id,fileId,writeActor(r));return redirect("/field/observation/edit?id="+id);}
    @GetMapping("/field/api/individuals") @ResponseBody
    public Result<PageResult<com.bjfu.senzhi.dto.identify.IndividualView>> individuals(@RequestParam Long speciesId,@RequestParam(required=false) Long taskId,@RequestParam(defaultValue="1") int pageNum,HttpServletRequest r){
        Long actor=actor(r);FieldTask task=taskId==null?null:service.get(taskId,actor);
        return Result.ok(individuals.listForObservation(speciesId,task==null?null:task.getOrgId(),new PageQuery(pageNum,50)));
    }
    @PostMapping("/api/field/task/batchDelete") @ResponseBody
    public Result<DeleteResult> batch(@RequestParam("ids[]") List<Long> ids,HttpServletRequest r){
        final Long u=writeActor(r);validateBatch(ids);
        return Result.ok(com.bjfu.senzhi.util.BatchDeleteRunner.run(ids,id->{try{service.deleteOne(id,u);return null;}catch(BizException e){return e.getMessage();}catch(RuntimeException e){return "删除失败，请重试或联系管理员";}}));
    }
    @PostMapping("/api/field/observation/batchDelete") @ResponseBody
    public Result<DeleteResult> batchObservations(@RequestParam("ids[]") List<Long> ids,HttpServletRequest r){
        final Long u=writeActor(r);validateBatch(ids);
        return Result.ok(com.bjfu.senzhi.util.BatchDeleteRunner.run(ids,id->{try{service.deleteObservation(id,u);return null;}catch(BizException e){return e.getMessage();}catch(RuntimeException e){return "删除失败，请重试或联系管理员";}}));
    }
    private void validateBatch(List<Long> ids){if(ids==null||ids.isEmpty()||ids.size()>100||ids.contains(null))throw new BizException(422,"每次选择1~100条记录");}
    @GetMapping("/field/tasks/export")
    public void exportList(@RequestParam(required=false) String keyword,@RequestParam(required=false) String status,@RequestParam(required=false) Long workAreaId,
                          @RequestParam(required=false) String execType,HttpServletRequest r,HttpServletResponse response)throws IOException{
        Map<String,Object> f=filters(keyword,status,workAreaId,execType);extraFilters(f,r);List<FieldTask> tasks=service.exportTasks(f,actor(r));
        response.setCharacterEncoding("UTF-8");response.setContentType("text/csv;charset=UTF-8");response.setHeader("Content-Disposition","attachment; filename=field-tasks.csv");response.setHeader("Cache-Control","no-store");
        PrintWriter out=response.getWriter();out.write('\ufeff');row(out,"统计时间",new Date(),"统计口径","当前筛选，按任务ID计数，排除逻辑删除","总数",tasks.size());
        row(out,"ID","任务编号","名称","项目","作业区","分区","执行人","目标物种ID","方式","状态","计划版本","开始时间","结束时间");
        for(FieldTask t:tasks)row(out,t.getId(),t.getTaskNo(),t.getName(),t.getProjectId(),t.getWorkAreaId(),t.getSurveySiteId(),t.getExecutorId(),t.getSpeciesId(),StatusDict.label(StatusDict.EXEC_TYPE,t.getExecType()),t.getStatusLabel(),t.getPlanVersion(),t.getStartTime(),t.getEndTime());
    }
    @GetMapping("/field/task/export")
    public void export(@RequestParam Long id,HttpServletRequest r,HttpServletResponse response)throws IOException{
        Map<String,Object> d=service.detail(id,actor(r));FieldTask t=(FieldTask)d.get("task");
        response.setCharacterEncoding("UTF-8");response.setContentType("text/csv;charset=UTF-8");response.setHeader("Content-Disposition","attachment; filename=field-task-"+id+".csv");
        response.setHeader("Cache-Control","no-store");PrintWriter out=response.getWriter();out.write('\ufeff');
        row(out,"记录类型","ID","任务编号","版本","名称/说明","状态/结论","经度","纬度","坐标系","位置来源","精度米/意见","时间");
        row(out,"任务",id,t.getTaskNo(),t.getPlanVersion(),t.getName(),t.getStatusLabel(),"","","WGS84","",t.getSummary(),new Date());
        for(TaskPlanPoint p:(List<TaskPlanPoint>)d.get("points"))row(out,"计划点",p.getId(),t.getTaskNo(),p.getPlanVersion(),p.getName(),p.getStatusLabel(),p.getLongitude(),p.getLatitude(),"WGS84","计划设计",p.getArrivalRadius(),p.getCreateTime());
        for(TaskPlanLine l:(List<TaskPlanLine>)d.get("lines"))row(out,"计划样线",l.getId(),t.getTaskNo(),l.getPlanVersion(),l.getName(),"", "","","WGS84","计划设计",l.getCoordinatesJson(),l.getCreateTime());
        for(PointCheck c:(List<PointCheck>)d.get("checks"))row(out,"定位核验",c.getId(),t.getTaskNo(),c.getPlanVersion(),"点位#"+c.getPointId(),c.getStatusLabel(),c.getLongitude(),c.getLatitude(),c.getCoordinateSystem(),c.getLocationSource(),c.getAccuracy()+" / "+c.getReason()+" / 例外批准人:"+c.getApprovedBy()+" "+c.getApprovalReason(),c.getLocatedAt());
        for(Observation o:(List<Observation>)d.get("observations"))row(out,"观察",o.getId(),t.getTaskNo(),o.getPlanVersion(),o.getTentativeName()+" 数量:"+o.getQuantity(),o.getStatusLabel(),o.getLongitude(),o.getLatitude(),o.getCoordinateSystem(),o.getLocationSource(),o.getDescription(),o.getObservedAt());
        for(TaskFlightLog f:(List<TaskFlightLog>)d.get("flights"))row(out,"架次",f.getId(),t.getTaskNo(),f.getPlanVersion(),f.getFlightNo(),f.getStatusLabel(),"","","WGS84","",f.getNotes()+" / "+f.getExceptionReason(),f.getStartTime()+" ~ "+f.getEndTime());
        for(TaskAcceptance a:(List<TaskAcceptance>)d.get("acceptances"))row(out,"验收",a.getId(),t.getTaskNo(),a.getPlanVersion(),"审核人#"+a.getUserId(),a.getStatusLabel(),"","","","",a.getOpinion(),a.getCreateTime());
        com.bjfu.senzhi.service.FieldIntegration.Media media=(com.bjfu.senzhi.service.FieldIntegration.Media)d.get("media");
        if(media!=null&&media.available)for(Map<String,Object> item:media.items)row(out,"媒体样本",item.get("sampleId"),t.getTaskNo(),"", "原始文件#"+item.get("fileId"),item.get("mediaType"),"","","","",item.get("resultSource"),item.get("expertConclusion"));
        else row(out,"媒体样本","","","","媒体服务尚未接入，不能证明材料完整","","","","","","","");
        row(out,"计划快照",id,t.getTaskNo(),t.getPlanVersion(),t.getPlanSnapshot(),"","","","WGS84","","","所有发布版本");
    }
    private void row(PrintWriter out,Object... values){for(int i=0;i<values.length;i++){if(i>0)out.print(',');out.print(FieldRules.csv(values[i]));}out.print("\r\n");}
    private RedirectView back(Long id){return redirect("/field/task?id="+id);}
    private RedirectView redirect(String path){RedirectView view=new RedirectView(path,true);view.setExposeModelAttributes(false);return view;}
    @ExceptionHandler(BizException.class)
    public Object error(BizException e,HttpServletRequest r,HttpServletResponse response,Model m){
        response.setStatus(e.getCode());
        if(r.getServletPath().startsWith("/api/field/")||r.getServletPath().startsWith("/field/api/")){
            try{response.setContentType("application/json;charset=UTF-8");new com.fasterxml.jackson.databind.ObjectMapper().writeValue(response.getWriter(),Result.fail(e.getCode(),e.getMessage()));}catch(IOException ignored){}return null;
        }
        m.addAttribute("message",e.getMessage());m.addAttribute("code",e.getCode());return "field/error";
    }
    @ExceptionHandler({org.springframework.validation.BindException.class,org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class,org.springframework.web.bind.MissingServletRequestParameterException.class})
    public Object invalidInput(Exception e,HttpServletRequest r,HttpServletResponse response,Model m){return error(new BizException(422,"表单缺少必填项，或数字/时间格式不正确，请检查后重试"),r,response,m);}
}
