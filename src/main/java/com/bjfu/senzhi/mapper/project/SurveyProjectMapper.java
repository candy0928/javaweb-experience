package com.bjfu.senzhi.mapper.project;

import com.bjfu.senzhi.entity.SurveyProject;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 调查项目 Mapper —— 成员7 · 任务包E。
 *
 * <p>项目本身在 {@code survey_project}，与作业区的关系在 {@code project_area}（多对多）。</p>
 */
public interface SurveyProjectMapper {

    /* ==================== 项目 ==================== */

    List<SurveyProject> selectPage(@Param("orgId") Long orgId,
                                   @Param("status") String status,
                                   @Param("keyword") String keyword,
                                   @Param("offset") int offset,
                                   @Param("limit") int limit);

    int countAll(@Param("orgId") Long orgId,
                 @Param("status") String status,
                 @Param("keyword") String keyword);

    SurveyProject selectById(@Param("id") Long id);

    /** 编号查重：uk_project_code 对逻辑删的行同样生效，所以这里不过滤 deleted */
    int countByCode(@Param("code") String code, @Param("excludeId") Long excludeId);

    /** 取某前缀下的最大流水号，用于自动生成 PRJ-2026-00N */
    Integer selectMaxSeq(@Param("prefix") String prefix);

    int insert(SurveyProject form);

    int update(SurveyProject form);

    int updateStatus(@Param("id") Long id, @Param("status") String status, @Param("operatorId") Long operatorId);

    int softDelete(@Param("id") Long id, @Param("operatorId") Long operatorId);

    /* ==================== 下拉数据 ==================== */

    /**
     * 承担单位下拉（只取启用中的单位）。
     *
     * @param orgId 数据范围：null = 全部（超级管理员）；非 null = 只给这一个单位（单位管理者）
     */
    List<Map<String, Object>> selectOrgOptions(@Param("orgId") Long orgId);

    /** 负责人候选：该单位在岗成员；单位没成员时退回"全部可用账号"由服务层决定不查 */
    List<Map<String, Object>> selectLeaderOptions(@Param("orgId") Long orgId);

    /** 作业区候选（只要 AREA 节点，按单位过滤；orgId 为空取全部） */
    List<Map<String, Object>> selectAreaOptions(@Param("orgId") Long orgId);

    /* ==================== 项目-区域关联 ==================== */

    List<Long> selectAreaIds(@Param("projectId") Long projectId);

    int deleteProjectAreas(@Param("projectId") Long projectId, @Param("operatorId") Long operatorId);

    int insertProjectArea(@Param("projectId") Long projectId,
                          @Param("areaId") Long areaId,
                          @Param("operatorId") Long operatorId);

    /** 把区域的"主项目"补上（work_area.project_id 为空时才写，不抢别人的） */
    int fillAreaMainProject(@Param("areaId") Long areaId, @Param("projectId") Long projectId);

    /** 解绑时清掉 work_area.project_id（只在它指向本项目时才清） */
    int clearAreaMainProject(@Param("areaId") Long areaId, @Param("projectId") Long projectId);

    /* ==================== 引用检查 ==================== */

    /** 该项目下未删除的野外任务数量（含已完成/已取消，删除项目时用） */
    int countTasks(@Param("projectId") Long projectId);

    /**
     * 该项目下<b>在途</b>任务数量（不含 COMPLETED / CANCELLED），停用项目时用。
     *
     * <p>停用只影响"还能不能新建任务"，已完成的历史成果不该把项目永久锁死；
     * 删除项目才需要连历史任务一起拦。</p>
     */
    int countActiveTasks(@Param("projectId") Long projectId);

    /**
     * 某作业区<b>及其分区</b>被未删除野外任务引用的数量，用于解除项目-区域绑定前的保护。
     *
     * <p>成员8 的口径是任务 {@code work_area_id} 可以直接引用 ZONE，所以只查
     * {@code work_area_id = areaId} 会漏掉挂在分区上的任务。</p>
     */
    int countTasksByArea(@Param("areaId") Long areaId);

    /** 该项目绑定的作业区数量（只算未删除的） */
    int countAreas(@Param("projectId") Long projectId);
}
