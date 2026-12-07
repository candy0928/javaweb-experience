package com.bjfu.senzhi.mapper;

import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/** RBAC 五表：身份 ↔ 权限（sys_role_func / sys_func）。 */
public interface RoleFuncMapper {
    List<Map<String, Object>> listFuncs();
    List<Map<String, Object>> listRoleFuncs(@Param("roleId") Long roleId);
    List<Map<String, Object>> listRolesWithCount();
    int insert(@Param("roleId") Long roleId, @Param("funcId") Long funcId);
    int deleteByRole(@Param("roleId") Long roleId);
    Long findFuncId(@Param("code") String code);
}
