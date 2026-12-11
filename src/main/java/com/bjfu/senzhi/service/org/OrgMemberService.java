package com.bjfu.senzhi.service.org;

import com.bjfu.senzhi.entity.SysOrgMember;

import java.util.List;

/**
 * 单位成员管理（成员7）。
 *
 * <p>职责边界：管的是「谁在这个单位、担什么职务」，
 * <b>不管</b>「这个人有什么系统权限」——权限来自 {@code sys_user_role}（成员1 的领域）。
 * 所以职务（{@code duty}）是自由文本，写"单位管理者"不会自动给 {@code ORG_MANAGER} 角色。</p>
 *
 * <p>三条硬规则：</p>
 * <ol>
 *   <li>同一个人在同一单位只有一行（唯一键 {@code uk_org_member}）；
 *       离岗后再加入是<b>恢复</b>原行，不新插</li>
 *   <li>"移出"= {@code status='LEFT'}，物理行保留（成员关系属于审计信息）</li>
 *   <li>单位不能没有管理者：移出最后一个在岗"单位管理者"要拒绝（409）</li>
 * </ol>
 */
public interface OrgMemberService {

    /** 某单位的成员名单（含已离岗，便于回看历史） */
    List<SysOrgMember> members(Long orgId);

    /**
     * 单条成员记录（含 {@code orgId}，供 Controller 做数据范围校验）。
     *
     * <p>改职务、移出这两个入口只有 {@code memberId}、没有 {@code orgId}，
     * 必须先取到记录所属单位，才能判断当前登录人有没有资格操作。</p>
     */
    SysOrgMember detail(Long memberId);

    /** 可加入的候选人（账号启用、未在本单位在岗），keyword 可为空 */
    List<SysOrgMember> candidates(Long orgId, String keyword);

    /**
     * 加入单位。
     *
     * <p>若该用户曾在本单位（LEFT / 逻辑删过），走恢复：状态改回 ACTIVE、刷新加入时间；
     * 否则插一行新记录。</p>
     */
    SysOrgMember add(Long orgId, Long userId, String duty, Long operatorId);

    /** 改职务（不影响登录权限，只影响展示与统计） */
    SysOrgMember updateDuty(Long memberId, String duty, Long operatorId);

    /** 移出单位（置 LEFT）。最后一个在岗单位管理者不允许移出 */
    SysOrgMember remove(Long memberId, Long operatorId);
}
