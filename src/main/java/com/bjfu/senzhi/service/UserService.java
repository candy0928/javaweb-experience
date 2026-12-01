package com.bjfu.senzhi.service;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.dto.UserRow;
import com.bjfu.senzhi.entity.SysUser;

import java.util.List;

/**
 * 用户业务接口。
 * 事务加在实现类（Service 层），Controller 只做参数绑定与跳转。
 */
public interface UserService {

    /**
     * 登录校验：
     * 1) 账号存在 2) 密码摘要匹配 3) 账号未被禁用/锁定
     * 失败时累加失败次数，第 5 次自动锁定（任务书「基本校验」要求）。
     *
     * @throws com.bjfu.senzhi.exception.BizException 账号不存在 / 密码错误 / 被禁用 / 被锁定
     */
    SysUser login(String account, String rawPassword);

    /** 当前登录人最新信息（每次从库读，保证禁用/改角色即时生效） */
    SysUser getById(Long id);

    /** 账号列表（不分页，骨架自检用） */
    List<UserRow> listAll();

    /** 账号分页列表（管理员列表用，演示 MyBatis LIMIT 分页） */
    PageResult<UserRow> page(PageQuery query);

    /** 账号总数 */
    int countAll();

    /** 用户拥有的角色名（逗号分隔），登录后展示用 */
    String roleNamesOf(Long userId);
}
