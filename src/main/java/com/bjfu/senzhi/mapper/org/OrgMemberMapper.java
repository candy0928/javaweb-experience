package com.bjfu.senzhi.mapper.org;

import com.bjfu.senzhi.entity.SysOrgMember;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 单位成员 Mapper（成员7）。SQL 在 {@code resources/mybatis/mapper/OrgMemberMapper.xml}。
 *
 * <p>写入只碰 {@code sys_org_member}；对 {@code sys_user} 只做<b>只读</b> JOIN / 查询
 * （账号与密码归成员1，成员7 不改用户表）。</p>
 */
public interface OrgMemberMapper {

    /** 某单位的全部成员（含已离岗，按 在岗优先 / 加入时间 排序） */
    List<SysOrgMember> selectByOrg(@Param("orgId") Long orgId);

    /** 按主键查（改职务 / 移出前定位） */
    SysOrgMember selectById(@Param("id") Long id);

    /**
     * 查这条"单位 + 用户"关系是否存在（含已离岗、含已逻辑删）。
     *
     * <p>唯一键 {@code uk_org_member(org_id,user_id)} 对已删行同样生效，
     * 所以这里<b>不过滤</b> deleted，才能判断该"恢复"还是该"插入"。</p>
     */
    SysOrgMember selectByOrgAndUser(@Param("orgId") Long orgId, @Param("userId") Long userId);

    /**
     * 该用户是否可用（存在、未删、账号启用）。加入前必查：
     * sys_org_member 没有物理外键，不查就会插进一条"指向不存在用户"的孤儿行，
     * 而且因为 JOIN 的关系在页面上还看不见，最难排查。
     */
    int countUsableUser(@Param("userId") Long userId);

    /** 单位下仍在岗的"单位管理者"人数（保护：最后一个不能移出） */
    int countActiveManagers(@Param("orgId") Long orgId);

    /** 插入成员关系，主键回填 */
    int insert(SysOrgMember member);

    /** 改职务 */
    int updateDuty(@Param("id") Long id, @Param("duty") String duty, @Param("operatorId") Long operatorId);

    /** 改状态（ACTIVE 复岗 / LEFT 离岗），同时清逻辑删标记（重新加入时要用） */
    int updateStatus(@Param("id") Long id, @Param("status") String status,
                     @Param("operatorId") Long operatorId);

    /**
     * 可加入本单位的候选人：账号启用、未删、且当前<b>不在</b>本单位在岗名单里。
     *
     * <p>已离岗（LEFT）的人也会出现在候选里——前端会标"曾在本单位"，加入时走恢复而不是新增。</p>
     */
    List<SysOrgMember> selectCandidates(@Param("orgId") Long orgId, @Param("keyword") String keyword);

    /**
     * 该用户在其他单位在岗的行数。
     *
     * <p>下拉里已经过滤掉这类人，但接口不能只靠下拉——
     * 直接 POST 一个在别的单位在岗的 userId 也要被拦住。</p>
     */
    int countActiveInOtherOrg(@Param("userId") Long userId, @Param("orgId") Long orgId);
}
