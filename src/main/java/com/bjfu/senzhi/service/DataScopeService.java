package com.bjfu.senzhi.service;

import com.bjfu.senzhi.exception.BizException;

/**
 * 数据范围（成员7）—— 2026-12-04 组长裁定第 2 条：单位管理者只能看/改本单位数据。
 *
 * <p>依据任务书第 91 行："超级管理员具备所有功能及全系统数据范围，
 * 其他账号仍遵守本人、本单位或所授范围"。</p>
 *
 * <p><b>三层校验的最后一层就在这里</b>：菜单按权限隐藏（第一层）、
 * 按钮按权限显隐（第二层）都只影响"看不看得见"，
 * 真正决定"能不能拿到数据"的必须是接口里的这次判断。</p>
 *
 * <p>判定顺序固定为：未登录 401 → 超管放行 → 无功能权限 403 → 无归属单位 403 → 只给本单位。</p>
 *
 * <p>口径：一个用户可以挂在多个单位（{@code sys_org_member} 多行），
 * 当前先取一条 {@code status='ACTIVE'} 的；将来要多单位再改成 IN 查询，
 * 调用方拿到的仍是"范围"这个概念，不用跟着改。</p>
 */
public interface DataScopeService {

    /** 是否超级管理员（{@code SUPER_ADMIN} 角色，perm_flags 是 {@code *}） */
    boolean isSuperAdmin(Long userId);

    /**
     * 是否「超级管理员或系统管理员」。
     *
     * <p>凡是按全局范围处理的地方都调这一个，<b>不要在调用方自己写
     * {@code hasRole(userId, "ADMIN")}</b>——那样一旦加第三种管理员角色，
     * 就会散出第二个、第三个口径，按钮显隐和接口授权也会跟着不一致。</p>
     *
     * <p>注意：这只回答"按不按全局范围算"，不回答"能不能进这个模块"。
     * 能不能进仍由入口的 {@code requireFunc} + 功能位决定。</p>
     */
    boolean isAdminOrSuper(Long userId);

    /** 当前用户所在单位 id；没挂单位返回 null */
    Long orgIdOf(Long userId);

    /**
     * 求"可读范围"：返回 {@code null} 表示全量（超管），返回具体 orgId 表示只能看这个单位。
     *
     * @param permCode 该模块的功能权限码，无权限直接 403
     * @throws BizException 401 未登录 / 403 无权限或无归属单位
     */
    Long readScope(Long userId, String permCode);

    /**
     * 写操作前校验"目标单位是否本单位"：超管放行，其他人目标不等于本单位直接 403。
     *
     * <p>注意传的是<b>目标数据所属的单位</b>，不是操作人的单位；
     * 编辑/停用/删除这类按 id 操作的接口，必须先查出来再校验，不能信前端传的值。</p>
     */
    void requireSameOrg(Long userId, Long targetOrgId);

    /**
     * 写操作前校验"提交的单位字段是否本单位"：用于新建时防止把项目挂到别人单位下。
     *
     * <p>和 {@link #requireSameOrg} 的区别只是报错文案更贴近"提交内容"。</p>
     */
    void requireSubmitOrg(Long userId, Long submitOrgId);
}
