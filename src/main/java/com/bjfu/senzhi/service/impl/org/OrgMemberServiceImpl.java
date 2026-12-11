package com.bjfu.senzhi.service.impl.org;

import com.bjfu.senzhi.entity.SysOrg;
import com.bjfu.senzhi.entity.SysOrgMember;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.org.OrgMapper;
import com.bjfu.senzhi.mapper.org.OrgMemberMapper;
import com.bjfu.senzhi.service.org.OrgMemberService;
import com.bjfu.senzhi.util.StatusDict;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.Date;
import java.util.List;

/**
 * 单位成员管理实现（成员7）。
 *
 * <p>职务只允许三个值：单位管理者 / 作业人员 / 其他成员。
 * 为什么不让随便填：这个字段虽然不影响权限，但会出现在列表统计和"最后一位管理者保护"里，
 * 写成"单位负责人""管事的"之类，保护逻辑就失效了。</p>
 */
@Service
public class OrgMemberServiceImpl implements OrgMemberService {

    private static final Logger log = LoggerFactory.getLogger(OrgMemberServiceImpl.class);

    /** 职务白名单，顺序即下拉框顺序 */
    static final List<String> DUTIES = Arrays.asList("单位管理者", "作业人员", "其他成员");

    private static final String DUTY_MANAGER = "单位管理者";

    @Autowired
    private OrgMemberMapper memberMapper;

    @Autowired
    private OrgMapper orgMapper;

    @Override
    public List<SysOrgMember> members(Long orgId) {
        requireOrg(orgId);
        return memberMapper.selectByOrg(orgId);
    }

    @Override
    public SysOrgMember detail(Long memberId) {
        return requireMember(memberId);
    }

    @Override
    public List<SysOrgMember> candidates(Long orgId, String keyword) {
        requireOrg(orgId);
        String kw = keyword == null ? "" : keyword.trim();
        return memberMapper.selectCandidates(orgId, kw);
    }

    @Override
    @Transactional
    public SysOrgMember add(Long orgId, Long userId, String duty, Long operatorId) {
        SysOrg org = requireOrg(orgId);
        if (!"ACTIVE".equals(org.getStatus())) {
            throw new BizException(409,
                    "单位「" + org.getOrgName() + "」已停用，先启用单位再添加成员");
        }
        if (userId == null) {
            throw new BizException(422, "请先选择要加入的用户");
        }
        if (memberMapper.countUsableUser(userId) == 0) {
            throw new BizException(422, "该用户不存在、已删除或账号已被禁用，不能加入单位");
        }
        // 一个人在岗只能属于一个单位：下拉已过滤，这里再拦一次，防止直接 POST 绕过
        if (memberMapper.countActiveInOtherOrg(userId, orgId) > 0) {
            throw new BizException(409,
                    "该用户已在其他单位在岗，请先在原单位把他移出，再加入本单位");
        }
        String d = normalizeDuty(duty);

        SysOrgMember exist = memberMapper.selectByOrgAndUser(orgId, userId);
        if (exist != null && exist.isActive() && !Integer.valueOf(1).equals(exist.getDeleted())) {
            throw new BizException(409,
                    "该用户已在「" + org.getOrgName() + "」，职务：" + exist.getDuty() + "，无需重复添加");
        }

        if (exist != null) {
            // 曾在本单位（离岗或逻辑删过）→ 恢复原行，保住唯一键与历史
            memberMapper.updateStatus(exist.getId(), "ACTIVE", operatorId);
            memberMapper.updateDuty(exist.getId(), d, operatorId);
            log.info("成员恢复 orgId={} userId={} duty={} operator={}", orgId, userId, d, operatorId);
            return memberMapper.selectById(exist.getId());
        }

        SysOrgMember m = new SysOrgMember();
        m.setOrgId(orgId);
        m.setUserId(userId);
        m.setDuty(d);
        m.setStatus("ACTIVE");
        m.setJoinTime(new Date());
        m.setCreateBy(operatorId);
        memberMapper.insert(m);
        log.info("新增成员 orgId={} userId={} duty={} operator={}", orgId, userId, d, operatorId);
        return memberMapper.selectById(m.getId());
    }

    @Override
    @Transactional
    public SysOrgMember updateDuty(Long memberId, String duty, Long operatorId) {
        SysOrgMember m = requireMember(memberId);
        String d = normalizeDuty(duty);
        if (d.equals(m.getDuty())) {
            throw new BizException(409, "职务没有变化，仍是「" + d + "」");
        }
        // 把一个在岗的管理者改走，也要保证单位还剩管理者
        if (DUTY_MANAGER.equals(m.getDuty()) && m.isActive()
                && memberMapper.countActiveManagers(m.getOrgId()) <= 1) {
            throw new BizException(409,
                    "该单位只有这一位在岗「单位管理者」，请先把其他人设为管理者，再改本行职务");
        }
        memberMapper.updateDuty(memberId, d, operatorId);
        log.info("修改成员职务 memberId={} userId={} {} -> {} operator={}",
                memberId, m.getUserId(), m.getDuty(), d, operatorId);
        return memberMapper.selectById(memberId);
    }

    @Override
    @Transactional
    public SysOrgMember remove(Long memberId, Long operatorId) {
        SysOrgMember m = requireMember(memberId);
        if (!m.isActive()) {
            throw new BizException(409, "该成员已是「已离岗」，无需重复移出");
        }
        if (DUTY_MANAGER.equals(m.getDuty()) && memberMapper.countActiveManagers(m.getOrgId()) <= 1) {
            throw new BizException(409,
                    "该单位只有这一位在岗「单位管理者」，移出后单位就没人管了。请先指定新的管理者");
        }
        memberMapper.updateStatus(memberId, "LEFT", operatorId);
        log.info("移出成员 memberId={} orgId={} userId={} operator={}",
                memberId, m.getOrgId(), m.getUserId(), operatorId);
        return memberMapper.selectById(memberId);
    }

    /* ==================== 内部工具 ==================== */

    private SysOrg requireOrg(Long orgId) {
        if (orgId == null) {
            throw new BizException(422, "缺少单位 id");
        }
        SysOrg org = orgMapper.selectById(orgId);
        if (org == null) {
            throw new BizException(404, "单位不存在或已删除");
        }
        return org;
    }

    private SysOrgMember requireMember(Long memberId) {
        if (memberId == null) {
            throw new BizException(422, "缺少成员记录 id");
        }
        SysOrgMember m = memberMapper.selectById(memberId);
        if (m == null || Integer.valueOf(1).equals(m.getDeleted())) {
            throw new BizException(404, "成员记录不存在");
        }
        return m;
    }

    /** 职务必须落在白名单里，并去掉首尾空格 */
    private String normalizeDuty(String duty) {
        String d = duty == null ? "" : duty.trim();
        if (d.isEmpty()) {
            throw new BizException(422, "请选择职务");
        }
        if (!DUTIES.contains(d)) {
            throw new BizException(422, "职务只能选：" + String.join(" / ", DUTIES));
        }
        return d;
    }

    /** 供 Controller 给 JSP 传下拉选项（避免页面硬编码中文） */
    public static List<String> dutyOptions() {
        return DUTIES;
    }

    /** 状态列白名单，供 Controller 校验 */
    public static boolean isValidStatus(String status) {
        return StatusDict.isValid(StatusDict.ORG_MEMBER, status);
    }
}
