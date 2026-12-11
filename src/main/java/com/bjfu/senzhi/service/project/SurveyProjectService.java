package com.bjfu.senzhi.service.project;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.entity.SurveyProject;

import java.util.List;
import java.util.Map;

/**
 * 调查项目 Service —— 成员7 · 任务包E。
 *
 * <p>四条业务规则（写进 javadoc 是为了答辩时能直接指）：</p>
 * <ol>
 *   <li><b>项目必须挂在启用中的单位下</b>：org_id 必须存在且 status=ACTIVE，停用单位不能新开项目。</li>
 *   <li><b>区域必须属于该项目的承担单位</b>：project_area 里绑的区域，org_id 要和项目一致，
 *       不能把甲单位的区域挂到乙单位的项目上。</li>
 *   <li><b>有野外任务不能删</b>：field_task 有引用时只能停用，不能物理/逻辑删（保护历史任务与验收单）。</li>
 *   <li><b>有未完成任务不能停用</b>：项目一停，作业人员就看不到任务了，所以要先处理任务。</li>
 * </ol>
 */
public interface SurveyProjectService {

    PageResult<SurveyProject> page(PageQuery query, Long orgId, String status, String keyword);

    /** 详情，带已绑定区域 id 列表 */
    SurveyProject detail(Long id);

    /**
     * 承担单位下拉。
     *
     * @param scopeOrgId 数据范围：null = 全部（超级管理员）；非 null = 只给本单位（单位管理者，
     *                   组长 2026-12-04 裁定第 2 条：单位管理者只能操作本单位数据）
     */
    List<Map<String, Object>> orgOptions(Long scopeOrgId);

    List<Map<String, Object>> leaderOptions(Long orgId);

    List<Map<String, Object>> areaOptions(Long orgId);

    SurveyProject create(SurveyProject form, Long operatorId);

    SurveyProject update(SurveyProject form, Long operatorId);

    SurveyProject changeStatus(Long id, String status, Long operatorId);

    /** 逻辑删；有野外任务引用时抛 409 */
    void remove(Long id, Long operatorId);
}
