package com.bjfu.senzhi.service.impl;

import com.bjfu.senzhi.dto.*;
import com.bjfu.senzhi.entity.*;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.FieldMapper;
import com.bjfu.senzhi.service.*;
import com.bjfu.senzhi.util.StatusDict;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.*;
import java.util.*;

/** 所有子表写操作先锁父任务，避免并发发布/采集/验收产生不一致。 */
@Service
public class FieldTaskServiceImpl implements FieldTaskService {
    @Autowired private FieldMapper db;
    @Autowired private ObjectProvider<RoleService> roles;
    @Autowired private ObjectProvider<BizHistoryService> histories;
    @Autowired private ObjectProvider<NotifyService> notices;
    @Autowired private ObjectProvider<FieldIntegration> integrations;
    @Autowired private com.bjfu.senzhi.service.identify.IndividualService individuals;

    @Autowired(required = false)
    private com.bjfu.senzhi.service.identify.IdentifyFileService files;

    private final ObjectMapper json = new ObjectMapper();

    private static void need(boolean ok, int code, String message) {
        if (!ok) throw new BizException(code, message);
    }

    private static String text(String s, int max, String label) {
        need(
                s != null && !s.trim().isEmpty() && s.trim().length() <= max,
                422,
                label + "必填且不超过" + max + "字");
        return s.trim();
    }

    private static String optional(String s, int max, String label) {
        return s == null || s.trim().isEmpty() ? null : text(s, max, label);
    }

    private static void login(Long u) {
        need(u != null && u > 0, 401, "请先登录");
    }

    private FieldIntegration integration() {
        FieldIntegration i = integrations.getIfAvailable();
        need(i != null, 409, "区域/成员/媒体适配尚未接入，不能跳过校验");
        return i;
    }

    private boolean superuser(Long u) {
        RoleService r = roles.getIfAvailable();
        return r != null && r.hasRole(u, "SUPER_ADMIN");
    }

    private List<Long> orgs(Long u) {
        RoleService r = roles.getIfAvailable();
        FieldIntegration i = integrations.getIfAvailable();
        return r != null && i != null && r.hasRole(u, "ORG_MANAGER")
                ? i.managedOrganizations(u)
                : Collections.<Long>emptyList();
    }

    private void manager(FieldTask t, Long u) {
        login(u);
        RoleService r = roles.getIfAvailable();
        need(r != null, 409, "RoleService尚未接入，正式业务暂不可用");
        need(
                r.hasFunc(u, "TASK_MANAGE") && (superuser(u) || r.hasRole(u, "ORG_MANAGER")),
                403,
                "需要任务管理权限");
        FieldIntegration.Area a =
                integration().area(t.getWorkAreaId(), t.getSurveySiteId(), t.getProjectId(), u);
        need(a != null && (superuser(u) || orgs(u).contains(a.orgId)), 403, "不在本单位授权范围");
        if (t.getOrgId() != null) need(t.getOrgId().equals(a.orgId), 409, "区域单位发生变化，请联系管理者核对历史任务");
    }

    private void executor(FieldTask t, Long u) {
        login(u);
        need(u.equals(t.getExecutorId()), 403, "仅任务执行人可操作");
        RoleService r = roles.getIfAvailable();
        need(
                r != null && r.hasRole(u, "FIELD_WORKER") && r.hasFunc(u, "TASK_EXEC"),
                403,
                "需要作业执行权限");
        need(integration().mayExecute(u, t.getOrgId(), t.getWorkAreaId()), 403, "执行人已不在授权单位或区域");
    }

    private FieldTask task(Long id, boolean lock) {
        FieldTask t = lock ? db.lockTask(id) : db.getFieldTask(id);
        need(t != null, 404, "任务不存在或已删除");
        return t;
    }
    //用户有没有权力看这项任务
    private void readable(FieldTask t, Long u) {
        login(u);
        boolean ownDraft = "DRAFT".equals(t.getStatus()) && u.equals(t.getCreateBy());
        boolean assigned =
                u.equals(t.getExecutorId())
                        && roles.getIfAvailable() != null
                        && roles.getIfAvailable().hasRole(u, "FIELD_WORKER")
                        && integrations.getIfAvailable() != null
                        && integration().mayExecute(u, t.getOrgId(), t.getWorkAreaId());
        need(
                superuser(u) || ownDraft || assigned || orgs(u).contains(t.getOrgId()),
                403,
                "无权查看该任务或授权已撤销");
    }

    private void editable(FieldTask t, Long u) {
        login(u);
        need("DRAFT".equals(t.getStatus()), 409, "已发布的计划不可修改；执行前可重开计划生成新版本");
        if (!u.equals(t.getCreateBy())) manager(t, u);
    }

    private void executing(FieldTask t, Long u) {
    	//先确定当前登录人就是任务执行人，并具备角色、功能、区域授权
        executor(t, u);
        //确认当前任务允许采集
        need(
                Arrays.asList("EXECUTING", "CORRECTING").contains(t.getStatus()),
                409,
                "仅进行中/需补正任务可采集");
    }

    private void record(
            String type, Long id, String before, String after, String identity, String reason) {
        BizHistoryService h = histories.getIfAvailable();
        need(h != null, 409, "BizHistoryService尚未接入，状态变更已拒绝");
        h.record(type, id, before, after, identity, reason);
    }

    private void draftRecord(String type, Long id) {
        // 首轮竖切允许缺少公共服务；只保存草稿，正式流转必须有同事务历史服务。
        BizHistoryService h = histories.getIfAvailable();
        if (h != null) h.record(type, id, null, "DRAFT");
    }

    private String encode(Object value) {
        try {
            return json.writeValueAsString(value);
        } catch (Exception e) {
            throw new BizException(422, "数据无法序列化");
        }
    }

    public Map<String, Object> dependencies() {
        Map<String, Object> d = new LinkedHashMap<>();
        d.put("roles", roles.getIfAvailable() != null);
        d.put("history", histories.getIfAvailable() != null);
        d.put("areaMedia", integrations.getIfAvailable() != null);
        d.put("notification", notices.getIfAvailable() != null);
        return d;
    }

    public PageResult<Observation> observations(PageQuery q, Long u) {
        return observations(q, null, u);
    }

    public PageResult<Observation> observations(PageQuery q, String keyword, Long u) {
        keyword = optional(keyword, 120, "关键词");
        login(u);
        long total = db.countObservations(u, keyword);
        q.setPageNum(
                Math.min(
                        q.getPageNum(),
                        Math.max(1, (int) Math.ceil(total / (double) q.getPageSize()))));
        return PageResult.of(
                total, q, db.pageObservations(u, keyword, q.getOffset(), q.getPageSize()));
    }

