package com.bjfu.senzhi.service.impl;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.dto.UserRow;
import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.UserMapper;
import com.bjfu.senzhi.service.UserService;
import com.bjfu.senzhi.util.PasswordUtil;
import com.bjfu.senzhi.util.StatusDict;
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
//Spring 标记这是业务层 Bean，启动放进 IoC 容器，可以 `@Autowired` 注入。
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

    @Autowired
    private com.bjfu.senzhi.mapper.OperationLogMapper operationLogMapper;

    @Override
    @Transactional
    //- Spring 事务注解。这个方法里面多条数据库操作，要么全部成功，出错就整体回滚。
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
    @Transactional
    public void resetPasswordBySecurity(String account, String answer,
                                        String newPassword, String confirmPassword) {
        SysUser user = account == null ? null : userMapper.selectByAccount(account.trim());
        if (user == null || user.getSecurityQuestion() == null || user.getSecurityAnswerHash() == null
                || answer == null || !PasswordUtil.matches(answer.trim().toLowerCase(), user.getSecurityAnswerHash())) {
            throw new BizException(422, "账号或密保答案不正确");
        }
        if ("DISABLED".equals(user.getStatus())) {
            throw new BizException(403, "该账号已被禁用，请联系管理员");
        }
        if (newPassword == null || newPassword.length() < 8
                || !newPassword.matches(".*[A-Za-z].*") || !newPassword.matches(".*\\d.*")) {
            throw new BizException(422, "新密码至少 8 位，且包含字母和数字");
        }
        if (!newPassword.equals(confirmPassword)) {
            throw new BizException(422, "两次输入的新密码不一致");
        }
        userMapper.updatePassword(user.getId(), PasswordUtil.encode(newPassword));
        userMapper.resetFailCnt(user.getId());
        if ("LOCKED".equals(user.getStatus())) {
            userMapper.updateStatus(user.getId(), "ENABLED");
        }
        log.info("通过密保重置密码 userId={}", user.getId());
    }

    @Override
    public boolean existsByAccount(String account) {
        if (account == null || account.trim().isEmpty()) {
            return false;
        }
        return userMapper.countByAccount(account.trim()) > 0;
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
        return page(query, null, null);
    }

    @Override
    public PageResult<UserRow> page(PageQuery query, String keyword, String status) {
        PageQuery q = (query == null) ? new PageQuery() : query;
        String kw = (keyword == null || keyword.trim().isEmpty()) ? null : keyword.trim();
        String st = (status == null || status.trim().isEmpty()) ? null : status.trim();

        int total = userMapper.countPage(kw, st);
        List<UserRow> list = (total == 0)
                ? java.util.Collections.<UserRow>emptyList()
                : userMapper.selectPage(q.getOffset(), q.getPageSize(), kw, st);
        return PageResult.of(total, q, list);
    }

    @Override
    public int countAll() {
        return userMapper.countAll();
    }

    @Override
    @Transactional
    public void updateStatus(Long userId, String status, Long operatorId) {
        if (userId == null) {
            throw new BizException(422, "缺少用户ID");
        }
        if (!StatusDict.isValid(StatusDict.USER, status)
                || (!"ENABLED".equals(status) && !"DISABLED".equals(status))) {
            throw new BizException(422, "状态值非法，只允许 ENABLED / DISABLED");
        }

        SysUser target = userMapper.selectById(userId);
        if (target == null) {
            throw new BizException(404, "用户不存在");
        }
        if (status.equals(target.getStatus())) {
            return; // 幂等：已经是这个状态
        }

        if ("DISABLED".equals(status)) {
            if (operatorId != null && operatorId.equals(userId)) {
                throw new BizException(409, "A0301 不能禁用自己的账号");
            }
            // 最后一个有效超管保护
            if (userMapper.countSuperRoleOf(userId) > 0
                    && userMapper.countEnabledSuperAdmins() <= 1) {
                throw new BizException(409, "A0302 禁止操作最后一个有效超级管理员");
            }
        }

        userMapper.updateStatus(userId, status);
        log.info("账号状态变更 operatorId={} targetId={} {} -> {}",
                operatorId, userId, target.getStatus(), status);

        // 关键操作留痕：写 operation_log（失败不影响业务，只告警）
        try {
            boolean disable = "DISABLED".equals(status);
            operationLogMapper.insert(
                    operatorId == null ? 0L : operatorId,
                    "ADMIN",
                    "USER",
                    disable ? "DISABLE" : "ENABLE",
                    (disable ? "禁用账号 " : "启用账号 ") + target.getAccount(),
                    "SUCCESS",
                    null,
                    com.bjfu.senzhi.util.CurrentUser.clientIp());
        } catch (Exception e) {
            log.warn("写操作日志失败（不影响业务）：{}", e.getMessage());
        }
    }

    @Override
    public String roleNamesOf(Long userId) {
        if (userId == null) {
            return "";
        }
        String names = userMapper.selectRoleNames(userId);
        return (names == null) ? "" : names;
    }

    
    
    
    
    
    @Override
    @org.springframework.transaction.annotation.Transactional
    public SysUser register(String account, String realName, String email,
                            String rawPassword, String confirmPassword,
                            String securityQuestion, String securityAnswer) {
        if (account == null || !account.trim().matches("^[A-Za-z0-9_]{4,20}$")) {
            throw new BizException(422, "账号需 4–20 位字母、数字或下划线");
        }
        if (realName == null || realName.trim().isEmpty() || realName.trim().length() > 50) {
            throw new BizException(422, "请填写姓名（不超过 50 字）");
        }
        if (email == null || !email.trim().matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new BizException(422, "邮箱格式不正确");
        }
        if (rawPassword == null || rawPassword.length() < 8
                || !rawPassword.matches(".*[A-Za-z].*") || !rawPassword.matches(".*\\d.*")) {
            throw new BizException(422, "密码至少 8 位，且包含字母和数字");
        }
        if (!rawPassword.equals(confirmPassword)) {
            throw new BizException(422, "两次输入的密码不一致");
        }
        if (securityQuestion == null || securityQuestion.trim().isEmpty()
                || securityAnswer == null || securityAnswer.trim().isEmpty()) {
            throw new BizException(422, "请填写密保问题与答案");
        }
        String acc = account.trim();
        if (userMapper.countByAccount(acc) > 0) {
            throw new BizException(409, "该账号已被注册");
        }

        SysUser user = new SysUser();
        user.setAccount(acc);
        user.setRealName(realName.trim());
        user.setEmail(email.trim());
        user.setPasswordHash(PasswordUtil.encode(rawPassword));
        user.setSecurityQuestion(securityQuestion.trim());
        user.setSecurityAnswerHash(PasswordUtil.encode(securityAnswer.trim().toLowerCase()));
        user.setStatus("ENABLED");
        userMapper.insertUser(user);//
        userMapper.insertUserRole(user.getId(), 1L);   // 1 = USER
        log.info("新用户注册 account={} id={}", acc, user.getId());
        return user;
    }

    @Override
    @Transactional
    public void updateProfile(Long userId, String realName, String email, String phone) {
        if (userId == null) {
            throw new BizException(401, "登录已失效，请重新登录");
        }
        String name = realName == null ? "" : realName.trim();
        if (name.isEmpty() || name.length() > 20) {
            throw new BizException(422, "姓名需为 1-20 个字符");
        }
        String mail = email == null ? "" : email.trim();
        if (!mail.isEmpty() && !mail.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new BizException(422, "邮箱格式不正确");
        }
        String tel = phone == null ? "" : phone.trim();
        if (!tel.isEmpty() && !tel.matches("^[0-9+\\-\\s]{5,20}$")) {
            throw new BizException(422, "手机号格式不正确");
        }
        userMapper.updateProfile(userId, name, mail.isEmpty() ? null : mail, tel.isEmpty() ? null : tel);
    }

    @Override
    @Transactional
    public void changePassword(Long userId, String rawOld, String rawNew) {
        if (userId == null) {
            throw new BizException(401, "登录已失效，请重新登录");
        }
        if (rawOld == null || rawOld.isEmpty()) {
            throw new BizException(422, "请输入原密码");
        }
        if (rawNew != null && rawNew.equals(rawOld)) {
            throw new BizException(422, "新密码不能与原密码相同");
        }
        if (rawNew == null || rawNew.length() < 6 || rawNew.length() > 32) {
            throw new BizException(422, "新密码长度需为 6-32 位");
        }
        if (!rawNew.matches(".*[A-Za-z].*") || !rawNew.matches(".*\\d.*")) {
            throw new BizException(422, "新密码需同时包含字母和数字");
        }
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(404, "账号不存在");
        }
        if (!PasswordUtil.matches(rawOld, user.getPasswordHash())) {
            throw new BizException(422, "原密码不正确");
        }
        userMapper.updatePassword(userId, PasswordUtil.encode(rawNew));
        log.info("用户修改密码 userId={}", userId);
    }
}
