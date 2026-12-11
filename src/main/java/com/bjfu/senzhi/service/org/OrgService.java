package com.bjfu.senzhi.service.org;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.entity.SysOrg;

/**
 * 单位管理业务接口（成员7）。
 *
 * <p>对应分工表里「单位与作业区管理」的单位部分；表 {@code sys_org} 由成员1 建表与授权，
 * 这里只做业务写入（建单位、改资料、启停）。</p>
 *
 * <p>成员管理（{@code sys_org_member}）是下一轮的事，本接口暂不涉及。</p>
 */
public interface OrgService {

    /**
     * 单位列表（分页，带成员数 / 作业区数）。
     *
     * @param scopeOrgId 数据范围：{@code null} = 全部（超级管理员），
     *                   非 null = 只查该单位（单位管理者，组长 2026-12-04 裁定第 2 条）
     */
    /**
     * @param keyword 关键词：匹配单位名称或单位编号，可空
     * @param status  状态过滤（ACTIVE / INACTIVE），可空
     */
    PageResult<SysOrg> page(PageQuery query, Long scopeOrgId, String keyword, String status);

    /** 按 id 查一条；不存在或已删抛 404 */
    SysOrg detail(Long id);

    /**
     * 新建单位。
     *
     * @param form       页面表单：名称必填、编号可空
     * @param operatorId 当前登录用户，写成 create_by
     */
    SysOrg create(SysOrg form, Long operatorId);

    /**
     * 修改单位资料（名称 / 编号 / 简介 / 联系方式）。
     *
     * <p>状态不在这里改，走 {@link #changeStatus}：启停是有业务后果的动作，
     * 要单独做"下面还有启用的作业区吗"这类检查。</p>
     */
    SysOrg update(SysOrg form, Long operatorId);

    /**
     * 启用 / 停用。
     *
     * <p>停用前会检查该单位下是否还有「启用中」的作业区：有就返回 409，
     * 提示先把作业区停用。理由和作业区删除被拒一样——单位停了但区域还在接任务，
     * 数据口径就乱了。</p>
     */
    SysOrg changeStatus(Long id, String status, Long operatorId);
}
