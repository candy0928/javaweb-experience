package com.bjfu.senzhi.mapper;

import com.bjfu.senzhi.entity.SysOrg;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 单位 Mapper（成员7）。SQL 写在 {@code resources/mybatis/mapper/OrgMapper.xml}。
 *
 * <p>只读写 {@code sys_org}，外加两个只读的 COUNT（成员数 / 作业区数），
 * 用来在列表页显示"这个单位下有多少人、多少区域"，也用于停用前的一致性检查。</p>
 */
public interface OrgMapper {

    /**
     * 分页查询单位（新建的排前面）。
     *
     * @param orgId 数据范围：null = 全部（超级管理员）；非 null = 只查这个单位（单位管理者）
     */
    List<SysOrg> selectPage(@Param("offset") int offset, @Param("limit") int limit,
                            @Param("orgId") Long orgId,
                            @Param("keyword") String keyword,
                            @Param("status") String status);

    /** 单位总数（分页用），参数含义同 {@link #selectPage} */
    int countAll(@Param("orgId") Long orgId,
                 @Param("keyword") String keyword,
                 @Param("status") String status);

    /**
     * 登录用户当前在岗的单位 id。
     *
     * <p>口径（组长 2026-12-04 裁定）：</p>
     * <pre>
     * SELECT org_id FROM sys_org_member
     * WHERE user_id = ? AND status = 'ACTIVE' LIMIT 1
     * </pre>
     *
     * <p>一个用户可能挂多个单位，这里先取一条；将来要多单位再改成 IN 查询。</p>
     */
    Long selectActiveOrgId(@Param("userId") Long userId);

    /** 按主键查（编辑页回显） */
    SysOrg selectById(@Param("id") Long id);

    /**
     * 同名的未删除单位有几条。
     *
     * <p>{@code sys_org} 上有 {@code UNIQUE KEY uk_org_name(org_name)}，逻辑删除的行
     * 同样占着这个唯一键，所以这里<b>不</b>带 {@code deleted=0}，和唯一键口径保持一致。</p>
     *
     * @param excludeId 编辑时把自己排除掉，避免"没改名也报重复"
     */
    int countByName(@Param("orgName") String orgName, @Param("excludeId") Long excludeId);

    /**
     * 单位编号重复计数。
     *
     * <p>{@code sys_org} 上没有 org_code 的唯一键，只能靠服务端在保存前查一次；
     * 这里带 {@code deleted=0}：逻辑删除的单位不再占用旧编号，方便重新启用同名编号。</p>
     */
    int countByCode(@Param("orgCode") String orgCode, @Param("excludeId") Long excludeId);

    /** 该单位下未删除的作业区（node_type='AREA'）数量 */
    int countAreas(@Param("orgId") Long orgId);

    /** 该单位下仍在启用状态的作业区数量（停用单位前的一致性检查） */
    int countActiveAreas(@Param("orgId") Long orgId);

    /** 新增单位，主键回填到 {@code org.id} */
    int insert(SysOrg org);

    /** 修改单位（名称 / 编号 / 简介 / 联系方式），不改状态 */
    int update(SysOrg org);

    /** 只改状态（启用 / 停用） */
    int updateStatus(@Param("id") Long id, @Param("status") String status,
                     @Param("operatorId") Long operatorId);
}
