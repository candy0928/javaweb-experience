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

    /** 分页查询账号（LIMIT offset, size） */
    List<UserRow> selectPage(@Param("offset") int offset, @Param("limit") int limit);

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

    /** 新增用户（注册用） */
    int insert(SysUser user);
}