    private Map<String, Object> scope(Map<String, Object> raw, Long u) {
        login(u);
        Map<String, Object> f = new HashMap<>();
        for (String key :
                Arrays.asList(
                        "keyword",
                        "status",
                        "workAreaId",
                        "execType",
                        "projectId",
                        "surveySiteId",
                        "executorId",
                        "speciesId",
                        "dateFrom",
                        "dateTo")) f.put(key, raw.get(key));
        if (f.get("status") != null && !"".equals(f.get("status")))
            need(
                    StatusDict.isValid(StatusDict.TASK, String.valueOf(f.get("status"))),
                    422,
                    "任务状态筛选无效");
        if (f.get("execType") != null && !"".equals(f.get("execType")))
            need(
                    StatusDict.isValid(StatusDict.EXEC_TYPE, String.valueOf(f.get("execType"))),
                    422,
                    "执行方式无效");
        f.put("userId", u);
        //超级管理员看全部
        f.put("all", superuser(u));
        //单位管理员看本单位
        f.put("orgs", orgs(u));
        //作业员看授权区域
        f.put(
                "areas",
                integrations.getIfAvailable() == null
                                || roles.getIfAvailable() == null
                                || !roles.getIfAvailable().hasRole(u, "FIELD_WORKER")
                        ? Collections.emptyList()
                        : integration().executableAreas(u));
        return f;
    }

    public PageResult<FieldTask> page(PageQuery q, Map<String, Object> raw, Long u) {
        Map<String, Object> f = scope(raw, u);
        long total = db.countTasks(f);
        q.setPageNum(
                Math.min(
                        q.getPageNum(),
                        Math.max(1, (int) Math.ceil(total / (double) q.getPageSize()))));
        f.put("offset", q.getOffset());
        f.put("limit", q.getPageSize());
        return PageResult.of(total, q, db.pageTasks(f));
    }

    public List<Map<String, Object>> statistics(Map<String, Object> raw, Long u) {
        return db.statistics(scope(raw, u));
    }

    @Transactional(readOnly = true)
    public List<FieldTask> exportTasks(Map<String, Object> raw, Long u) {
        Map<String, Object> f = scope(raw, u);
        need(db.countTasks(f) <= 10000, 422, "导出超过10000项，请缩小筛选范围");
        f.put("offset", 0);
        f.put("limit", 10000);
        return db.pageTasks(f);
    }

    public FieldTask get(Long id, Long u) {
    	//查库
        FieldTask t = task(id, false);
        //鉴权
        readable(t, u);
        return t;
    }

