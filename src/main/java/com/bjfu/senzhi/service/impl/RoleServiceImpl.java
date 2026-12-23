package com.bjfu.senzhi.service.impl;

import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.OperationLogMapper;
import com.bjfu.senzhi.mapper.RoleMapper;
import com.bjfu.senzhi.mapper.UserMapper;
import com.bjfu.senzhi.service.BizHistoryService;
import com.bjfu.senzhi.service.RoleService;
import com.bjfu.senzhi.util.CurrentUser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 角色与功能权限实现（owner：成员1） */
@Service
public class RoleServiceImpl implements RoleService {

    private static final Logger log = LoggerFactory.getLogger(RoleServiceImpl.class);

    private static final String SUPER_ADMIN = "SUPER_ADMIN";
    /** 登录时选定的身份（会话属性）；未设置时保持旧的“多身份并集”口径（非 Web 调用/旧测试）。 */
    private static final String ACTIVE_ROLE_KEY = "loginActiveRole";

    /** 当前请求的会话里是否已选定身份；只有动作人本人且会话有该属性时才裁剪。 */
    private static String activeRole(Long userId) {
        if (userId == null) {
            return null;
        }
        try {
            SysUser current = CurrentUser.get();
            if (current == null || current.getId() == null || !userId.equals(current.getId())) {
                return null;
            }
            org.springframework.web.context.request.RequestAttributes attrs =
                    org.springframework.web.context.request.RequestContextHolder.getRequestAttributes();
            if (!(attrs instanceof org.springframework.web.context.request.ServletRequestAttributes)) {
                return null;
            }
            javax.servlet.http.HttpSession session = ((org.springframework.web.context.request.ServletRequestAttributes) attrs)
                    .getRequest().getSession(false);
            Object value = session == null ? null : session.getAttribute(ACTIVE_ROLE_KEY);
            return value instanceof String ? (String) value : null;
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    private Set<String> unscopedRoles(Long userId) {
        List<String> codes = roleMapper.selectRoleCodes(userId);
        return (codes == null) ? Collections.<String>emptySet() : new HashSet<String>(codes);
    }

    @Autowired
    private RoleMapper roleMapper;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private OperationLogMapper operationLogMapper;
    @Autowired
    private BizHistoryService bizHistoryService;

    @Override
    public boolean hasRole(Long userId, String roleCode) {
        if (userId == null || roleCode == null || roleCode.isEmpty()) {
            return false;
        }
        String active = activeRole(userId);
        if (active != null) {
            return active.equals(roleCode) && unscopedRoles(userId).contains(roleCode);
        }
        return roleMapper.countUserRole(userId, roleCode) > 0;
    }

    @Override
    public boolean hasAnyRole(Long userId, String... roleCodes) {
        if (userId == null || roleCodes == null) {
            return false;
        }
        for (String code : roleCodes) {
            if (hasRole(userId, code)) {
                return true;
            }
        }
        return false;
    }

    @Override
    @Transactional
    public boolean hasFuncForUpdate(Long userId, String permCode) {
        if (userId == null) {
            return false;
        }
        // 锁用户行：与 grant / revoke 互斥，保证判定到提交之间权限不变
        roleMapper.lockUserRow(userId);
        return hasFunc(userId, permCode);
    }

    @Override
    public boolean hasFunc(Long userId, String permCode) {
        if (userId == null || permCode == null || permCode.isEmpty()) {
            return false;
        }
        // 登录时选了身份：只按该身份的权限判定（避免“普通用户 + 超管”同时拿到超管权限）
        if (activeRole(userId) != null) {
            Set<String> scoped = allFuncs(userId);
            return scoped.contains("*") || scoped.contains(permCode);
        }
        // RBAC 五表：人员 → 身份 → 权限（sys_role_func / sys_func）；超管走 is_super
        if (roleMapper.countSuperRole(userId) > 0) {
            return true;
        }
        List<String> codes = roleMapper.selectFuncCodes(userId);
        return codes != null && codes.contains(permCode);
    }

    @Override
    public Set<String> rolesOf(Long userId) {
        if (userId == null) {
            return Collections.emptySet();
        }
        Set<String> all = unscopedRoles(userId);
        String active = activeRole(userId);
        if (active != null) {
            Set<String> scoped = new HashSet<String>();
            if (all.contains(active)) {
                scoped.add(active);
            }
            return scoped;
        }
        return all;
    }

    @Override
    public java.util.List<com.bjfu.senzhi.dto.RoleOption> loginRolesOf(Long userId) {
        if (userId == null) {
            return Collections.emptyList();
        }
        List<com.bjfu.senzhi.dto.RoleOption> roles = roleMapper.selectUserRoles(userId);
        return roles == null ? Collections.<com.bjfu.senzhi.dto.RoleOption>emptyList() : roles;
    }


    /** 角色级别：数值越大越高；用于"不能授予同级或更高级角色" */
    private static int levelOf(String roleCode) {
        if (SUPER_ADMIN.equals(roleCode)) return 100;
        if ("ADMIN".equals(roleCode)) return 80;
        if ("ORG_MANAGER".equals(roleCode)) return 60;
        if ("EXPERT".equals(roleCode)) return 50;
        if ("FIELD_WORKER".equals(roleCode)) return 40;
        if ("USER".equals(roleCode)) return 10;
        return 0;
    }

    /** 操作人拥有的最高角色级别 */
    private int maxLevelOf(Long userId) {
        int max = 0;
        for (String code : rolesOf(userId)) {
            max = Math.max(max, levelOf(code));
        }
        return max;
    }

    @Override
    public Set<String> allFuncs(Long userId) {
        Set<String> result = new HashSet<String>();
        if (userId == null) {
            return result;
        }
        String active = activeRole(userId);
        if (active != null) {
            // 登录身份失效（如角色被撤销）时不再给任何权限
            if (!unscopedRoles(userId).contains(active)) {
                return result;
            }
            if (SUPER_ADMIN.equals(active) && roleMapper.countSuperRole(userId) > 0) {
                result.add("*");
                return result;
            }
            List<String> codes = roleMapper.selectFuncCodesByRole(userId, active);
            if (codes != null) {
                result.addAll(codes);
            }
            return result;
        }
        if (roleMapper.countSuperRole(userId) > 0) {
            result.add("*");
            return result;
        }
        List<String> codes = roleMapper.selectFuncCodes(userId);
        if (codes != null) {
            result.addAll(codes);
        }
        return result;
    }

    @Override
    public List<com.bjfu.senzhi.dto.RoleOption> allRoles() {
        return roleMapper.selectAllRoles();
    }

    @Override
    public List<com.bjfu.senzhi.dto.RoleOption> allRoles(boolean includeSuper) {
        return roleMapper.selectGrantableRoles(includeSuper);
    }

    @Override
    @Transactional
    public void grant(Long userId, String roleCode, Long operatorId) {
        if (userId != null) {
            roleMapper.lockUserRow(userId);   // 与 hasFuncForUpdate 争同一把锁
        }
        if (userId == null) {
            throw new BizException(422, "缺少用户ID");
        }
        if (roleCode == null || roleCode.trim().isEmpty()) {
            throw new BizException(422, "缺少角色码");
        }
        if (SUPER_ADMIN.equals(roleCode) && !hasRole(operatorId, SUPER_ADMIN)) {
            throw new BizException(403, "A0202 只有超级管理员可以授予超级管理员");
        }
        if (operatorId != null && operatorId.equals(userId)) {
            throw new BizException(403, "A0203 不能修改自己的角色");
        }
        // 只能授予比自己级别低的角色，防止同级/向上提权
        if (operatorId != null) {
            int operatorLevel = maxLevelOf(operatorId);
            if (operatorLevel != 100 && levelOf(roleCode) >= operatorLevel) {
                throw new BizException(403, "A0204 不能授予与自己同级或更高的角色");
            }
        }

        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(404, "用户不存在");
        }
        Long roleId = roleMapper.selectRoleIdByCode(roleCode);
        if (roleId == null) {
            throw new BizException(404, "角色不存在：" + roleCode);
        }

        int before = roleMapper.countUserRole(userId, roleCode);//判断是不是首次授权
        roleMapper.upsertUserRole(userId, roleId, operatorId);//授予角色

        if (before == 0) {
            audit(operatorId, "GRANT", "为用户 " + user.getAccount() + " 授予角色 " + roleCode);
            bizHistoryService.record("USER_ROLE", userId, null, "ACTIVE", "ADMIN", "授予 " + roleCode);
            log.info("授权成功 operatorId={} userId={} role={}", operatorId, userId, roleCode);
        } else {
            log.info("授权幂等：用户 {} 已拥有角色 {}，不重复写入", userId, roleCode);
        }
    }

    @Override
    @Transactional
    public void revoke(Long userId, String roleCode, Long operatorId, String reason) {
        if (userId != null) {
            roleMapper.lockUserRow(userId);   // 与 hasFuncForUpdate 争同一把锁
        }
        if (userId == null || roleCode == null) {
            throw new BizException(422, "缺少用户ID或角色码");
        }
        if (reason == null || reason.trim().isEmpty()) {
            throw new BizException(422, "请填写撤销原因");
        }
        if (operatorId != null && operatorId.equals(userId)) {
            throw new BizException(403, "A0203 不能修改自己的角色");
        }
        if (operatorId != null) {
            int operatorLevel = maxLevelOf(operatorId);
            if (operatorLevel != 100 && levelOf(roleCode) >= operatorLevel) {
                throw new BizException(403, "A0205 不能撤销与自己同级或更高的角色");
            }
        }
        if (!hasRole(userId, roleCode)) {
            return; // 幂等：本来就没有
        }
        if (SUPER_ADMIN.equals(roleCode) && roleMapper.countEnabledSuperAdmins() <= 1) {
            throw new BizException(409, "A0302 禁止操作最后一个有效超级管理员");
        }
        Long roleId = roleMapper.selectRoleIdByCode(roleCode);//查角色id
        roleMapper.revokeUserRole(userId, roleId, operatorId);//执行撤销

        audit(operatorId, "REVOKE", "撤销用户 " + userId + " 的角色 " + roleCode + "，原因：" + reason);
        bizHistoryService.record("USER_ROLE", userId, "ACTIVE", "REVOKED", "ADMIN", reason);
        log.info("撤销角色 operatorId={} userId={} role={} reason={}", operatorId, userId, roleCode, reason);
    }

    private void audit(Long operatorId, String action, String targetDesc) {
        try {
            operationLogMapper.insert(operatorId, "ADMIN", "ROLE", action, targetDesc,
                    "SUCCESS", null, CurrentUser.clientIp());
        } catch (Exception e) {
            log.warn("写操作日志失败（不影响业务）：{}", e.getMessage());
        }
    }
}
