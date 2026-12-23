package com.bjfu.senzhi.mapper;

import com.bjfu.senzhi.dto.RoleOption;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 角色与授权 SQL（owner：成员1） */
public interface RoleMapper {

    /** 全部可选角色（不含超管，超管只由初始化脚本创建） */
    List<RoleOption> selectAllRoles();

    /** 角色下拉：includeSuper=true 时包含 SUPER_ADMIN（仅超管可见）。 */
    List<RoleOption> selectGrantableRoles(@Param("includeSuper") boolean includeSuper);

    /** 用户当前生效的角色码（status='ACTIVE'） */
    List<String> selectRoleCodes(@Param("userId") Long userId);

    /** 登录时可选的生效身份（含超级管理员，按角色 id 排序） */
    List<RoleOption> selectUserRoles(@Param("userId") Long userId);

    /** 指定身份的功能权限码（登录时选定身份后，权限只取该身份） */
    List<String> selectFuncCodesByRole(@Param("userId") Long userId, @Param("roleCode") String roleCode);

    /** 用户的有效功能权限串（多个角色用逗号拼接；超管为 *） */
    List<String> selectPermFlags(@Param("userId") Long userId);

    /** RBAC 五表：按 人员-身份-权限 关联查询权限码。 */
    List<String> selectFuncCodes(@Param("userId") Long userId);

    /** 是否拥有超级管理员身份（is_super=1）。 */
    int countSuperRole(@Param("userId") Long userId);

    /**
     * 锁定用户行（SELECT ... FOR UPDATE）。
     *
     * <p>用于权限判定的并发保护：授权/撤销与业务写事务争同一把行锁，
     * 保证"判定通过"到"写入提交"之间权限不会被悄悄改掉。</p>
     */
    Long lockUserRow(@Param("userId") Long userId);

    /** 某用户是否拥有指定角色（>0 表示有） */
    int countUserRole(@Param("userId") Long userId, @Param("roleCode") String roleCode);

    /** 有效超级管理员数量（is_super=1 且账号 ENABLED 且角色 ACTIVE） */
    int countEnabledSuperAdmins();

    /** 按角色码查角色ID，不存在返回 null */
    Long selectRoleIdByCode(@Param("roleCode") String roleCode);

    /** 授权：存在则恢复为 ACTIVE，不存在则插入（唯一键 user_id+role_id） */
    int upsertUserRole(@Param("userId") Long userId,
                       @Param("roleId") Long roleId,
                       @Param("operatorId") Long operatorId);

    /** 撤销角色：置 REVOKED 并记录撤销人/时间 */
    int revokeUserRole(@Param("userId") Long userId,
                       @Param("roleId") Long roleId,
                       @Param("operatorId") Long operatorId);
}
