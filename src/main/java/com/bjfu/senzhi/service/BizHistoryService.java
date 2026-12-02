package com.bjfu.senzhi.service;

/**
 * 业务状态历史（owner：成员1）。
 *
 * <p><b>与 operation_log 的区别</b></p>
 * <ul>
 *   <li>{@code operation_log}：谁做了什么操作（由 AOP 自动记录，只记动作与结果）</li>
 *   <li>{@code biz_history}：某个业务对象的状态**从什么变成什么**、为什么变
 *       （必须由业务代码显式调用，因为只有业务知道"为什么"）</li>
 * </ul>
 *
 * <p><b>调用方</b>：所有会改状态的模块（成员2/5/6/7/8）。不写 biz_history 的状态变更
 * 视为不完整，验收会查。</p>
 */
public interface BizHistoryService {

    /**
     * 记录一次状态流转。
     *
     * <p>与业务操作处于<b>同一事务</b>：业务回滚则历史也回滚（不应留下"状态变了但业务没成"的假记录）。</p>
     *
     * @param objType      对象类型，用本接口的 OBJ_* 常量，统一大写；白名单见《状态字典.md》第 8 节：OBSERVATION / POST / FIELD_TASK / EXPERT_QUESTION /
     *                     SPECIES / SAMPLE / IDENTIFY_TASK / EXPERT_PROFILE
     * @param objId        对象主键
     * @param oldStatus    变更前状态（新建时传 null）
     * @param newStatus    变更后状态
     * @param execIdentity 本次以哪个身份操作（一人多角色时必须区分，如 "ADMIN" / "EXPERT"）；
     *                     实际操作人由实现类从登录态取，**不接受前端传入**
     * @param reason       原因：退回/下架/拒收/取消等必填，其余可空
     */
    // 业务对象类型（obj_type）——新增对象类型必须在这里登记，并同步《状态字典.md》第 8 节
    String OBJ_OBSERVATION = "OBSERVATION";
    String OBJ_POST = "POST";
    String OBJ_FIELD_TASK = "FIELD_TASK";
    String OBJ_EXPERT_QUESTION = "EXPERT_QUESTION";
    String OBJ_EXPERT_PROFILE = "EXPERT_PROFILE";
    String OBJ_SYS_USER = "SYS_USER";
    String OBJ_USER_ROLE = "USER_ROLE";
    String OBJ_WORK_AREA = "WORK_AREA";       // 成员7 裁定新增
    String OBJ_PROJECT = "PROJECT";           // 成员7 裁定新增
    String OBJ_SURVEY_SITE = "SURVEY_SITE";
    String OBJ_REPORT = "REPORT";             // 举报受理/结案，成员6 裁定新增

    void record(String objType, Long objId, String oldStatus, String newStatus,
                String execIdentity, String reason);

    /**
     * 便捷写法：只关心状态变化且无原因。
     */
    void record(String objType, Long objId, String oldStatus, String newStatus);
}
