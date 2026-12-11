package com.bjfu.senzhi.service.impl.project;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.entity.SurveyProject;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.project.SurveyProjectMapper;
import com.bjfu.senzhi.service.project.SurveyProjectService;
import com.bjfu.senzhi.util.StatusDict;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 调查项目实现（成员7）。
 *
 * <p>时间比较用 {@code Date.getTime()}，不用 {@code before/after}——
 * {@code java.sql.Date} 与 {@code java.util.Date} 混用时比较容易出偏差，
 * 这里统一按毫秒数比，语义最清楚。</p>
 */
@Service
public class SurveyProjectServiceImpl implements SurveyProjectService {

    private static final Logger log = LoggerFactory.getLogger(SurveyProjectServiceImpl.class);

    private static final int MAX_NAME = 100;
    private static final int MAX_CODE = 32;
    private static final int MAX_DESC = 500;
    private static final int MAX_AREAS = 50;

    @Autowired
    private SurveyProjectMapper projectMapper;

    @Override
    public PageResult<SurveyProject> page(PageQuery query, Long orgId, String status, String keyword) {
        String kw = trimToNull(keyword);
        int total = projectMapper.countAll(orgId, trimToNull(status), kw);
        List<SurveyProject> list = projectMapper.selectPage(orgId, trimToNull(status), kw,
                query.getOffset(), query.getPageSize());
        return PageResult.of(total, query, list);
    }

    @Override
    public SurveyProject detail(Long id) {
        if (id == null) {
            throw new BizException(422, "缺少项目 id");
        }
        SurveyProject p = projectMapper.selectById(id);
        if (p == null) {
            throw new BizException(404, "项目不存在或已删除");
        }
        p.setAreaIds(projectMapper.selectAreaIds(id));
        return p;
    }

    @Override
    public List<Map<String, Object>> orgOptions(Long scopeOrgId) {
        return projectMapper.selectOrgOptions(scopeOrgId);
    }

    @Override
    public List<Map<String, Object>> leaderOptions(Long orgId) {
        if (orgId == null) {
            return new ArrayList<>();
        }
        return projectMapper.selectLeaderOptions(orgId);
    }

    @Override
    public List<Map<String, Object>> areaOptions(Long orgId) {
        return projectMapper.selectAreaOptions(orgId);
    }

    @Override
    @Transactional
    public SurveyProject create(SurveyProject form, Long operatorId) {
        if (form == null) {
            throw new BizException(422, "提交内容为空");
        }
        validate(form, null);

        // 编号：没填就自动生成 PRJ-yyyy-NNN；填了就按填的存（但要查重）
        if (trimToNull(form.getProjectCode()) == null) {
            form.setProjectCode(nextCode());
        } else if (projectMapper.countByCode(form.getProjectCode(), null) > 0) {
            throw new BizException(409, "项目编号「" + form.getProjectCode() + "」已被占用，换一个");
        }

        form.setStatus("ACTIVE");
        form.setCreateBy(operatorId);
        form.setDeleted(0);
        projectMapper.insert(form);

        bindAreas(form.getId(), form.getAreaIds(), operatorId);

        log.info("新建项目 id={} code={} name={} org={} areas={} operator={}",
                form.getId(), form.getProjectCode(), form.getProjectName(),
                form.getOrgId(), form.getAreaIds() == null ? 0 : form.getAreaIds().size(), operatorId);
        return detail(form.getId());
    }

