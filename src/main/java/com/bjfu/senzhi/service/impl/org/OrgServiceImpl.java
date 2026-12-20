package com.bjfu.senzhi.service.impl.org;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.entity.SysOrg;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.OrgMapper;
import com.bjfu.senzhi.service.org.OrgService;
import com.bjfu.senzhi.util.StatusDict;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 单位管理实现（成员7）。
 *
 * <p>校验口径：</p>
 * <ul>
 *   <li>名称：必填、≤100 字、不可与已有单位重名（对应唯一键 uk_org_name）</li>
 *   <li>编号：可空、≤50 字；表上<b>没有</b>唯一键，所以这里只做格式与长度校验，不做唯一校验</li>
 *   <li>联系方式：≤50 字（字段定义，超出直接报 422 而不是让数据库截断）</li>
 *   <li>简介：文字区，截断到 2000 字，避免一次贴进几万字把页面撑坏</li>
 * </ul>
 */
@Service
public class OrgServiceImpl implements OrgService {

    private static final Logger log = LoggerFactory.getLogger(OrgServiceImpl.class);

    /** 与 JSP 表单 maxlength 保持一致；两边都写是为了防止绕过页面直接发接口 */
    private static final int MAX_NAME = 100;
    private static final int MAX_CODE = 50;
    private static final int MAX_CONTACT = 50;
    private static final int MAX_INTRO = 2000;

    @Autowired
    private OrgMapper orgMapper;

    @Override
    public PageResult<SysOrg> page(PageQuery query, Long scopeOrgId, String keyword, String status) {
        String kw = trim(keyword);
        kw = kw.isEmpty() ? null : kw;
        String st = trim(status);
        st = st.isEmpty() ? null : st;
        int total = orgMapper.countAll(scopeOrgId, kw, st);
        return PageResult.of(total, query,
                orgMapper.selectPage(query.getOffset(), query.getPageSize(), scopeOrgId, kw, st));
    }

    @Override
    public SysOrg detail(Long id) {
        if (id == null) {
            throw new BizException(422, "缺少单位 id");
        }
        SysOrg org = orgMapper.selectById(id);
        if (org == null) {
            throw new BizException(404, "单位不存在或已删除");
        }
        return org;
    }

    @Override
    @Transactional
    public SysOrg create(SysOrg form, Long operatorId) {
        if (form == null) {
            throw new BizException(422, "提交内容为空");
        }
        validate(form, null);

        form.setStatus("ACTIVE");
        form.setCreateBy(operatorId);
        form.setDeleted(0);
        orgMapper.insert(form);

        log.info("新建单位 id={} name={} code={} operator={}",
                form.getId(), form.getOrgName(), form.getOrgCode(), operatorId);
        return form;
    }

    @Override
    @Transactional
    public SysOrg update(SysOrg form, Long operatorId) {
        if (form == null || form.getId() == null) {
            throw new BizException(422, "缺少要编辑的单位 id");
        }
        SysOrg old = detail(form.getId());
        validate(form, old.getId());

        int rows = orgMapper.update(form);
        if (rows == 0) {
            // 并发：别人刚把它删了，update 的 WHERE deleted = 0 就不会命中
            throw new BizException(409, "保存失败：该单位已被删除或状态已变化，请刷新列表后重试");
        }

        // 把不允许改的字段还原成库里的值，返回给页面时才不会误导
        form.setStatus(old.getStatus());
        form.setCreateBy(old.getCreateBy());
        form.setCreateTime(old.getCreateTime());
        form.setMemberCount(old.getMemberCount());
        form.setAreaCount(old.getAreaCount());

        log.info("编辑单位 id={} name={} code={} operator={}",
                form.getId(), form.getOrgName(), form.getOrgCode(), operatorId);
        return form;
    }

    @Override
    @Transactional
    public SysOrg changeStatus(Long id, String status, Long operatorId) {
        if (!StatusDict.isValid(StatusDict.ORG, status)) {
            throw new BizException(422, "状态不合法：" + status + "，只支持 ACTIVE / INACTIVE");
        }
        SysOrg old = detail(id);
        if (status.equals(old.getStatus())) {
            throw new BizException(409, "当前已是「" + old.getStatusLabel() + "」，无需重复操作");
        }

        if ("INACTIVE".equals(status)) {
            int activeAreas = orgMapper.countActiveAreas(id);
            if (activeAreas > 0) {
                throw new BizException(409, "该单位下还有 " + activeAreas
                        + " 个启用中的作业区，请先在「作业区」里停用它们，再停用单位");
            }
        }

        int rows = orgMapper.updateStatus(id, status, operatorId);
        if (rows == 0) {
            throw new BizException(409, "操作失败：该单位可能已被删除，请刷新列表");
        }

        old.setStatus(status);
        log.info("单位状态变更 id={} name={} {} -> {} operator={}",
                id, old.getOrgName(), old.getStatus(), status, operatorId);
        return old;
    }

    /* ==================== 内部工具 ==================== */

    /** 新建与编辑共用同一套校验，避免"新建能存的，编辑改一下就存不进去" */
    private void validate(SysOrg form, Long excludeId) {
        String name = trim(form.getOrgName());
        if (name.isEmpty()) {
            throw new BizException(422, "请填写单位名称");
        }
        if (name.length() > MAX_NAME) {
            throw new BizException(422, "单位名称不能超过 " + MAX_NAME + " 字");
        }
        form.setOrgName(name);

        String code = trim(form.getOrgCode());
        if (!code.isEmpty() && code.length() > MAX_CODE) {
            throw new BizException(422, "单位编号不能超过 " + MAX_CODE + " 字");
        }
        if (!code.isEmpty() && orgMapper.countByCode(code, excludeId) > 0) {
            throw new BizException(409, "单位编号「" + code + "」已被占用，换一个");
        }
        form.setOrgCode(code.isEmpty() ? null : code);

        String contact = trim(form.getContact());
        if (contact.length() > MAX_CONTACT) {
            throw new BizException(422, "联系方式不能超过 " + MAX_CONTACT + " 字");
        }
        form.setContact(contact.isEmpty() ? null : contact);

        String intro = trim(form.getIntro());
        if (intro.length() > MAX_INTRO) {
            intro = intro.substring(0, MAX_INTRO);
        }
        form.setIntro(intro.isEmpty() ? null : intro);

        if (orgMapper.countByName(name, excludeId) > 0) {
            throw new BizException(409, "已有同名单位「" + name + "」，换一个名称（单位名称是全库唯一的）");
        }
    }

    private String trim(String s) {
        return s == null ? "" : s.trim();
    }
}
