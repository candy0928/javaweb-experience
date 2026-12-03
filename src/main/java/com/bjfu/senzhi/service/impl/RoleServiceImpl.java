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
        List<String> flags = roleMapper.selectPermFlags(userId);
        if (flags == null || flags.isEmpty()) {
            return false;
        }
        for (String flagsOfRole : flags) {
            if (flagsOfRole == null) {
                continue;
            }
            for (String one : flagsOfRole.split(",")) {
                String trimmed = one.trim();
                if ("*".equals(trimmed) || permCode.equals(trimmed)) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public Set<String> rolesOf(Long userId) {
        if (userId == null) {
            return Collections.emptySet();
        }
        List<String> codes = roleMapper.selectRoleCodes(userId);
        return (codes == null) ? Collections.<String>emptySet() : new HashSet<String>(codes);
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
        List<String> flags = roleMapper.selectPermFlags(userId);
        if (flags == null) {
            return result;
        }
        for (String flagsOfRole : flags) {
            if (flagsOfRole == null) {
                continue;
            }
            for (String one : flagsOfRole.split(",")) {
                String trimmed = one.trim();
                if (!trimmed.isEmpty()) {
                    result.add(trimmed);
                }
            }
        }
        return result;
    }

    @Override
    public List<com.bjfu.senzhi.dto.RoleOption> allRoles() {
        return roleMapper.selectAllRoles();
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
        if (SUPER_ADMIN.equals(roleCode)) {
            throw new BizException(403, "A0202 禁止授予超级管理员");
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

        int before = roleMapper.countUserRole(userId, roleCode);
        roleMapper.upsertUserRole(userId, roleId, operatorId);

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
        Long roleId = roleMapper.selectRoleIdByCode(roleCode);
        roleMapper.revokeUserRole(userId, roleId, operatorId);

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
