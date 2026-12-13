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

    /**
     * 注册新账号（弹窗表单）。成功后自动绑定 USER 角色，返回新用户。
     * 校验：账号格式与唯一、密码强度、两次密码一致、密保非空。
     */
    SysUser register(String account, String realName, String email,
                     String rawPassword, String confirmPassword,
                     String securityQuestion, String securityAnswer);

    /** 当前登录人最新信息（每次从库读，保证禁用/改角色即时生效） */
    SysUser getById(Long id);

    /** 通过密保答案重置密码（找回密码） */
    void resetPasswordBySecurity(String account, String answer,
                                 String newPassword, String confirmPassword);

    /** 账号是否已存在（注册页失焦校验用，不暴露其它用户信息） */
    boolean existsByAccount(String account);

    /** 账号列表（不分页，骨架自检用） */
    List<UserRow> listAll();

    /** 账号分页列表（无筛选，保留给旧调用） */
    PageResult<UserRow> page(PageQuery query);

    /**
     * 账号分页列表（带关键词与状态筛选）。
     *
     * @param keyword 账号或姓名模糊匹配，可为空
     * @param status  ENABLED / DISABLED，可为空表示全部
     */
    PageResult<UserRow> page(PageQuery query, String keyword, String status);

    /** 账号总数 */
    int countAll();

    /** 用户拥有的角色名（逗号分隔），登录后展示用 */
    String roleNamesOf(Long userId);

    /**
     * 禁用 / 启用账号。
     *
     * <p>规则：</p>
     * <ol>
     *   <li>只允许 ENABLED / DISABLED 两个值；</li>
     *   <li>不能禁用自己；</li>
     *   <li>不能禁用最后一个有效超级管理员（任务书要求）；</li>
     *   <li>状态相同视为幂等，直接返回。</li>
     * </ol>
     *
     * @param operatorId 操作人（写日志用），由 Controller 从登录态取
     * @throws com.bjfu.senzhi.exception.BizException 404 用户不存在 / 409 违反上面 2、3 条 / 422 参数非法
     */
    void updateStatus(Long userId, String status, Long operatorId);

    /**
     * 本人修改密码：校验原密码 → 新密码强度 → 写回摘要。
     *
     * @throws com.bjfu.senzhi.exception.BizException 原密码错误(422) / 新密码不合规(422) / 新旧相同(422)
     */
    void changePassword(Long userId, String rawOld, String rawNew);

    /** 本人修改资料（姓名/邮箱/手机），账号与角色不可自改。 */
    void updateProfile(Long userId, String realName, String email, String phone);
}
