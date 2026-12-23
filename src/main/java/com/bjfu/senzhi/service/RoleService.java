package com.bjfu.senzhi.service;

import java.util.Set;

/**
 * 角色与功能权限（owner：成员1）。
 *
 * <p><b>调用方约定</b>：其他模块<b>禁止直接读写 {@code sys_user_role} 表</b>，
 * 一律通过本接口；专家认证通过时由成员5 调 {@link #grant} 授权 EXPERT 角色。</p>
 *
 * <p><b>事务</b>：实现类写方法标 {@code @Transactional}；{@code grant}/{@code revoke}
 * 必须同时写 {@code sys_user_role} + {@code operation_log} + {@code biz_history}，
 * 三者同一事务。</p>
 */
public interface RoleService {

    /**
     * 是否拥有某角色。
     *
     * @param userId   用户ID，为 null 或用户不存在时返回 {@code false}（不抛异常）
     * @param roleCode USER / EXPERT / FIELD_WORKER / ORG_MANAGER / ADMIN / SUPER_ADMIN
     */
    boolean hasRole(Long userId, String roleCode);

    /** 是否拥有其中任意一个角色（多角色取并集判断用） */
    boolean hasAnyRole(Long userId, String... roleCodes);

    /**
     * 是否拥有某功能权限码（取自 {@code sys_role.perm_flags}，如 IDENTIFY、VERIFY、TASK_MANAGE）。
     * 超级管理员的 {@code *} 视为拥有全部权限。
     */
    boolean hasFunc(Long userId, String permCode);

    /**
     * 在"写事务内"判定权限，并对用户行加锁。
     *
     * <p>与 {@link #hasFunc} 判定规则完全相同，区别是：
     * 执行时会 {@code SELECT ... FOR UPDATE} 锁住该用户行，
     * 因此并发的 grant / revoke 会等待本事务结束后才生效。
     * 用于"权限判定 + 业务写入"必须在同一事务内一致的场景
     * （例如专家答复：撤销 EXPERT 的瞬间不应还能写入答复）。</p>
     *
     * <p><b>必须在已有事务中调用</b>；无事务时锁随语句立即释放，起不到保护作用。</p>
     */
    boolean hasFuncForUpdate(Long userId, String permCode);

    /** 用户当前生效的角色码集合（只含 status='ACTIVE'） */
    Set<String> rolesOf(Long userId);

    /**
     * 登录时可选择的身份（只含 status='ACTIVE'，含超级管理员，按角色 id 排序）。
     * 多身份账号登录时先选身份；未选身份前不建立登录会话。
     */
    java.util.List<com.bjfu.senzhi.dto.RoleOption> loginRolesOf(Long userId);

    /** 用户拥有的全部功能权限码（一次查询）；超管返回包含 "*" */
    java.util.Set<String> allFuncs(Long userId);

    /** 全部可选角色（不含超级管理员） */
    java.util.List<com.bjfu.senzhi.dto.RoleOption> allRoles();

    /** 授权页角色选项：超级管理员登录时才包含 SUPER_ADMIN。 */
    java.util.List<com.bjfu.senzhi.dto.RoleOption> allRoles(boolean includeSuper);

    /**
     * 授予角色。
     *
     * <p><b>幂等</b>：已存在且为 ACTIVE 时直接返回，不报错、不重复写日志。</p>
     * <p><b>禁止</b>：不允许授予 {@code SUPER_ADMIN}（超管只能由初始化脚本创建），
     * 违者抛 {@code BizException(403, "A0202 禁止授予超级管理员")}。</p>
     *
     * @param operatorId 操作人（写日志用），由 Controller 从登录态取，**不接受前端传入**
     * @throws com.bjfu.senzhi.exception.BizException 404 用户/角色不存在；403 禁止授予超管
     */
    void grant(Long userId, String roleCode, Long operatorId);

    /**
     * 撤销角色（status 置 REVOKED，不删除记录，保留授权历史）。
     *
     * <p><b>幂等</b>：已是 REVOKED 时直接返回。</p>
     * <p><b>保护</b>：撤销后若该用户是最后一个有效超级管理员，抛
     * {@code BizException(409, "A0302 禁止操作最后一个有效超级管理员")}。</p>
     *
     * @param reason 撤销原因，必填（写 biz_history）
     */
    void revoke(Long userId, String roleCode, Long operatorId, String reason);
}
