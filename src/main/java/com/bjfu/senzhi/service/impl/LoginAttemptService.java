package com.bjfu.senzhi.service.impl;

import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 登录失败计数（独立事务）。
 *
 * <p><b>为什么单独抽一个类</b>：{@code login()} 标了 {@code @Transactional}，
 * 登录失败时抛 {@code BizException}（RuntimeException），Spring 会把整个事务回滚——
 * 连刚写进去的“失败次数 +1”也一起回滚，导致失败次数永远不增长、锁定功能形同虚设。</p>
 *
 * <p>解决办法：把“记一次失败”放进 {@code REQUIRES_NEW} 独立事务，外层回滚不影响它。
 * 如果写成 UserServiceImpl 内部的私有方法，因为不经过代理，事务注解不会生效——
 * 这是 Spring 事务最常见的坑，必须拆成独立 Bean。</p>
 */
@Service
public class LoginAttemptService {

    @Autowired
    private UserMapper userMapper;

    /** 失败次数 +1，返回累加后的次数（第 5 次时 SQL 内部会同时把状态置为 LOCKED） */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public int recordFailure(Long userId) {
        userMapper.increaseFailCnt(userId);
        SysUser after = userMapper.selectById(userId);
        if (after == null || after.getLoginFailCnt() == null) {
            return 1;
        }
        return after.getLoginFailCnt();
    }
}