    @Override
    @Transactional
    public SurveyProject update(SurveyProject form, Long operatorId) {
        if (form == null || form.getId() == null) {
            throw new BizException(422, "缺少要编辑的项目 id");
        }
        SurveyProject old = detail(form.getId());
        validate(form, old.getId());

        String code = trimToNull(form.getProjectCode());
        if (code == null) {
            // 编辑时不允许把编号清空：作业区、任务都靠它认项目
            code = old.getProjectCode();
        }
        if (!code.equals(old.getProjectCode()) && projectMapper.countByCode(code, old.getId()) > 0) {
            throw new BizException(409, "项目编号「" + code + "」已被占用，换一个");
        }
        form.setProjectCode(code);
        form.setUpdateBy(operatorId);

        // 解绑保护：被移出项目的区域（含其分区）如果已经被野外任务引用，拒绝解绑。
        // 成员8 验收时按 project_area 的有效绑定核验任务，绑定一断，在途任务和历史验收
        // 都会失去项目依据，所以这里必须拦在改库之前。
        List<Long> oldAreaIds = old.getAreaIds() == null
                ? new ArrayList<Long>() : old.getAreaIds();
        List<Long> newAreaIds = form.getAreaIds() == null
                ? new ArrayList<Long>() : form.getAreaIds();
        java.util.Set<Long> keep = new java.util.HashSet<Long>();
        for (Long a : newAreaIds) {
            if (a != null) {
                keep.add(a);
            }
        }
        List<String> blocked = new ArrayList<String>();
        List<Long> removed = new ArrayList<Long>();
        for (Long areaId : oldAreaIds) {
            if (areaId == null || keep.contains(areaId)) {
                continue;
            }
            removed.add(areaId);
            int tasks = projectMapper.countTasksByArea(areaId);
            if (tasks > 0) {
                blocked.add("作业区 id=" + areaId + " 下还有 " + tasks + " 个野外任务");
            }
        }
        if (!blocked.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            for (String s : blocked) {
                if (sb.length() > 0) {
                    sb.append("；");
                }
                sb.append(s);
            }
            throw new BizException(409, "以下区域已被野外任务引用，不能解除与项目的绑定："
                    + sb + "。请先在「野外任务」里处理，或保留该绑定");
        }

        int rows = projectMapper.update(form);
        if (rows == 0) {
            throw new BizException(409, "保存失败：该项目已被删除，请刷新列表后重试");
        }

        // 区域关系以页面提交为准：先全解绑，再按新勾选重建（同一事务内）
        // 注意：deleteProjectAreas 是逻辑删，删完 selectAreaIds 就查不到旧行了，
        // 所以"清 work_area 冗余主项目"必须用删之前取到的 removed，不能事后再查一次。
        projectMapper.deleteProjectAreas(form.getId(), operatorId);
        for (Long areaId : removed) {
            projectMapper.clearAreaMainProject(areaId, form.getId());
        }
        bindAreas(form.getId(), form.getAreaIds(), operatorId);

        log.info("编辑项目 id={} code={} name={} areas={} operator={}",
                form.getId(), form.getProjectCode(), form.getProjectName(),
                form.getAreaIds() == null ? 0 : form.getAreaIds().size(), operatorId);
        return detail(form.getId());
    }

    @Override
    @Transactional
    public SurveyProject changeStatus(Long id, String status, Long operatorId) {
        if (!StatusDict.isValid(StatusDict.PROJECT, status)) {
            throw new BizException(422, "状态不合法：" + status + "，只支持 ACTIVE / INACTIVE");
        }
        SurveyProject old = detail(id);
        if (status.equals(old.getStatus())) {
            throw new BizException(409, "当前已是「" + old.getStatusLabel() + "」，无需重复操作");
        }
        if ("INACTIVE".equals(status)) {
            // 只拦在途任务。提交前是"撤回或结项后再停用"，但原来统计的是全部未删除任务，
            // 已经结项的任务仍会计数，提示语和实现自相矛盾（成员8 对接清单 P2 提的就是这条）。
            int tasks = projectMapper.countActiveTasks(id);
            if (tasks > 0) {
                throw new BizException(409, "该项目下还有 " + tasks
                        + " 个在途任务（未完成或未取消），请先在「野外任务」里结项或取消后再停用项目");
            }
        }
        int rows = projectMapper.updateStatus(id, status, operatorId);
        if (rows == 0) {
            throw new BizException(409, "操作失败：该项目可能已被删除，请刷新列表");
        }
        old.setStatus(status);
        log.info("项目状态变更 id={} code={} {} -> {} operator={}",
                id, old.getProjectCode(), old.getStatus(), status, operatorId);
        return old;
    }

    @Override
    @Transactional
    public void remove(Long id, Long operatorId) {
        SurveyProject old = detail(id);
        int tasks = projectMapper.countTasks(id);
        if (tasks > 0) {
            throw new BizException(409, "该项目下还有 " + tasks
                    + " 个野外任务，不能删除；请先处理任务，或改用「停用」");
        }
        // 先清关联再删项目：project_area 留着会指向不存在的项目
        List<Long> areaIds = projectMapper.selectAreaIds(id);
        projectMapper.deleteProjectAreas(id, operatorId);
        for (Long areaId : areaIds) {
            projectMapper.clearAreaMainProject(areaId, id);
        }
        int rows = projectMapper.softDelete(id, operatorId);
        if (rows == 0) {
            throw new BizException(409, "删除失败：该项目可能已被删除，请刷新列表");
        }
        log.info("删除项目 id={} code={} name={} operator={}", id, old.getProjectCode(), old.getProjectName(), operatorId);
    }

    /* ==================== 内部工具 ==================== */

