package com.bjfu.senzhi.service.impl;

import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.org.OrgMapper;
import com.bjfu.senzhi.service.DataScopeService;
import com.bjfu.senzhi.service.RoleService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * 数据范围实现（成员7）。
 *
 * <p>只读 {@code sys_org_member} 判断归属，不写任何表；角色判定全部走 {@link RoleService}，
 * 不直接读 {@code sys_user_role}（那是成员1 的口子）。</p>
 */
@Service
public class DataScopeServiceImpl implements DataScopeService {

    private static final Logger log = LoggerFactory.getLogger(DataScopeServiceImpl.class);

    private static final String ROLE_SUPER_ADMIN = "SUPER_ADMIN";

    /** 系统管理员：任务书 8(1) 要求其"维护单位"，因此单位域给全局可见；项目/区域仍无授权 */
    private static final String ROLE_ADMIN = "ADMIN";

    /** 系统管理员可全局访问的单位域功能位 */
    private static final String PERM_ORG = "ORG_MEMBER";

    @Autowired
    private RoleService roleService;

    @Autowired
    private OrgMapper orgMapper;

    @Override
    public boolean isSuperAdmin(Long userId) {
        return userId != null && roleService.hasRole(userId, ROLE_SUPER_ADMIN);
    }

    @Override
    public boolean isAdminOrSuper(Long userId) {
        if (userId == null) {
            return false;
        }
        return roleService.hasRole(userId, ROLE_SUPER_ADMIN)
                || roleService.hasRole(userId, ROLE_ADMIN);
    }

    @Override
    public Long orgIdOf(Long userId) {
        if (userId == null) {
            return null;
        }
        return orgMapper.selectActiveOrgId(userId);
    }

    @Override
    public Long readScope(Long userId, String permCode) {
        if (userId == null) {
            throw new BizException(401, "登录已失效，请重新登录");
        }
        // 顺序固定为「有没有这个功能位 → 看多大范围」：
        // 功能位是唯一开关，角色只用来放宽范围。反过来先判角色，
        // 就会出现"角色在、功能位被撤"时仍然放行的隐性授权。
        if (!roleService.hasFunc(userId, permCode)) {
            throw new BizException(403, "没有权限查看该模块（缺少 " + permCode + "）");
        }
        if (isSuperAdmin(userId)) {
            return null;
        }
        if (PERM_ORG.equals(permCode) && isAdminOrSuper(userId)) {
            return null;   // 系统管理员维护所有单位（任务书 8(1)），单位域范围放宽为全局
                           // 注意只有单位域这样；项目/区域没有给管理员授权，入口的功能位会先拦住
        }
        Long orgId = orgIdOf(userId);
        if (orgId == null) {
            throw new BizException(403, "当前账号没有归属单位，无法查看该模块数据，请联系管理员分配单位");
        }
        return orgId;
    }

    @Override
    public void requireSameOrg(Long userId, Long targetOrgId) {
        if (userId == null) {
            throw new BizException(401, "登录已失效，请重新登录");
        }
        if (isAdminOrSuper(userId)) {
            // 超管与系统管理员在这里放行；但"能不能进到这个 Controller"仍由入口的功能位决定，
            // 系统管理员当前只有 ORG_MEMBER，所以项目/区域他根本进不来，谈不上全局可见
            return;
        }
        Long mine = orgIdOf(userId);
        if (mine == null) {
            throw new BizException(403, "当前账号没有归属单位，无法操作该数据");
        }
        if (targetOrgId == null || !mine.equals(targetOrgId)) {
            log.info("数据范围拦截 userId={} 本单位={} 目标单位={}", userId, mine, targetOrgId);
            throw new BizException(403, "只能操作本单位的数据（本单位 id=" + mine + "）");
        }
    }

    @Override
    public void requireSubmitOrg(Long userId, Long submitOrgId) {
        if (userId == null) {
            throw new BizException(401, "登录已失效，请重新登录");
        }
        if (isAdminOrSuper(userId)) {
            // 同上：放行只代表不受"本单位"限制，不代表有该模块的功能位
            return;
        }
        Long mine = orgIdOf(userId);
        if (mine == null) {
            throw new BizException(403, "当前账号没有归属单位，无法提交该数据");
        }
        if (submitOrgId == null || !mine.equals(submitOrgId)) {
            throw new BizException(403, "只能提交到本单位（本单位 id=" + mine + "），不能操作其他单位的数据");
        }
    }
}
