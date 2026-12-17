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
    // 定制本控制器的参数绑定器
    @InitBinder
    public void dates(WebDataBinder binder) {
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm");
        format.setLenient(false);
        format.setTimeZone(TimeZone.getTimeZone("Asia/Shanghai"));
        binder.registerCustomEditor(Date.class, new CustomDateEditor(format, true));
    }
    // 在本控制器每个handler前都跑一次，把数据放进Model
    // 只要请求落在这个类里的任意一个处理方法上，Spring就会先自动调用它一次，再调用真正的业务方法
    @ModelAttribute
    public void common(HttpServletRequest r, Model model) {
        if (r.getSession().getAttribute("m8Csrf") == null)
            r.getSession().setAttribute("m8Csrf", UUID.randomUUID().toString());
        model.addAttribute("csrf", r.getSession().getAttribute("m8Csrf"));
        model.addAttribute("statuses", StatusDict.options(StatusDict.TASK));
        model.addAttribute("pointTypes", StatusDict.options(StatusDict.POINT_TYPE));
        model.addAttribute("execTypes", StatusDict.options(StatusDict.EXEC_TYPE));
        model.addAttribute("priorities", StatusDict.options(StatusDict.PRIORITY));
        model.addAttribute("locations", StatusDict.options(StatusDict.LOCATION_SOURCE));
        model.addAttribute("resultSources", StatusDict.options(StatusDict.RESULT_SOURCE));
    }
    // 取用户
    private Long actor(HttpServletRequest r) {
        SysUser user = (SysUser) r.getAttribute("loginUser");
        if (user == null) throw new BizException(401, "登录已失效，请重新登录");
        return user.getId();
    }
    // 校验令牌
    private Long writeActor(HttpServletRequest r) {
        Object expected = r.getSession().getAttribute("m8Csrf");
        String got = r.getParameter("csrf");
        if (got == null) got = r.getHeader("X-CSRF-Token");
        if (expected == null || !expected.equals(got)) throw new BizException(403, "表单已过期，请刷新后重试");
        return actor(r);
    }

    private Map<String, Object> filters(String keyword, String status, Long area, String type) {
        Map<String, Object> f = new HashMap<>();
        f.put("keyword", keyword);
        f.put("status", status);
        f.put("workAreaId", area);
        f.put("execType", type);
        return f;
    }

    private void extraFilters(Map<String, Object> f, HttpServletRequest r) {
        for (String key : Arrays.asList("projectId", "surveySiteId", "executorId", "speciesId")) {
            String s = r.getParameter(key);
            if (s != null && !s.isEmpty())
                try {
                    long id = Long.parseLong(s);
                    if (id < 1) throw new NumberFormatException();
                    f.put(key, id);
                } catch (NumberFormatException e) {
                    throw new BizException(422, "筛选ID须为正整数");
                }
        }
        for (String key : Arrays.asList("dateFrom", "dateTo")) {
            String s = r.getParameter(key);
            if (s != null && !s.isEmpty())
                try {
                    SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd");
                    fmt.setLenient(false);
                    if (!s.matches("\\d{4}-\\d{2}-\\d{2}")) throw new Exception();
                    fmt.parse(s);
                    f.put(key, s);
                } catch (Exception e) {
                    throw new BizException(422, "日期筛选格式应为yyyy-MM-dd");
                }
        }
        if (f.get("dateFrom") != null
                && f.get("dateTo") != null
                && f.get("dateFrom").toString().compareTo(f.get("dateTo").toString()) > 0)
            throw new BizException(422, "筛选开始日期不能晚于结束日期");
    }

    @GetMapping({"/field/tasks", "/field/mobile"})
    public String list(
            @RequestParam(name = "pageNum", defaultValue = "1") int pageNum,
            @RequestParam(name = "pageSize", defaultValue = "10") int pageSize,
            @RequestParam(name = "keyword", required = false) String keyword,
            @RequestParam(name = "status", required = false) String status,
            @RequestParam(name = "workAreaId", required = false) Long workAreaId,
            @RequestParam(name = "execType", required = false) String execType,
            Model m,
            HttpServletRequest r) {
        Map<String, Object> f = filters(keyword, status, workAreaId, execType);
        extraFilters(f, r);
        Long u = actor(r);
        //查询当前用户有权看到的任务
        m.addAttribute("page", service.page(new PageQuery(pageNum, pageSize), f, u));
        m.addAttribute("filter", f);
        //状态统计也使用相同的数据范围
        m.addAttribute("stats", service.statistics(f, u));
        m.addAttribute("statsTime", new Date());
        m.addAttribute("dependencies", service.dependencies());
        //手机端与桌面端使用不同的JSP，但查询逻辑相同
        return r.getServletPath().endsWith("mobile") ? "field/mobile" : "field/list";
    }

    @GetMapping("/field/task")
    public String detail(@RequestParam(name = "id", required = false) Long id, Model m, HttpServletRequest r) {
        //点击“查看”后，跳转到这里。没有id就返回列表
    	if (id == null) return "redirect:/field/tasks";
        Map<String, Integer> pages = new HashMap<>();
        for (String key :
                Arrays.asList(
                        "points", "lines", "observations", "checks", "flights", "acceptances")) {
            //收集各面板的分页参数
        	String value = r.getParameter(key + "PageNum");
            if (value != null)
                try {
                    pages.put(key, Integer.parseInt(value));
                } catch (NumberFormatException e) {
                    throw new BizException(422, "分页参数须为整数");
                }
        }
        //查询任务、计划点、样线、观察、定位、架次、验收历史等
        m.addAllAttributes(service.pageDetail(id, pages, actor(r)));
        //再单独读取一次任务 用来计算操作权限
        FieldTask t = service.get(id, actor(r));
        boolean manage =
                roles.hasFunc(actor(r), "TASK_MANAGE")
                        && (roles.hasRole(actor(r), "SUPER_ADMIN")
                                || references
                                        .managedOrganizations(actor(r))
                                        .contains(t.getOrgId()));
        boolean execute =
                actor(r).equals(t.getExecutorId())
                        && roles.hasFunc(actor(r), "TASK_EXEC")
                        && references.mayExecute(actor(r), t.getOrgId(), t.getWorkAreaId());
        boolean collecting =
                execute && Arrays.asList("EXECUTING", "CORRECTING").contains(t.getStatus());
        m.addAttribute("canManage", manage);
        m.addAttribute("canExecute", execute);
        m.addAttribute("canCollect", collecting);
        m.addAttribute(
                "canAccept",
                manage && roles.hasFunc(actor(r), "ACCEPT") && !actor(r).equals(t.getExecutorId()));
        m.addAttribute(
                "canApproveException",
                manage
                        && !actor(r).equals(t.getExecutorId())
                        && Arrays.asList("EXECUTING", "CORRECTING").contains(t.getStatus()));
        m.addAttribute(
                "canEditPlan",
                (manage || actor(r).equals(t.getCreateBy())) && "DRAFT".equals(t.getStatus()));
        if (manage && t.getOrgId() != null)
            m.addAttribute("workers", references.workers(t.getOrgId()));
        return "field/detail";
    }

    @GetMapping("/field/observations")
    public String observationList(
            @RequestParam(name = "pageNum", defaultValue = "1") int pageNum,
            @RequestParam(name = "pageSize", defaultValue = "10") int pageSize,
            @RequestParam(name = "keyword", required = false) String keyword,
            Model m,
            HttpServletRequest r) {
        m.addAttribute(
                "page", service.observations(new PageQuery(pageNum, pageSize), keyword, actor(r)));
        m.addAttribute("keyword", keyword);
        return "field/observations";
    }

    @GetMapping("/field/task/edit")
    public String edit(@RequestParam(name = "id", required = false) Long id, Model m, HttpServletRequest r) {
        Long user = actor(r);
        boolean all = roles.hasRole(user, "SUPER_ADMIN");
        if (!roles.hasFunc(user, "TASK_MANAGE") || (!all && !roles.hasRole(user, "ORG_MANAGER"))) {
            throw new BizException(403, "需要任务管理权限");
        }
        if (id != null) m.addAttribute("task", service.get(id, user));

        m.addAttribute("speciesOptions", references.speciesOptions());
        m.addAttribute("projectOptions", references.projectOptions(user, all));
        m.addAttribute("areaOptions", references.areaOptions(null, user, all));
        m.addAttribute("siteOptions", references.siteOptions(user, all));
        return "field/edit";
    }

    @GetMapping("/field/api/draft-area")
    @ResponseBody
    public Result<String> draftArea(
            @RequestParam("workAreaId") Long workAreaId,
            @RequestParam("projectId") Long projectId,
            HttpServletRequest request) {
        Long user = actor(request);
        boolean admin = roles.hasRole(user, "SUPER_ADMIN");
        //只有任务管理人员才能查看区域边界
        if (!roles.hasFunc(user, "TASK_MANAGE")
                || (!admin && !roles.hasRole(user, "ORG_MANAGER"))) {
            throw new BizException(403, "需要任务管理权限");
        }
        //多表关联查出区域，内部校验项目归属、样点归属
        //.area对区域做实际变换
        com.bjfu.senzhi.service.FieldIntegration.Area area =
                references.area(workAreaId, null, projectId, user);
        if (area == null || area.boundaryJson == null) {
            throw new BizException(422, "未找到该区域边界，请核对项目 ID 和区域 / 分区 ID");
        }
        if (!admin && !references.managedOrganizations(user).contains(area.orgId)) {
            throw new BizException(403, "不在本单位授权范围");
        }
        //返回坐标环JSON
        return Result.ok(area.boundaryJson);
    }

    @PostMapping("/field/task/revise")
    public RedirectView revise(
            @RequestParam("id") Long id, @RequestParam("reason") String reason, HttpServletRequest r) {
        return back(service.revise(id, reason, writeActor(r)));
    }

    @PostMapping("/field/task/save")
    public RedirectView save(
            @RequestParam(name = "id", required = false) Long id,
            @ModelAttribute FieldTask input,
            HttpServletRequest r) {
        return back(service.saveDraft(id, input, writeActor(r)));
    }

    @PostMapping("/field/task/action")
    public RedirectView action(
            @RequestParam("id") Long id,
            @RequestParam("action") String action,
            @RequestParam(name = "executorId", required = false) Long executorId,
            @RequestParam(name = "reason", required = false) String reason,
            @RequestParam("version") int version,
            HttpServletRequest r) {
        service.action(id, action, executorId, reason, version, writeActor(r));
        return back(id);
    }

    @PostMapping("/field/point/save")
    public RedirectView point(
            @RequestParam("taskId") Long taskId, @ModelAttribute TaskPlanPoint input, HttpServletRequest r) {
        service.savePoint(taskId, input, writeActor(r));
        return redirect("/field/task?id=" + taskId + "#task-points");
    }

    @PostMapping("/field/line/save")
    public RedirectView line(
            @RequestParam("taskId") Long taskId, @ModelAttribute TaskPlanLine input, HttpServletRequest r) {
        service.saveLine(taskId, input, writeActor(r));
        return redirect("/field/task?id=" + taskId + "#task-lines");
    }

    @PostMapping("/field/plan/remove")
    public RedirectView remove(
            @RequestParam("taskId") Long taskId,
            @RequestParam("itemId") Long itemId,
            @RequestParam("line") boolean line,
            HttpServletRequest r) {
        service.removePlanItem(taskId, itemId, line, writeActor(r));
        return redirect("/field/task?id=" + taskId + (line ? "#task-lines" : "#task-points"));
    }

    @PostMapping("/field/check")
    public RedirectView check(
            @RequestParam("taskId") Long taskId, @ModelAttribute PointCheck input, HttpServletRequest r) {
        service.check(taskId, input, writeActor(r));
        //回到任务详情，并定位到现场核验区域
        return redirect("/field/task?id=" + taskId + "#task-checks");
    }

    @PostMapping("/field/check/approve")
    public RedirectView approve(
            @RequestParam("taskId") Long taskId,
            @RequestParam("checkId") Long checkId,
            @RequestParam("reason") String reason,
            HttpServletRequest r) {
        service.get(taskId, actor(r));
        service.approveException(checkId, reason, writeActor(r));
        return redirect("/field/task?id=" + taskId + "#task-checks");
    }

    @PostMapping("/field/flight")
    public RedirectView flight(
            @RequestParam("taskId") Long taskId,
            //新建架次为空：开始、完成、中止时传架次ID
            @RequestParam(name = "flightId", required = false) Long flightId,
            @RequestParam("action") String action,
            @RequestParam(name = "flightNo", required = false) String flightNo,
            @RequestParam("notes") String notes,
            @RequestParam(name = "reason", required = false) String reason,
            HttpServletRequest r) {
        service.flight(taskId, flightId, action, flightNo, notes, reason, writeActor(r));
        return back(taskId);
    }

    @GetMapping("/field/observation/edit")
    public String observation(
            @RequestParam(name = "id", required = false) Long id,		//编辑已有观察时传
            @RequestParam(name = "taskId", required = false) Long taskId,
            @RequestParam(name = "sourceId", required = false) Long sourceId,	//识别结果转存
            @RequestParam(name = "speciesId", required = false) Long speciesId,
            @RequestParam(name = "fileId", required = false) Long fileId,
            Model m,
            HttpServletRequest r) {
    	//识别转存分支
        if (sourceId != null) {
            if (id != null || taskId != null) throw new BizException(422, "识别转存必须新建个人观察");
            //不信任URL里的fieldID：拿sourceID会士居库复算真实原图ID
            Long original = references.identificationFile(sourceId, actor(r));
            if (!original.equals(fileId) || !references.speciesExists(speciesId))
                throw new BizException(422, "请确认有效物种和识别原文件");
            m.addAttribute("identifySourceId", sourceId);
            m.addAttribute("identifyFileId", original);
            m.addAttribute("confirmedSpeciesId", speciesId);
        }
        Observation current = id == null ? null : service.getObservation(id, actor(r));
        if (current != null) {
        	//JSP用它回填所有输入框
            m.addAttribute("observation", current);
            //以数据库为准，覆盖URL传的taskID
            taskId = current.getTaskId();
        }
        //service.detail()：一次性拿到task、points、lines、checks、flights、observations
        //页面的“关联计划点/关联架次”下拉就是这里来的，同时detail内部会做readable权限校验
        if (taskId != null) m.addAllAttributes(service.detail(taskId, actor(r)));
        m.addAttribute("taskId", taskId);
        m.addAttribute("speciesOptions", references.speciesOptions());
        //附件区数据
        //新建/转存时给一个空媒体对象，避免JSP里面<c:forEach items="${media.item}">因null而报错
        //编辑时查这条观察已挂的附件
        m.addAttribute(
                "media",
                id == null
                        ? new com.bjfu.senzhi.service.FieldIntegration.Media()
                        : service.observationMedia(id, actor(r)));
        FieldTask t = taskId == null ? null : service.get(taskId, actor(r));
        Long user = actor(r);
        //这条观察是不是我的
        boolean owner = current != null && user.equals(current.getUserId());
        //任务内的采集是否成立
        boolean collecting =
                t != null
                        && user.equals(t.getExecutorId())
                        && roles.hasFunc(user, "TASK_EXEC")
                        && references.mayExecute(user, t.getOrgId(), t.getWorkAreaId())
                        && Arrays.asList("EXECUTING", "CORRECTING").contains(t.getStatus());
        //能否编辑/保存：
        //前半段：要么是新建，要么是本人且状态为DRAFT/CORRECTING
        //后半段：没有任务上下文（个人观察/转存）放行；有任务则必须仍在采集中
        boolean editable =
                (current == null
                                || (owner
                                        && Arrays.asList("DRAFT", "CORRECTING")
                                                .contains(current.getStatus())))
                        && (t == null || collecting);
        m.addAttribute("canEditObservation", editable);
        m.addAttribute("canSubmitObservation", editable && current != null);
        //能否上传附件：DRAFT/CORRECTING/SUBMITTING
        m.addAttribute(
                "canUploadObservationMedia",
                owner
                        && (t == null || collecting)
                        && FieldRules.canAddObservationMedia(current.getStatus(), t != null));
        //只有在任务采集时才允许新建个体
        m.addAttribute("canCreateIndividual", editable && collecting);
        //新建或编辑后回到观察编辑页，继续上传附件或提交观察
        return "field/observation";
    }

    @PostMapping("/field/observation/save")
    public RedirectView saveObservation(
            @RequestParam(name = "id", required = false) Long id,
            //表单字段绑定成Observation
            @ModelAttribute Observation input,
            //可关联已经上传的文件
            @RequestParam(required = false, name = "fileIds") List<Long> files,
           //识别转存时所用的单文件参数
            @RequestParam(name = "fileId", required = false) Long fileId,
            HttpServletRequest r) {
        if (fileId != null) {
            if (files != null && !files.isEmpty())
                throw new BizException(422, "fileId与fileIds不能同时提交");
            //把单个文件归一化为文件ID列表
            //service的方法签名只收List
            files = Collections.singletonList(fileId);
        }
        //CSRF校验当前用户
        Long u = writeActor(r);
        //没有id，则新建；有id：编辑已有观察
        if (id == null) id = service.createObservation(input, files, u);
        else service.editObservation(id, input, files, u);
        return redirect("/field/observation/edit?id=" + id);
    }

    @PostMapping("/field/observation/submit")
    public RedirectView submitObservation(@RequestParam("id") Long id, HttpServletRequest r) {
        service.submitObservation(id, writeActor(r));
        return redirect("/field/observation/edit?id=" + id);
    }

    @GetMapping("/field/api/task")
    @ResponseBody
    public Result<Map<String, Object>> data(@RequestParam("id") Long id, HttpServletRequest r) {
        return Result.ok(service.detail(id, actor(r)));
    }

    @PostMapping("/field/api/observation/media")
    @ResponseBody
    public Result<Long> upload(
            @RequestParam("id") Long id,
            @RequestParam("filename") String filename,
            @RequestParam("mediaType") String mediaType,
            HttpServletRequest r)
            throws IOException {
        return Result.ok(
                service.uploadMedia(
                        id,
                        r.getInputStream(),		//文件原始字节
                        r.getContentLengthLong(),	//文件大小
                        filename,
                        mediaType,
                        writeActor(r)));
    }

    @PostMapping("/field/observation/unbind")
    public RedirectView unbind(
            @RequestParam("id") Long id, @RequestParam("fileId") Long fileId, HttpServletRequest r) {
        service.unbindObservationFile(id, fileId, writeActor(r));
        return redirect("/field/observation/edit?id=" + id);
    }

    @GetMapping("/field/api/individuals")
    @ResponseBody
    public Result<PageResult<com.bjfu.senzhi.dto.identify.IndividualView>> individuals(
            @RequestParam("speciesId") Long speciesId,
            @RequestParam(name = "taskId", required = false) Long taskId,
            @RequestParam(name = "pageNum", defaultValue = "1") int pageNum,
            HttpServletRequest r) {
        Long actor = actor(r);
        FieldTask task = taskId == null ? null : service.get(taskId, actor);
        return Result.ok(
                individuals.listForObservation(
                        speciesId,
                        task == null ? null : task.getOrgId(),
                        new PageQuery(pageNum, 50)));
    }

    @PostMapping("/api/field/task/batchDelete")
    @ResponseBody
    public Result<DeleteResult> batch(@RequestParam("ids[]") List<Long> ids, HttpServletRequest r) {
        final Long u = writeActor(r);
        validateBatch(ids);
        return Result.ok(
                com.bjfu.senzhi.util.BatchDeleteRunner.run(
                        ids,
                        id -> {
                            try {
                                service.deleteOne(id, u);
                                return null;
                            } catch (BizException e) {
                                return e.getMessage();
                            } catch (RuntimeException e) {
                                return "删除失败，请重试或联系管理员";
                            }
                        }));
    }

    @PostMapping("/api/field/observation/batchDelete")
    @ResponseBody
    public Result<DeleteResult> batchObservations(
            @RequestParam("ids[]") List<Long> ids, HttpServletRequest r) {
        final Long u = writeActor(r);
        validateBatch(ids);
        return Result.ok(
                com.bjfu.senzhi.util.BatchDeleteRunner.run(
                        ids,
                        id -> {
                            try {
                                service.deleteObservation(id, u);
                                return null;
                            } catch (BizException e) {
                                return e.getMessage();
                            } catch (RuntimeException e) {
                                return "删除失败，请重试或联系管理员";
                            }
                        }));
    }

    private void validateBatch(List<Long> ids) {
        if (ids == null || ids.isEmpty() || ids.size() > 100 || ids.contains(null))
            throw new BizException(422, "每次选择1~100条记录");
    }

    @GetMapping("/field/tasks/export")
    public void exportList(
            @RequestParam(name = "keyword", required = false) String keyword,
            @RequestParam(name = "status", required = false) String status,
            @RequestParam(name = "workAreaId", required = false) Long workAreaId,
            @RequestParam(name = "execType", required = false) String execType,
            HttpServletRequest r,
            HttpServletResponse response)
            throws IOException {
        Map<String, Object> f = filters(keyword, status, workAreaId, execType);
        extraFilters(f, r);
        List<FieldTask> tasks = service.exportTasks(f, actor(r));
        response.setCharacterEncoding("UTF-8");
        response.setContentType("text/csv;charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=field-tasks.csv");
        response.setHeader("Cache-Control", "no-store");
        PrintWriter out = response.getWriter();
        out.write('\ufeff');
        row(out, "统计时间", new Date(), "统计口径", "当前筛选，按任务ID计数，排除逻辑删除", "总数", tasks.size());
        row(
                out, "ID", "任务编号", "名称", "项目", "作业区", "分区", "执行人", "目标物种ID", "方式", "状态", "计划版本",
                "开始时间", "结束时间");
        for (FieldTask t : tasks)
            row(
                    out,
                    t.getId(),
                    t.getTaskNo(),
                    t.getName(),
                    t.getProjectId(),
                    t.getWorkAreaId(),
                    t.getSurveySiteId(),
                    t.getExecutorId(),
                    t.getSpeciesId(),
                    StatusDict.label(StatusDict.EXEC_TYPE, t.getExecType()),
                    t.getStatusLabel(),
                    t.getPlanVersion(),
                    t.getStartTime(),
                    t.getEndTime());
    }

    @GetMapping("/field/task/export")
    public void export(@RequestParam("id") Long id, HttpServletRequest r, HttpServletResponse response)
            throws IOException {
        Map<String, Object> d = service.detail(id, actor(r));
        FieldTask t = (FieldTask) d.get("task");
        response.setCharacterEncoding("UTF-8");
        response.setContentType("text/csv;charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=field-task-" + id + ".csv");
        response.setHeader("Cache-Control", "no-store");
        PrintWriter out = response.getWriter();
        out.write('\ufeff');
        row(
                out, "记录类型", "ID", "任务编号", "版本", "名称/说明", "状态/结论", "经度", "纬度", "坐标系", "位置来源",
                "精度米/意见", "时间");
        row(
                out,
                "任务",
                id,
                t.getTaskNo(),
                t.getPlanVersion(),
                t.getName(),
                t.getStatusLabel(),
                "",
                "",
                "WGS84",
                "",
                t.getSummary(),
                new Date());
        for (TaskPlanPoint p : (List<TaskPlanPoint>) d.get("points"))
            row(
                    out,
                    "计划点",
                    p.getId(),
                    t.getTaskNo(),
                    p.getPlanVersion(),
                    p.getName(),
                    p.getStatusLabel(),
                    p.getLongitude(),
                    p.getLatitude(),
                    "WGS84",
                    "计划设计",
                    p.getArrivalRadius(),
                    p.getCreateTime());
        for (TaskPlanLine l : (List<TaskPlanLine>) d.get("lines"))
            row(
                    out,
                    "计划样线",
                    l.getId(),
                    t.getTaskNo(),
                    l.getPlanVersion(),
                    l.getName(),
                    "",
                    "",
                    "",
                    "WGS84",
                    "计划设计",
                    l.getCoordinatesJson(),
                    l.getCreateTime());
        for (PointCheck c : (List<PointCheck>) d.get("checks"))
            row(
                    out,
                    "定位核验",
                    c.getId(),
                    t.getTaskNo(),
                    c.getPlanVersion(),
                    "点位#" + c.getPointId(),
                    c.getStatusLabel(),
                    c.getLongitude(),
                    c.getLatitude(),
                    c.getCoordinateSystem(),
                    c.getLocationSource(),
                    c.getAccuracy()
                            + " / "
                            + c.getReason()
                            + " / 例外批准人:"
                            + c.getApprovedBy()
                            + " "
                            + c.getApprovalReason(),
                    c.getLocatedAt());
        for (Observation o : (List<Observation>) d.get("observations"))
            row(
                    out,
                    "观察",
                    o.getId(),
                    t.getTaskNo(),
                    o.getPlanVersion(),
                    o.getTentativeName() + " 数量:" + o.getQuantity(),
                    o.getStatusLabel(),
                    o.getLongitude(),
                    o.getLatitude(),
                    o.getCoordinateSystem(),
                    o.getLocationSource(),
                    o.getDescription(),
                    o.getObservedAt());
        for (TaskFlightLog f : (List<TaskFlightLog>) d.get("flights"))
            row(
                    out,
                    "架次",
                    f.getId(),
                    t.getTaskNo(),
                    f.getPlanVersion(),
                    f.getFlightNo(),
                    f.getStatusLabel(),
                    "",
                    "",
                    "WGS84",
                    "",
                    f.getNotes() + " / " + f.getExceptionReason(),
                    f.getStartTime() + " ~ " + f.getEndTime());
        for (TaskAcceptance a : (List<TaskAcceptance>) d.get("acceptances"))
            row(
                    out,
                    "验收",
                    a.getId(),
                    t.getTaskNo(),
                    a.getPlanVersion(),
                    "审核人#" + a.getUserId(),
                    a.getStatusLabel(),
                    "",
                    "",
                    "",
                    "",
                    a.getOpinion(),
                    a.getCreateTime());
        com.bjfu.senzhi.service.FieldIntegration.Media media =
                (com.bjfu.senzhi.service.FieldIntegration.Media) d.get("media");
        if (media != null && media.available)
            for (Map<String, Object> item : media.items)
                row(
                        out,
                        "媒体样本",
                        item.get("sampleId"),
                        t.getTaskNo(),
                        "",
                        "原始文件#" + item.get("fileId"),
                        item.get("mediaType"),
                        "",
                        "",
                        "",
                        "",
                        item.get("resultSource"),
                        item.get("expertConclusion"));
        else row(out, "媒体样本", "", "", "", "媒体服务尚未接入，不能证明材料完整", "", "", "", "", "", "", "");
        row(
                out,
                "计划快照",
                id,
                t.getTaskNo(),
                t.getPlanVersion(),
                t.getPlanSnapshot(),
                "",
                "",
                "",
                "WGS84",
                "",
                "",
                "所有发布版本");
    }

    private void row(PrintWriter out, Object... values) {
        for (int i = 0; i < values.length; i++) {
            if (i > 0) out.print(',');
            out.print(FieldRules.csv(values[i]));
        }
        out.print("\r\n");
    }

    private RedirectView back(Long id) {
        return redirect("/field/task?id=" + id);
    }

    private RedirectView redirect(String path) {
        RedirectView view = new RedirectView(path, true);
        view.setExposeModelAttributes(false);
        return view;
    }
    // 控制器级异常处理，只捕获本控制器抛出的BizException
    @ExceptionHandler(BizException.class)
    public Object error(
            BizException e, HttpServletRequest r, HttpServletResponse response, Model m) {
        // 把业务码写进HTTP状态行，前端和监控都能识别
        response.setStatus(e.getCode());
        if (r.getServletPath().startsWith("/api/field/")
                || r.getServletPath().startsWith("/field/api/")) {
            try {
                response.setContentType("application/json;charset=UTF-8");
                new com.fasterxml.jackson.databind.ObjectMapper()
                        .writeValue(response.getWriter(), Result.fail(e.getCode(), e.getMessage()));
            } catch (IOException ignored) {
            }
            return null;
        }
        m.addAttribute("message", e.getMessage());
        m.addAttribute("code", e.getCode());
        return "field/error";
    }

    @ExceptionHandler({
        org.springframework.validation.BindException.class,
        org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class,
        org.springframework.web.bind.MissingServletRequestParameterException.class
    })
    public Object invalidInput(
            Exception e, HttpServletRequest r, HttpServletResponse response, Model m) {
        return error(new BizException(422, "表单缺少必填项，或数字/时间格式不正确，请检查后重试"), r, response, m);
    }
}
