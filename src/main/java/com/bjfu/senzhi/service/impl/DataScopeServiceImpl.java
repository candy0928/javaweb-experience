package com.bjfu.senzhi.service.impl;

import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.OrgMapper;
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

    @Autowired
    private RoleService roleService;

    @Autowired
    private OrgMapper orgMapper;

    @Override
    public boolean isSuperAdmin(Long userId) {
        return userId != null && roleService.hasRole(userId, ROLE_SUPER_ADMIN);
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
        if (isSuperAdmin(userId)) {
            return null;
        }
        if (!roleService.hasFunc(userId, permCode)) {
            throw new BizException(403, "没有权限查看该模块（缺少 " + permCode + "）");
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
        if (isSuperAdmin(userId)) {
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
        if (isSuperAdmin(userId)) {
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
