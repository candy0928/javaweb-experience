package com.bjfu.senzhi.mapper;

import com.bjfu.senzhi.dto.UserRow;
import com.bjfu.senzhi.entity.SysUser;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/**
 * 用户 Mapper（MyBatis 接口 + XML 映射）。
 *
 * <p>SQL 一律写在 resources/mybatis/mapper/UserMapper.xml，
 * 禁止在 Controller / JSP 里拼 SQL。</p>
 */
public interface UserMapper {

    /** 按账号查用户（登录用） */
    SysUser selectByAccount(@Param("account") String account);

    /** 按主键查用户 */
    SysUser selectById(@Param("id") Long id);

    /** 账号列表（含角色名，一对多聚合） */
    List<UserRow> selectAllWithRoles();

    /** 分页查询账号（支持关键词与状态筛选） */
    List<UserRow> selectPage(@Param("offset") int offset, @Param("limit") int limit,
                             @Param("keyword") String keyword, @Param("status") String status);

    /** 按关键词与状态统计条数（分页用） */
    int countPage(@Param("keyword") String keyword, @Param("status") String status);

    /** 单用户的角色名（逗号分隔），比全表扫描后再筛更合理 */
    String selectRoleNames(@Param("userId") Long userId);

    /** 用户总数（分页用） */
    int countAll();

    /** 更新最后登录时间 */
    int updateLastLogin(@Param("id") Long id, @Param("time") Date time);

    /** 登录失败次数 +1；达到 5 次同时置为 LOCKED（一条 SQL 完成，避免并发下漏锁） */
    int increaseFailCnt(@Param("id") Long id);

    /** 登录成功后清零失败计数 */
    int resetFailCnt(@Param("id") Long id);

    /** 注册：写入新账号（useGeneratedKeys 回填 id） */
    int insertUser(com.bjfu.senzhi.entity.SysUser user);

    /** 注册：绑定角色 */
    int insertUserRole(@Param("userId") Long userId, @Param("roleId") Long roleId);

    /** 修改密码：只更新摘要，返回影响行数 */
    int updatePassword(@Param("id") Long id, @Param("passwordHash") String passwordHash);

    /** 本人修改资料：真实姓名、邮箱、手机。账号与角色不可自改。 */
    int updateProfile(@Param("id") Long id, @Param("realName") String realName,
                      @Param("email") String email, @Param("phone") String phone);

    /** 注册：账号是否已存在（含已逻辑删除，避免重名） */
    int countByAccount(@Param("account") String account);

    /** 更新账号状态（ENABLED / DISABLED） */
    int updateStatus(@Param("id") Long id, @Param("status") String status);

    /** 统计"有效超级管理员"数量：is_super=1 且账号 ENABLED 且角色 ACTIVE */
    int countEnabledSuperAdmins();

    /** 某用户是否拥有超管角色（>0 表示是） */
    int countSuperRoleOf(@Param("userId") Long userId);

    /** 新增用户（注册用） */
    int insert(SysUser user);
}