    @Transactional
    public Long revise(Long id, String reason, Long u) {
        FieldTask old = task(id, true);
        manager(old, u);
        need("COMPLETED".equals(old.getStatus()), 409, "只有完成的成果可另建修订任务");
        reason = text(reason, 1000, "修订原因");
        Long newId = saveDraft(null, old, u);
        FieldTask revision = task(newId, true);
        revision.setRevisionOf(id);
        revision.setSummary("修订原因：" + reason);
        db.updateFieldTask(revision);
        for (TaskPlanPoint p : db.listTaskPlanPoint(id, old.getPlanVersion())) {
            p.setId(null);
            p.setTaskId(newId);
            p.setPlanVersion(1);
            db.insertTaskPlanPoint(p);
        }
        for (TaskPlanLine l : db.listTaskPlanLine(id, old.getPlanVersion())) {
            l.setId(null);
            l.setTaskId(newId);
            l.setPlanVersion(1);
            db.insertTaskPlanLine(l);
        }
        record(
                "FIELD_TASK",
                id,
                "COMPLETED",
                "COMPLETED",
                superuser(u) ? "SUPER_ADMIN" : "ORG_MANAGER",
                "另建修订任务#" + newId + "：" + reason);
        return newId;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> pageDetail(Long id, Map<String, Integer> pages, Long u) {
        FieldTask t = get(id, u);
        Map<String, Object> d = new LinkedHashMap<>();
        d.put("task", t);
        d.put("dependencies", dependencies());
        {
            long total = db.countTaskPlanPoint(id, t.getPlanVersion());
            PageQuery q = new PageQuery(pages.containsKey("points") ? pages.get("points") : 1, 10);
            q.setPageNum(Math.min(q.getPageNum(), Math.max(1, (int) Math.ceil(total / 10d))));
            List<TaskPlanPoint> list =
                    db.pageTaskPlanPoint(id, t.getPlanVersion(), q.getOffset(), q.getPageSize());
            d.put("points", list);
            d.put("pointsPage", PageResult.of(total, q, list));
        }
        {
            long total = db.countTaskPlanLine(id, t.getPlanVersion());
            PageQuery q = new PageQuery(pages.containsKey("lines") ? pages.get("lines") : 1, 10);
            q.setPageNum(Math.min(q.getPageNum(), Math.max(1, (int) Math.ceil(total / 10d))));
            List<TaskPlanLine> list =
                    db.pageTaskPlanLine(id, t.getPlanVersion(), q.getOffset(), q.getPageSize());
            d.put("lines", list);
            d.put("linesPage", PageResult.of(total, q, list));
        }
        {
            long total = db.countObservation(id, null);
            PageQuery q =
                    new PageQuery(
                            pages.containsKey("observations") ? pages.get("observations") : 1, 10);
            q.setPageNum(Math.min(q.getPageNum(), Math.max(1, (int) Math.ceil(total / 10d))));
            List<Observation> list = db.pageObservation(id, null, q.getOffset(), q.getPageSize());
            d.put("observations", list);
            d.put("observationsPage", PageResult.of(total, q, list));
        }
        {
            long total = db.countPointCheck(id, null);
            PageQuery q = new PageQuery(pages.containsKey("checks") ? pages.get("checks") : 1, 10);
            q.setPageNum(Math.min(q.getPageNum(), Math.max(1, (int) Math.ceil(total / 10d))));
            List<PointCheck> list = db.pagePointCheck(id, null, q.getOffset(), q.getPageSize());
            d.put("checks", list);
            d.put("checksPage", PageResult.of(total, q, list));
        }
        {
            long total = db.countTaskFlightLog(id, null);
            PageQuery q =
                    new PageQuery(pages.containsKey("flights") ? pages.get("flights") : 1, 10);
            q.setPageNum(Math.min(q.getPageNum(), Math.max(1, (int) Math.ceil(total / 10d))));
            List<TaskFlightLog> list =
                    db.pageTaskFlightLog(id, null, q.getOffset(), q.getPageSize());
            d.put("flights", list);
            d.put("flightsPage", PageResult.of(total, q, list));
        }
        {
            long total = db.countTaskAcceptance(id, null);
            PageQuery q =
                    new PageQuery(
                            pages.containsKey("acceptances") ? pages.get("acceptances") : 1, 10);
            q.setPageNum(Math.min(q.getPageNum(), Math.max(1, (int) Math.ceil(total / 10d))));
            List<TaskAcceptance> list =
                    db.pageTaskAcceptance(id, null, q.getOffset(), q.getPageSize());
            d.put("acceptances", list);
            d.put("acceptancesPage", PageResult.of(total, q, list));
        }
        if (integrations.getIfAvailable() != null)
            d.put("media", displayMedia(db.listObservation(id, null)));
        return d;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> detail(Long id, Long u) {
        FieldTask t = get(id, u);
        Map<String, Object> d = new LinkedHashMap<>();
        d.put("task", t);
        // 任务未单独画范围时，把所选分区/作业区的边界一并返回，供地图显示参考范围
        try {
            if (t.getWorkAreaId() != null) {
                FieldIntegration.Area area =
                        integration()
                                .area(t.getWorkAreaId(), t.getSurveySiteId(), t.getProjectId(), u);
                if (area != null && area.boundaryJson != null)
                    d.put("areaBoundary", area.boundaryJson);
            }
        } catch (RuntimeException ignored) {
        }
        d.put("points", db.listTaskPlanPoint(id, t.getPlanVersion()));
        d.put("lines", db.listTaskPlanLine(id, t.getPlanVersion()));
        d.put("checks", db.listPointCheck(id, null));
        d.put("observations", db.listObservation(id, null));
        d.put("flights", db.listTaskFlightLog(id, null));
        d.put("acceptances", db.listTaskAcceptance(id, null));
        if (integrations.getIfAvailable() != null)
            d.put("media", displayMedia(db.listObservation(id, null)));
        d.put("dependencies", dependencies());
        return d;
    }

    @Transactional
    public Long saveDraft(Long id, FieldTask in, Long u) {
        login(u);
        FieldTask t = id == null ? new FieldTask() : task(id, true);
        if (id != null) editable(t, u);
        need(in.getWorkAreaId() != null && in.getWorkAreaId() > 0, 422, "必须填写成员7提供的作业区ID");
        need(in.getProjectId() != null && in.getProjectId() > 0, 422, "项目ID必填");
        need(StatusDict.isValid(StatusDict.EXEC_TYPE, in.getExecType()), 422, "执行方式无效");
        need(StatusDict.isValid(StatusDict.PRIORITY, in.getPriority()), 422, "优先级无效");
        need(
                in.getStartTime() != null
                        && in.getEndTime() != null
                        && in.getStartTime().before(in.getEndTime()),
                422,
                "起止时间必须完整且开始早于结束");
        need(
                in.getMaxAccuracy() != null
                        && Double.isFinite(in.getMaxAccuracy())
                        && in.getMaxAccuracy() >= 1
                        && in.getMaxAccuracy() <= 300,
                422,
                "定位精度阈值应为1~300米");
        need(
                in.getMinAudio() != null && in.getMinAudio() >= 0 && in.getMinAudio() <= 20,
                422,
                "音频要求应为0~20");
        t.setName(text(in.getName(), 120, "任务名称"));
        t.setProjectId(in.getProjectId());
        t.setWorkAreaId(in.getWorkAreaId());
        t.setSurveySiteId(in.getSurveySiteId());
        if (in.getSpeciesId() != null)
            need(integration().speciesExists(in.getSpeciesId()), 422, "目标物种不存在或未审核通过");
        t.setSpeciesId(in.getSpeciesId());
        t.setLeaderId(u);
        t.setExecType(in.getExecType());
        t.setPriority(in.getPriority());
        t.setObjective(text(in.getObjective(), 1000, "调查目标"));
        t.setRequirements(text(in.getRequirements(), 2000, "材料要求"));
        t.setStartTime(in.getStartTime());
        t.setEndTime(in.getEndTime());
        t.setMaxAccuracy(in.getMaxAccuracy());
        t.setMinAudio(in.getMinAudio());
        if (in.getBoundaryJson() != null && !in.getBoundaryJson().trim().isEmpty()) {
            FieldGeometry.points(in.getBoundaryJson(), true);
            t.setBoundaryJson(in.getBoundaryJson());
        } else t.setBoundaryJson(null);
        FieldIntegration.Area area = requireActiveArea(t, u);
        t.setOrgId(area.orgId); // 单位来自已校验的区域/分区，绝不使用表单orgId。
        manager(t, u);
        if (id == null) {
            t.setTaskNo("T-" + UUID.randomUUID().toString());
            t.setCreateBy(u);
            t.setStatus("DRAFT");
            t.setPlanVersion(1);
            t.setVersion(0);
            db.insertFieldTask(t);
            draftRecord("FIELD_TASK", t.getId());
        } else {
            t.setVersion(t.getVersion() + 1);
            db.updateFieldTask(t);
        }
        return t.getId();
    }

    @Transactional
    public void savePoint(Long id, TaskPlanPoint in, Long u) {
        FieldTask t = task(id, true);
        editable(t, u);
        requireActiveArea(t, u);
        FieldGeometry.coordinate(in.getLongitude(), in.getLatitude());
        need(StatusDict.isValid(StatusDict.POINT_TYPE, in.getPointType()), 422, "点位类型无效");
        need(in.getSortNo() != null && in.getSortNo() > 0, 422, "点位顺序须为正整数");
        need(
                in.getArrivalRadius() != null
                        && Double.isFinite(in.getArrivalRadius())
                        && in.getArrivalRadius() >= 30
                        && in.getArrivalRadius() <= 300,
                422,
                "到达半径须为30~300米");
        need(
                in.getMinPhotos() != null && in.getMinPhotos() >= 0 && in.getMinPhotos() <= 20,
                422,
                "照片要求须为0~20");
        need(
                in.getRequiredFlag() != null
                        && (in.getRequiredFlag() == 0 || in.getRequiredFlag() == 1),
                422,
                "必到标志无效");
        TaskPlanPoint p = new TaskPlanPoint();
        p.setTaskId(id);
        p.setPlanVersion(t.getPlanVersion());
        p.setName(text(in.getName(), 120, "点位名称"));
        p.setSortNo(in.getSortNo());
        p.setPointType(in.getPointType());
        p.setLongitude(in.getLongitude());
        p.setLatitude(in.getLatitude());
        p.setRequiredFlag(in.getRequiredFlag());
        p.setArrivalRadius(in.getArrivalRadius());
        p.setMinPhotos(in.getMinPhotos());
        p.setInstructions(text(in.getInstructions(), 1000, "点位说明"));
        // 同版本同序号复用原行，避免软删除与唯一约束冲突。
        for (TaskPlanPoint old : db.listTaskPlanPoint(id, t.getPlanVersion()))
            if (old.getSortNo().equals(p.getSortNo())) p.setId(old.getId());
        if (p.getId() == null) db.insertTaskPlanPoint(p);
        else db.updateTaskPlanPoint(p);
    }

    @Transactional
    public void saveLine(Long id, TaskPlanLine in, Long u) {
        FieldTask t = task(id, true);
        editable(t, u);
        requireActiveArea(t, u);
        FieldGeometry.points(in.getCoordinatesJson(), false);
        TaskPlanLine l = new TaskPlanLine();
        l.setTaskId(id);
        l.setPlanVersion(t.getPlanVersion());
        l.setName(text(in.getName(), 120, "样线名称"));
        l.setCoordinatesJson(in.getCoordinatesJson());
        db.insertTaskPlanLine(l);
    }

    @Transactional
    public void removePlanItem(Long id, Long item, boolean line, Long u) {
        FieldTask t = task(id, true);
        editable(t, u);
        if (line) {
            TaskPlanLine l = db.getTaskPlanLine(item);
            need(
                    l != null
                            && id.equals(l.getTaskId())
                            && t.getPlanVersion().equals(l.getPlanVersion()),
                    404,
                    "样线不存在");
            db.deleteLine(item);
        } else {
            TaskPlanPoint p = db.getTaskPlanPoint(item);
            need(
                    p != null
                            && id.equals(p.getTaskId())
                            && t.getPlanVersion().equals(p.getPlanVersion()),
                    404,
                    "点位不存在");
            db.deletePoint(item);
        }
    }
    // 数据外键只能保证ID还存在，保证不了“这个区域还有效，还属于我”
    private FieldIntegration.Area requireActiveArea(FieldTask t, Long u) {
        FieldIntegration.Area area =
                integration().area(t.getWorkAreaId(), t.getSurveySiteId(), t.getProjectId(), u);
        need(area != null && area.orgId != null, 422, "区域/分区不存在、项目未绑定或归属无效");
        need(area.active, 409, "项目、区域或父区域已停用，不能新建任务、计划点线或发布任务");
        return area;
    }

    private void publish(FieldTask t, Long u) {
        requireActiveArea(t, u);
        FieldIntegration i = integration();
        FieldIntegration.Area a =
                i.area(t.getWorkAreaId(), t.getSurveySiteId(), t.getProjectId(), u);
        need(a != null && a.active && a.orgId != null && a.version != null, 422, "区域无效或版本缺失");
        //边界几何校验
        List<double[]> parent = FieldGeometry.points(a.boundaryJson, true);
        //任务没画边界就继承区域边界
        if (t.getBoundaryJson() == null) t.setBoundaryJson(a.boundaryJson);
        //校验任务的边界
        List<double[]> poly = FieldGeometry.points(t.getBoundaryJson(), true);
        boolean hasReference = !parent.isEmpty() && !poly.isEmpty();
        //任务边界必须完全落在区域边界内
        if (hasReference) FieldGeometry.contained(parent, poly);
        //校验时间和物种
        need(t.getStartTime().before(t.getEndTime()), 422, "任务时间无效");
        if (t.getSpeciesId() != null) need(i.speciesExists(t.getSpeciesId()), 422, "物种不存在；不确定时请留空");
        //拉取当前版本的计划
        List<TaskPlanPoint> points = db.listTaskPlanPoint(t.getId(), t.getPlanVersion());
        List<TaskPlanLine> lines = db.listTaskPlanLine(t.getId(), t.getPlanVersion());
        Set<String> types = new HashSet<>();
        //计划内容校验
        //每个计划点都要在任务范围中
        for (TaskPlanPoint p : points) {
            if (hasReference) {
                try {
                    FieldGeometry.contained(
                            poly,
                            Collections.singletonList(
                                    new double[] {p.getLongitude(), p.getLatitude()}));
                } catch (BizException outside) {
                    throw new BizException(422, "计划点「" + p.getName() + "」超出分区范围，请在地图金色虚线范围内绘制");
                }
            }
            types.add(p.getPointType());
        }
        if ("GROUND".equals(t.getExecType())) need(types.contains("WALK"), 422, "地面任务至少需要一个走查点");
        else
            need(
                    types.contains("TAKEOFF") && types.contains("LANDING") && !lines.isEmpty(),
                    422,
                    "无人机任务需要起飞点、降落点及计划样线");
        //检查样线是否在边界中
        if (hasReference) {
            for (TaskPlanLine l : lines) {
                try {
                    FieldGeometry.contained(
                            poly, FieldGeometry.points(l.getCoordinatesJson(), false));
                } catch (BizException outside) {
                    throw new BizException(422, "样线「" + l.getName() + "」超出分区范围，请在地图金色虚线范围内绘制");
                }
            }
        }
        t.setOrgId(a.orgId);
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("areaVersion", a.version);
        snapshot.put("areaBoundary", a.boundaryJson);
        snapshot.put("taskBoundary", t.getBoundaryJson());
        snapshot.put("planVersion", t.getPlanVersion());
        snapshot.put("points", points);
        snapshot.put("lines", lines);
        snapshot.put("requirements", t.getRequirements());
        snapshot.put("maxAccuracy", t.getMaxAccuracy());
        snapshot.put("minAudio", t.getMinAudio());
        // 旧版本快照累积在同一字段，重开不覆盖旧证据。
        List<Object> versions = new ArrayList<>();
        if (t.getPlanSnapshot() != null)
            try {
                versions = json.readValue(t.getPlanSnapshot(), ArrayList.class);
            } catch (Exception ex) {
                throw new BizException(409, "历史计划快照损坏，禁止覆盖");
            }
        versions.add(snapshot);
        t.setPlanSnapshot(encode(versions));
    }

    private void completedEvidence(FieldTask t) {
        //1.媒体/样本模块必须可用
    	//否则无法可靠统计图片和音频，不能直接放行
    	need(
                integration().media(Collections.<Observation>emptyList()).available,
                409,
                "媒体样本关联尚未就绪，不能验收材料");
        //2.查询当前任务，当前计划版本下的观察
    	List<Observation> obs = db.listObservation(t.getId(), t.getPlanVersion());
        need(!obs.isEmpty(), 422, "至少需要一条已提交观察及现场总结");
        //3.不能遗留草稿或者需补正观察
        for (Observation o : obs)
            need(
                    Arrays.asList("SUBMITTED", "APPROVED").contains(o.getStatus()),
                    422,
                    "仍有草稿或需补正的观察");
        //4.音频总数必须达到任务要求
        need(integration().media(obs).audio >= t.getMinAudio(), 422, "音频材料不足");
        List<PointCheck> checks = db.listPointCheck(t.getId(), t.getPlanVersion());
        List<double[]> boundary =
                t.getBoundaryJson() == null
                        ? null
                        : FieldGeometry.points(t.getBoundaryJson(), true);
        //7.逐个检查必到计划点
        for (TaskPlanPoint p : db.listTaskPlanPoint(t.getId(), t.getPlanVersion()))
            if (p.getRequiredFlag() == 1) {
                boolean reached = false, exception = false;
                List<Observation> pointObs = new ArrayList<>();
                //该点是不是有正常到达记录或者已批准例外
                for (PointCheck c : checks)
                    if (p.getId().equals(c.getPointId())) {
                        reached |= "ARRIVED".equals(c.getResult());
                        exception |= c.getApprovedBy() != null;
                    }
                //找到关联该计划点，并位于边界及到达半径内的观察
                for (Observation o : obs)
                    if (p.getId().equals(o.getPointId())
                            && (boundary == null
                                    || FieldGeometry.inside(
                                            boundary, o.getLongitude(), o.getLatitude()))
                            && FieldGeometry.distance(
                                            p.getLongitude(),
                                            p.getLatitude(),
                                            o.getLongitude(),
                                            o.getLatitude())
                                    <= p.getArrivalRadius()) pointObs.add(o);
                //必到点二选一：
                //A：已有批准例外；B：有ARRIVED
                need(
                        exception
                                || (reached
                                        && integration().media(pointObs).images
                                                >= p.getMinPhotos()),
                        422,
                        "必到点 " + p.getName() + " 未核验到达或范围内照片不足，且无批准例外");
            }
        //无人机任务额外核验架次
        if ("UAV".equals(t.getExecType())) {
            List<TaskFlightLog> fs = db.listTaskFlightLog(t.getId(), t.getPlanVersion());
            boolean finished = false;
            for (TaskFlightLog f : fs) {
            	//不允许存在仍在计划或者飞行的架次
                need(!Arrays.asList("PLANNED", "FLYING").contains(f.getStatus()), 422, "仍有未结束架次");
                if ("FINISHED".equals(f.getStatus())) {
                    //完成的架次必须有完整且前后正确的时间
                	need(
                            f.getStartTime() != null
                                    && f.getEndTime() != null
                                    && !f.getEndTime().before(f.getStartTime()),
                            422,
                            "架次时间不完整");
                    List<Observation> flightObs = new ArrayList<>();
                    //找出关联该架次的观察
                    for (Observation o : obs)
                        if (f.getId().equals(o.getFlightId())) flightObs.add(o);
                    //完成架次至少要有原始图片
                    need(integration().media(flightObs).images > 0, 422, "已完成架次缺少原始影像");
                    finished = true;
                }
            }
            need(finished, 422, "无人机任务至少需要一个完成架次");
        }
    }

    @Transactional
    public void action(Long id, String action, Long assigned, String reason, int version, Long u) {
        login(u);
        RoleService role = roles.getIfAvailable();
        need(role != null, 503, "权限服务未就绪");
        
        need(
                role.hasFuncForUpdate(
                        u, FieldRules.executorAction(action) ? "TASK_EXEC" : "TASK_MANAGE"),
                403,
                "缺少任务操作权限");
        if (Arrays.asList("pass", "return").contains(action))
            need(role.hasFuncForUpdate(u, "ACCEPT"), 403, "缺少验收权限");
        FieldTask t = task(id, true);
        need(t.getVersion() == version, 409, "任务已被修改，请刷新后重试");
        String before = t.getStatus(), after = FieldRules.next(before, action);
        if (FieldRules.executorAction(action)) executor(t, u);
        else manager(t, u);
        if (Arrays.asList("pass", "return").contains(action))
            need(roles.getIfAvailable().hasFunc(u, "ACCEPT"), 403, "缺少验收权限");
        if (Arrays.asList("refuse", "return", "cancel", "reopen").contains(action))
            reason = text(reason, 1000, "操作原因");
        else reason = optional(reason, 1000, "说明");
        
        //每个动作一个分支
        //publish:校验区域有效、边界包含、点位/样线不越界、计划完整性
        if ("publish".equals(action)) publish(t, u);
        //不对称问题：页面下拉只按“角色”过滤，服务端还要查“是否授权到该作业区”。所以下拉框选择的人，不一定都能分派成功
        if ("assign".equals(action)) {
            need(
                    assigned != null
                    //mayExecute查的是“人-单位-作业区”的成员关系
                            && integration().mayExecute(assigned, t.getOrgId(), t.getWorkAreaId()),
                    422,
                    "执行人不在授权单位/区域");
            RoleService r = roles.getIfAvailable();
            //这个人还得有作业成员的角色
            need(r != null && r.hasRole(assigned, "FIELD_WORKER"), 422, "执行人没有作业人员角色");
            t.setExecutorId(assigned);
        }
        //拒收：清掉执行人，回到可重新分配
        if ("refuse".equals(action)) t.setExecutorId(null);
        //必须没有任何执行证据
        if ("reopen".equals(action)) {
            need(
                    db.listObservation(id, null).isEmpty()
                            && db.listPointCheck(id, null).isEmpty()
                            && db.listTaskFlightLog(id, null).isEmpty(),
                    409,
                    "已有执行证据，不能重开计划");
            int v = t.getPlanVersion() + 1;
            for (TaskPlanPoint p : db.listTaskPlanPoint(id, t.getPlanVersion())) {
                p.setId(null);
                p.setPlanVersion(v);
                db.insertTaskPlanPoint(p);
            }
            for (TaskPlanLine l : db.listTaskPlanLine(id, t.getPlanVersion())) {
                l.setId(null);
                l.setPlanVersion(v);
                db.insertTaskPlanLine(l);
            }
            t.setPlanVersion(v);
            t.setExecutorId(null);
        }
        if ("submit".equals(action)) {
            t.setSummary(text(reason, 1000, "现场总结"));
            completedEvidence(t);	//校验材料齐不齐
        }
        if ("pass".equals(action) || "return".equals(action)) {
        	//执行人不能验收自己的任务，即使他另外拥有管理权限也不行
            need(!u.equals(t.getExecutorId()), 403, "执行人不能验收自己的任务");
            //只有通过时需要检查材料完整性
            //退回不需要材料完整，材料不完整可以是退回原因
            if ("pass".equals(action)) completedEvidence(t);
            //创建一条验收记录，可信字段全部由服务端重新设置
            TaskAcceptance a = new TaskAcceptance();
            a.setTaskId(id);
            a.setPlanVersion(t.getPlanVersion());
            a.setUserId(u);
            a.setResult("pass".equals(action) ? "PASS" : "RETURN");
            a.setOpinion(text(reason, 1000, "验收意见"));
            //读取当前任务、计划点、样线、定位、观察、架次等信息
            //形成验收当时的证据快照
            Map<String, Object> evidence = detail(id, u);
            evidence.remove("acceptances");
            evidence.remove("dependencies"); // 不递归复制旧验收快照。
            a.setEvidenceJson(encode(evidence));
            db.insertTaskAcceptance(a);
            //联动处理当前任务、当前计划版本下全部观察成果
            for (Observation o : db.listObservation(id, t.getPlanVersion())) {
                String old = o.getStatus();
                o.setStatus("pass".equals(action) ? "APPROVED" : "CORRECTING");
                db.updateObservation(o);
                //只有验收通过才把关联的图片、音频登记为样本
                if ("pass".equals(action)) {
                    integration().registerSamples(o);
                }
                record("OBSERVATION", o.getId(), old, o.getStatus(), "ORG_MANAGER", reason);
            }
        }
        //写审计历史
        record(
                "FIELD_TASK",
                id,
                before,
                after,
                FieldRules.executorAction(action)
                        ? "FIELD_WORKER"
                        : superuser(u) ? "SUPER_ADMIN" : "ORG_MANAGER",
                reason);
        t.setStatus(after);
        t.setVersion(t.getVersion() + 1);
        //落库
        db.updateFieldTask(t);
        //发通知
        if ("assign".equals(action) || "return".equals(action))
            notifyAfterCommit(
                    t.getExecutorId(),
                    "assign".equals(action)
                            ? NotifyService.BIZ_TASK_ASSIGN
                            : NotifyService.BIZ_REVIEW_RETURN,
                    id,
                    t.getName(),
                    "assign".equals(action) ? "请接收调查任务：" + t.getTaskNo() : reason);
    }

    private void notifyAfterCommit(
            final Long receiver,
            final String type,
            final Long id,
            final String title,
            final String content) {
        if (receiver == null || notices.getIfAvailable() == null) return;
        //注册一个事物提交后执行的回调
        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronizationAdapter() {
                    @Override
                    public void afterCommit() {
                    	//在当前事务的声明周期中，挂一个监听器。等到这个事物commit成功只会，再调我的afterCommit
                        try {
                            if (!notices.getIfAvailable().push(receiver, type, id, title, content))
                                org.apache.log4j.Logger.getLogger(FieldTaskServiceImpl.class)
                                        .warn("任务通知未写入，业务已提交");
                        } catch (RuntimeException e) {
                            org.apache.log4j.Logger.getLogger(FieldTaskServiceImpl.class)
                                    .warn("任务通知失败，业务已提交", e);
                        }
                    }
                });
    }

    @Transactional
    public Long check(Long id, PointCheck in, Long u) {
        FieldTask t = task(id, true);
        executing(t, u);
        //根据前端pointId重新查询计划点
        TaskPlanPoint p = db.getTaskPlanPoint(in.getPointId());
        //不允许把其他任务或者旧计划版本的点位挂到当前任务
        need(
                p != null
                        && id.equals(p.getTaskId())
                        && t.getPlanVersion().equals(p.getPlanVersion()),
                422,
                "计划点不属于当前任务版本");
        FieldGeometry.coordinate(in.getLongitude(), in.getLatitude());
        need("WGS84".equals(in.getCoordinateSystem()), 422, "只接受WGS84坐标");
        //在字典中查一查有没有相匹配的位置来源
        need(StatusDict.isValid(StatusDict.LOCATION_SOURCE, in.getLocationSource()), 422, "位置来源无效");
        need(
                in.getAccuracy() != null
                        && Double.isFinite(in.getAccuracy())
                        && in.getAccuracy() >= 0,
                422,
                "定位精度无效");
        //精度必须是最近5分钟产生的
        need(
                in.getLocatedAt() != null
                        && Math.abs(System.currentTimeMillis() - in.getLocatedAt().getTime())
                                <= 300000,
                422,
                "定位过期或设备时间不正确，请重新定位（5分钟内）");
        //新建核验记录，不信任前端提交的任务ID、用户ID、计划版本等结构字段
        PointCheck c = new PointCheck();
        c.setTaskId(id);
        c.setPointId(p.getId());
        c.setPlanVersion(t.getPlanVersion());
        c.setUserId(u);
        c.setLongitude(in.getLongitude());
        c.setLatitude(in.getLatitude());
        c.setCoordinateSystem("WGS84");
        c.setLocationSource(in.getLocationSource());
        c.setAccuracy(in.getAccuracy());
        c.setLocatedAt(in.getLocatedAt());
        //服务端根据计划点坐标和实际坐标重新计算球面距离
        c.setDistanceMeters(
                FieldGeometry.distance(
                        p.getLongitude(), p.getLatitude(), c.getLongitude(), c.getLatitude()));
        //解析任务边界
        List<double[]> boundaryPoints = FieldGeometry.points(t.getBoundaryJson(), true);
        // 未设置任务范围时不判定越界，只按到达半径判断
        boolean inside =
                boundaryPoints.isEmpty()
                        || FieldGeometry.inside(boundaryPoints, c.getLongitude(), c.getLatitude());
        c.setResult(
                FieldRules.checkResult(
                        c.getDistanceMeters(),
                        p.getArrivalRadius(),
                        c.getAccuracy(),
                        t.getMaxAccuracy(),
                        inside,
                        c.getLocationSource()));
        //正常时说明可选；其它结果必须填写异常原因
        c.setReason(
                "ARRIVED".equals(c.getResult())
                        ? optional(in.getReason(), 1000, "说明")
                        : text(in.getReason(), 1000, "异常原因"));
        db.insertPointCheck(c);
        return c.getId();
    }

    @Transactional
    public void approveException(Long checkId, String reason, Long u) {
        PointCheck c = db.getPointCheck(checkId);
        need(c != null, 404, "核验不存在");
        FieldTask t = task(c.getTaskId(), true);
        manager(t, u);
        need(!u.equals(t.getExecutorId()), 403, "执行人不能批准自己的例外");
        need(Arrays.asList("EXECUTING", "CORRECTING").contains(t.getStatus()), 409, "当前状态不能处理例外");
        c = db.getPointCheck(checkId);
        need(!"ARRIVED".equals(c.getResult()) && c.getApprovedBy() == null, 409, "不是未处理的定位例外");
        c.setApprovalReason(text(reason, 1000, "批准原因及豁免材料范围"));
        c.setApprovedBy(u);
        db.updatePointCheck(c);
        record(
                "FIELD_TASK",
                t.getId(),
                t.getStatus(),
                t.getStatus(),
                "ORG_MANAGER",
                "批准点位例外#" + checkId + "：" + reason);
    }

    @Transactional
    public Long flight(
            Long id,
            Long flightId,
            String action,
            String number,
            String notes,
            String reason,
            Long u) {
        FieldTask t = task(id, true);
        //当前执行人+可采集状态
        executing(t, u);
        //地面任务不可伪造无人机架次
        need("UAV".equals(t.getExecType()), 422, "仅无人机任务可记录架次");
        TaskFlightLog f;
        if (flightId == null) {
        	//没有flightId时，只允许plan新建架次
            need("plan".equals(action), 422, "请先建立架次");
            f = new TaskFlightLog();
            f.setTaskId(id);
            f.setPlanVersion(t.getPlanVersion());
            f.setUserId(u);
            f.setFlightNo(text(number, 50, "架次编号"));
            f.setStatus("PLANNED");
            f.setNotes(text(notes, 2000, "现场说明"));
            db.insertTaskFlightLog(f);
        } else {
            f = db.getTaskFlightLog(flightId);
            //架次必须属于当前任务和当前计划版本
            need(
                    f != null
                            && id.equals(f.getTaskId())
                            && t.getPlanVersion().equals(f.getPlanVersion()),
                    404,
                    "架次不存在");
            if ("start".equals(action)) {
                need("PLANNED".equals(f.getStatus()), 409, "只能开始计划架次");
                f.setStatus("FLYING");
                f.setStartTime(new Date());
            } else {
            	//只有正在飞行的架次能够完成与终止
                need(
                        "FLYING".equals(f.getStatus())
                                && Arrays.asList("finish", "abort").contains(action),
                        409,
                        "架次操作无效");
                f.setEndTime(new Date());
                f.setStatus("finish".equals(action) ? "FINISHED" : "ABORTED");
                if ("abort".equals(action)) f.setExceptionReason(text(reason, 1000, "中止原因"));
            }
            f.setNotes(text(notes, 2000, "现场说明"));
            db.updateTaskFlightLog(f);
        }
        //架次不改变任务状态，但写一条任务审计历史
        record(
                "FIELD_TASK",
                id,
                t.getStatus(),
                t.getStatus(),
                "FIELD_WORKER",
                "架次 " + f.getFlightNo() + "：" + f.getStatus());
        return f.getId();
    }

    //服务层私有方法：把前端表单绑定的Observation in（不可信输入），转换成一条可以直接写库的Observation o
    private Observation observationInput(Observation in, Long u, FieldTask t) {
        //全新字段，避免把表单里面地脏字段带进库
    	Observation o = new Observation();
        o.setUserId(u);
        o.setStatus("DRAFT");
        //默认仅本人可见
        o.setPublicScope("PRIVATE");
        o.setTentativeName(text(in.getTentativeName(), 120, "暂定名（可填待鉴定）"));
        //可选，但是一旦填写就必须真实存在
        o.setSpeciesId(in.getSpeciesId());
        if (o.getSpeciesId() != null)
            need(integration().speciesExists(o.getSpeciesId()), 422, "物种ID无效");
        //观察时间
        need(
                in.getObservedAt() != null
                        && in.getObservedAt().getTime() <= System.currentTimeMillis() + 60000,
                422,
                "观察日期缺失或在未来");
        o.setObservedAt(in.getObservedAt());
        //数量
        need(in.getQuantity() != null && in.getQuantity() >= 0, 422, "数量不能为负");
        o.setQuantity(in.getQuantity());
        o.setHabitat(text(in.getHabitat(), 300, "生境"));
        o.setDescription(text(in.getDescription(), 4000, "观察说明"));
        FieldGeometry.coordinate(in.getLongitude(), in.getLatitude());
        need("WGS84".equals(in.getCoordinateSystem()), 422, "只接受WGS84");
        need(StatusDict.isValid(StatusDict.LOCATION_SOURCE, in.getLocationSource()), 422, "位置来源无效");
        o.setLongitude(in.getLongitude());
        o.setLatitude(in.getLatitude());
        o.setCoordinateSystem("WGS84");
        o.setLocationSource(in.getLocationSource());
        //任务现场观察
        if (t != null) {
            o.setTaskId(t.getId());
            o.setOrgId(t.getOrgId());
            o.setWorkAreaId(t.getWorkAreaId());
            o.setSurveySiteId(t.getSurveySiteId());
            o.setPlanVersion(t.getPlanVersion());
            o.setSourceType("FIELD");
            //关联地计划点
            if (in.getPointId() != null) {
                TaskPlanPoint p = db.getTaskPlanPoint(in.getPointId());
                need(
                        p != null
                                && t.getId().equals(p.getTaskId())
                                && t.getPlanVersion().equals(p.getPlanVersion()),
                        422,
                        "观察点位跨任务/版本");
                o.setPointId(p.getId());
            }
            //关联无人机架次
            if (in.getFlightId() != null) {
                TaskFlightLog f = db.getTaskFlightLog(in.getFlightId());
                need(
                        f != null
                                && t.getId().equals(f.getTaskId())
                                && t.getPlanVersion().equals(f.getPlanVersion()),
                        422,
                        "观察架次跨任务/版本");
                o.setFlightId(f.getId());
            }
            //超出边界，允许保存，但需要说明原因
            if (!FieldGeometry.inside(
                    FieldGeometry.points(t.getBoundaryJson(), true),
                    o.getLongitude(),
                    o.getLatitude())) {
                String reason = text(in.getExceptionReason(), 1000, "超范围例外说明（验收时由管理者人工确认）");
                o.setDescription(text(o.getDescription() + "\n【超范围例外说明】" + reason, 4000, "观察说明"));
            }
            // 保留发布时边界快照，不因区域停用自动取消或覆盖现场证据。
        } else {	//个人观察，识别转存
            o.setSourceType("MANUAL");
            o.setPlanVersion(1);	//占位版本号
            //识别转存
            if ("IDENTIFY".equals(in.getSourceType())) {
                need(
                        in.getSourceId() != null
                                && integration().maySaveIdentification(in.getSourceId(), u),
                        403,
                        "识别结果不属于当前用户或不可转存");
                o.setSourceType("IDENTIFY");
                o.setSourceId(in.getSourceId());
            }
        }
        return o;
    }

    @Transactional
    public Long createObservation(Observation in, List<Long> files, Long u) {
        //防止传入空用户
    	login(u);
    	//识别转存与任务采集不能共存
        need(in.getTaskId() == null || !"IDENTIFY".equals(in.getSourceType()), 422, "识别转存应保存为个人观察");
        FieldTask t = in.getTaskId() == null ? null : task(in.getTaskId(), true);
        if (t != null) executing(t, u);
        //把表单转成可入库对象
        Observation o = observationInput(in, u, t);
        //识别转存地三重专属校验
        if ("IDENTIFY".equals(o.getSourceType())) {
        	//校验结果是不是已经被转存
            Observation existing = db.observationBySource(o.getSourceId(), u);
            if (existing != null) throw new BizException(409, "该识别结果已转存");
            //物种必须已确认
            need(o.getSpeciesId() != null, 422, "转存前请确认物种");
            //必须关联该结果地原文件
            Long original = integration().identificationFile(o.getSourceId(), u);
            need(
                    files != null && files.size() == 1 && original.equals(files.get(0)),
                    422,
                    "识别转存必须关联该结果的原文件");
        }
        try {
            db.insertObservation(o);
        } catch (org.springframework.dao.DuplicateKeyException e) {
            throw new BizException(409, "该识别结果已转存");
        }
        //个体关联
        linkIndividual(o, in);
        attach(o, files, u);
        draftRecord("OBSERVATION", o.getId());
        return o.getId();
    }

    private void linkIndividual(Observation o, Observation input) {
        //模式缺省推断
    	String mode = input.getIndividualMode();
        if (mode == null || mode.isEmpty())
            mode = input.getIndividualId() == null ? "NONE" : "EXISTING";
        if ("NONE".equals(mode)) {	//不关联
            o.setIndividualId(null);
        } else if ("EXISTING".equals(mode)) {	//关联已有个体
            need(input.getIndividualId() != null && o.getSpeciesId() != null, 422, "请选择已确认物种和个体");
            //归属校验：
            //防止你在A单位任务里，却想关联B单位个体
            //防止把观察挂到别的单位/个体上
            //保证物种一致
            individuals.validateObservationSelection(
                    input.getIndividualId(), o.getSpeciesId(), o.getOrgId());
            o.setIndividualId(input.getIndividualId());
        } else if ("NEW".equals(mode)) {	//现场新建个体
        	//1.个人观察不能建个体，个体档案必须归属某个单位
            need(o.getOrgId() != null && o.getTaskId() != null, 422, "个人观察不能现场新建个体");
            //2.组装命令对象，只传用户确认过的信息
            com.bjfu.senzhi.dto.identify.ObservationIndividualInput cmd =
                    new com.bjfu.senzhi.dto.identify.ObservationIndividualInput();
            cmd.setName(input.getIndividualName());
            cmd.setFeatures(input.getIndividualFeatures());
            cmd.setSpeciesId(o.getSpeciesId());
            //3.用OBESERVATION:{id}作为上下文键，让别的成员反查真实的单位/区域/物种
            o.setIndividualId(individuals.createForObservation("OBSERVATION:" + o.getId(), cmd));
        } else throw new BizException(422, "个体关联方式无效");
        db.updateObservation(o);
    }

    private void attach(Observation o, List<Long> files, Long u) {
        if (files != null && !files.isEmpty()) {
            need(files.size() <= 100 && !files.contains(null), 422, "附件数量/ID无效");
            integration().attach(o, new ArrayList<>(new LinkedHashSet<>(files)), u);
        }
    }

    public Observation getObservation(Long id, Long u) {
        login(u);
        Observation o = db.getObservation(id);
        need(o != null, 404, "观察不存在");
        if (o.getTaskId() != null) get(o.getTaskId(), u);
        else need(u.equals(o.getUserId()) || superuser(u), 403, "无权查看观察");
        return o;
    }

    @Transactional
    public void editObservation(Long id, Observation in, List<Long> files, Long u) {
        Observation old = getObservation(id, u);
        need(u.equals(old.getUserId()), 403, "只能编辑本人观察");
        FieldTask t = old.getTaskId() == null ? null : task(old.getTaskId(), true);
        if (t != null) executing(t, u);
        old = db.lockObservation(id);
        need(old != null, 404, "观察已删除");
        //已提交或者已通过的观察不可直接修改
        need(Arrays.asList("DRAFT", "CORRECTING").contains(old.getStatus()), 409, "已提交/通过观察不可直接修改");
        Observation o = observationInput(in, u, t);
        o.setId(id);
        o.setStatus(old.getStatus());
        o.setSourceType(old.getSourceType());
        o.setSourceId(old.getSourceId());
        db.updateObservation(o);
        linkIndividual(o, in);
        attach(o, files, u);
    }

    @Transactional
    public void submitObservation(Long id, Long u) {
        Observation o = getObservation(id, u);
        need(u.equals(o.getUserId()), 403, "仅记录人可提交");
        if (o.getTaskId() != null) {
            FieldTask t = task(o.getTaskId(), true);
            executing(t, u);
        }
        o = db.lockObservation(id);
        need(o != null, 404, "观察已删除");
        //只有草稿和退回补正的材料可以提交
        need(Arrays.asList("DRAFT", "CORRECTING").contains(o.getStatus()), 409, "观察不可重复提交");
        String old = o.getStatus();
        o.setStatus("SUBMITTED");
        db.updateObservation(o);
        record("OBSERVATION", id, old, "SUBMITTED", "FIELD_WORKER", null);
    }

    @Transactional
    public void deleteOne(Long id, Long u) {
        FieldTask t = task(id, true);
        readable(t, u);
        if (!u.equals(t.getCreateBy())) manager(t, u);
        need(Arrays.asList("DRAFT", "CANCELLED").contains(t.getStatus()), 409, "仅草稿或已取消任务可逻辑删除");
        need(
                db.listObservation(id, null).isEmpty()
                        && db.listPointCheck(id, null).isEmpty()
                        && db.listTaskFlightLog(id, null).isEmpty()
                        && db.listTaskAcceptance(id, null).isEmpty(),
                409,
                "已有执行成果/历史，不允许删除");
        db.deleteTask(id);
        BizHistoryService h = histories.getIfAvailable();
        if (h != null)
            h.record("FIELD_TASK", id, t.getStatus(), t.getStatus(), "ORG_MANAGER", "逻辑删除，无成果");
    }

    @Transactional
    public void deleteObservation(Long id, Long u) {
        Observation o = getObservation(id, u);
        need(u.equals(o.getUserId()), 403, "仅记录人可删除草稿");
        if (o.getTaskId() != null) {
            FieldTask t = task(o.getTaskId(), true);
            executing(t, u);
        }
        o = db.lockObservation(id);
        need(o != null && "DRAFT".equals(o.getStatus()), 409, "仅草稿观察可逻辑删除，提交历史须保留");
        FieldIntegration.Media media = integration().media(Collections.singletonList(o));
        need(media.available && media.images == 0 && media.audio == 0, 409, "已关联媒体样本，请保留原始观察");
        db.deleteObservation(id);
    }

    @Transactional
    public void unbindObservationFile(Long id, Long fileId, Long u) {
        Observation o = getObservation(id, u);
        need(u.equals(o.getUserId()), 403, "仅记录人可解绑附件");
        if (o.getTaskId() != null) executing(task(o.getTaskId(), true), u);
        o = db.lockObservation(id);
        need(
                o != null && Arrays.asList("DRAFT", "CORRECTING").contains(o.getStatus()),
                409,
                "已提交观察不能解绑附件");
        need(files != null, 503, "文件服务未就绪");
        files.unbind(fileId, "OBSERVATION", id, u);
    }

    private FieldIntegration.Media displayMedia(List<Observation> observations) {
        FieldIntegration.Media result = integration().media(observations);
        need(result != null && result.images >= 0 && result.audio >= 0, 409, "媒体服务返回无效统计");
        FieldIntegration.Media safe = new FieldIntegration.Media();
        safe.available = result.available;
        safe.images = result.images;
        safe.audio = result.audio;
        for (Map<String, Object> original : result.items) {
            Map<String, Object> item = new LinkedHashMap<>(original);
            Object path = item.get("previewPath");
            if (path != null) {
                String value = path.toString();
                if (!value.startsWith("/")
                        || value.startsWith("//")
                        || value.contains("..")
                        || value.contains("\\")) item.remove("previewPath");
            }
            safe.items.add(item);
        }
        return safe;
    }

    public FieldIntegration.Media observationMedia(Long id, Long u) {
        Observation o = getObservation(id, u);
        return integrations.getIfAvailable() == null
                ? null
                : displayMedia(Collections.singletonList(o));
    }

    @Transactional
    public Long uploadMedia(
            Long id,
            java.io.InputStream content,
            long size,
            String filename,
            String mediaType,
            Long u) {
        Observation o = getObservation(id, u);
        need(u.equals(o.getUserId()), 403, "只能给自己的观察上传附件");
        if (o.getTaskId() != null) executing(task(o.getTaskId(), true), u);
        o = db.lockObservation(id);
        need(
                o != null
                        && FieldRules.canAddObservationMedia(o.getStatus(), o.getTaskId() != null),
                409,
                "当前观察状态不允许补充附件");
        need(size > 0 && size <= 20 * 1024 * 1024, 422, "单文件大小应为1字节~20MB");
        //相对于js文件做更严格的校验
        need(Arrays.asList("IMAGE", "AUDIO").contains(mediaType), 422, "仅支持图片和音频");
        filename = text(filename, 200, "文件名");
        //防止文件名带路径或者NUL字符
        need(
                !filename.contains("/") && !filename.contains("\\") && !filename.contains("\u0000"),
                422,
                "文件名不合法");
        //调用媒体模块，保存文件并关联到观察
        return integration().upload(o, content, size, filename, mediaType, u);
    }
}
