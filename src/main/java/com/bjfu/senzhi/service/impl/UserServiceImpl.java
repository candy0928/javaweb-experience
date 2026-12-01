package com.bjfu.senzhi.service.impl;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.dto.UserRow;
import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.UserMapper;
import com.bjfu.senzhi.service.UserService;
import com.bjfu.senzhi.util.PasswordUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;

/**
 * 用户业务实现。
 *
 * <p>课程知识点：Spring IoC —— 由容器注入 Mapper；Spring 事务 —— 写操作方法加 @Transactional。</p>
 */
@Service
public class UserServiceImpl implements UserService {

    private static final Logger log = LoggerFactory.getLogger(UserServiceImpl.class);

    /** 连续失败多少次锁定账号 */
    private static final int MAX_LOGIN_FAIL = 5;

    @Autowired
    private UserMapper userMapper;

    /** 失败计数必须走独立事务，否则会被下面的 @Transactional 回滚（见该类注释） */
    @Autowired
    private LoginAttemptService loginAttemptService;

    @Override
    @Transactional
    public SysUser login(String account, String rawPassword) {
        // L0 参数校验（前后端都要做，这里兜底）
        if (account == null || account.trim().isEmpty()) {
            throw new BizException(422, "请输入账号");
        }
        if (rawPassword == null || rawPassword.isEmpty()) {
            throw new BizException(422, "请输入密码");
        }

        SysUser user = userMapper.selectByAccount(account.trim());
        // 统一提示「账号或密码不正确」，不区分账号不存在与密码错误，避免账号枚举
        if (user == null) {
            log.warn("登录失败：账号不存在 account={}", account);
            throw new BizException(401, "账号或密码不正确");
        }
        if ("DISABLED".equals(user.getStatus())) {
            throw new BizException(403, "该账号已被禁用，请联系管理员");
        }
        if ("LOCKED".equals(user.getStatus())) {
            throw new BizException(403, "该账号已锁定，请联系管理员重置密码");
        }

        if (!PasswordUtil.matches(rawPassword, user.getPasswordHash())) {
            // 独立事务写入失败计数（外层事务会因抛异常回滚，不能写在这里）
            int fails = loginAttemptService.recordFailure(user.getId());
            log.warn("登录失败：密码不匹配 account={} 累计失败={}", account, fails);
            if (fails >= MAX_LOGIN_FAIL) {
                throw new BizException(403, "密码连续错误 " + MAX_LOGIN_FAIL + " 次，账号已锁定，请联系管理员");
            }
            throw new BizException(401, "账号或密码不正确");
        }

        // 登录成功：清零失败计数 + 记录登录时间
        userMapper.resetFailCnt(user.getId());
        userMapper.updateLastLogin(user.getId(), new Date());
        log.info("登录成功 account={} userId={}", user.getAccount(), user.getId());
        return user;
    }

    @Override
    public SysUser getById(Long id) {
        return userMapper.selectById(id);
    }

    @Override
    public List<UserRow> listAll() {
        return userMapper.selectAllWithRoles();
    }

    @Override
    public PageResult<UserRow> page(PageQuery query) {
        PageQuery q = (query == null) ? new PageQuery() : query;
        int total = userMapper.countAll();
        List<UserRow> list = userMapper.selectPage(q.getOffset(), q.getPageSize());
        return PageResult.of(total, q, list);
    }

    @Override
    public int countAll() {
        return userMapper.countAll();
    }

    @Override
    public String roleNamesOf(Long userId) {
        if (userId == null) {
            return "";
        }
        String names = userMapper.selectRoleNames(userId);
        return (names == null) ? "" : names;
    }
}