    /** 绑定区域：逐个插关系 + 补 work_area.project_id（为空时） */
    private void bindAreas(Long projectId, List<Long> areaIds, Long operatorId) {
        if (areaIds == null || areaIds.isEmpty()) {
            return;
        }
        for (Long areaId : areaIds) {
            if (areaId == null) {
                continue;
            }
            projectMapper.insertProjectArea(projectId, areaId, operatorId);
            projectMapper.fillAreaMainProject(areaId, projectId);
        }
    }

    /** 自动编号：PRJ-yyyy-NNN，每年从 001 起 */
    private String nextCode() {
        String year = new SimpleDateFormat("yyyy").format(new Date());
        String prefix = "PRJ-" + year + "-";
        Integer max = projectMapper.selectMaxSeq(prefix);
        int seq = max == null ? 1 : max + 1;
        return prefix + String.format("%03d", seq);
    }

    /** 新建与编辑共用一套校验 */
    private void validate(SurveyProject form, Long excludeId) {
        String name = trim(form.getProjectName());
        if (name.isEmpty()) {
            throw new BizException(422, "请填写项目名称");
        }
        if (name.length() > MAX_NAME) {
            throw new BizException(422, "项目名称不能超过 " + MAX_NAME + " 字");
        }
        form.setProjectName(name);

        String code = trimToNull(form.getProjectCode());
        if (code != null && code.length() > MAX_CODE) {
            throw new BizException(422, "项目编号不能超过 " + MAX_CODE + " 字");
        }
        form.setProjectCode(code);

        if (form.getOrgId() == null) {
            throw new BizException(422, "请选择承担单位");
        }
        // 承担单位必须存在且启用（停用单位不能新开项目）
        boolean orgOk = false;
        for (Map<String, Object> o : projectMapper.selectOrgOptions(null)) {
            Object id = o.get("id");
            if (id != null && String.valueOf(id).equals(String.valueOf(form.getOrgId()))) {
                orgOk = true;
                break;
            }
        }
        if (!orgOk) {
            throw new BizException(422, "承担单位不存在、已停用或已删除，请重新选择");
        }

        // 起止日期：都不空时，结束不能早于开始
        if (form.getStartDate() != null && form.getEndDate() != null
                && form.getEndDate().getTime() < form.getStartDate().getTime()) {
            throw new BizException(422, "结束日期不能早于开始日期");
        }

        String desc = trim(form.getDescription());
        if (desc.length() > MAX_DESC) {
            desc = desc.substring(0, MAX_DESC);
        }
        form.setDescription(desc.isEmpty() ? null : desc);

        // 区域：数量上限 + 必须都属于该项目的承担单位
        List<Long> areaIds = form.getAreaIds();
        if (areaIds != null && areaIds.size() > MAX_AREAS) {
            throw new BizException(422, "一个项目最多绑定 " + MAX_AREAS + " 个作业区");
        }
        if (areaIds != null && !areaIds.isEmpty()) {
            boolean orgOkForArea = false;
            List<Map<String, Object>> orgAreas = projectMapper.selectAreaOptions(form.getOrgId());
            java.util.Set<Long> allowed = new java.util.HashSet<>();
            for (Map<String, Object> a : orgAreas) {
                Object id = a.get("id");
                if (id != null) {
                    allowed.add(Long.valueOf(String.valueOf(id)));
                    orgOkForArea = true;
                }
            }
            if (!orgOkForArea) {
                throw new BizException(422, "所选承担单位下还没有作业区，请先在「作业区」里创建，再回来绑定项目");
            }
            for (Long areaId : areaIds) {
                if (areaId != null && !allowed.contains(areaId)) {
                    throw new BizException(422, "作业区 id=" + areaId + " 不属于该项目的承担单位，请只勾本单位区域");
                }
            }
        }

        // 负责人：可空；填了就必须是该单位的在岗成员
        if (form.getLeaderId() != null) {
            boolean leaderOk = false;
            for (Map<String, Object> u : projectMapper.selectLeaderOptions(form.getOrgId())) {
                Object id = u.get("id");
                if (id != null && String.valueOf(id).equals(String.valueOf(form.getLeaderId()))) {
                    leaderOk = true;
                    break;
                }
            }
            if (!leaderOk) {
                throw new BizException(422, "负责人不是该单位的在岗成员，请从下拉里重新选");
            }
        }
    }

    private String trim(String s) {
        return s == null ? "" : s.trim();
    }

    private String trimToNull(String s) {
        String t = trim(s);
        return t.isEmpty() ? null : t;
    }
}
