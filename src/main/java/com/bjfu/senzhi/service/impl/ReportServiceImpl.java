package com.bjfu.senzhi.service.impl;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.entity.Post;
import com.bjfu.senzhi.entity.ReportRecord;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.PostMapper;
import com.bjfu.senzhi.mapper.ReportMapper;
import com.bjfu.senzhi.service.BizHistoryService;
import com.bjfu.senzhi.service.PostService;
import com.bjfu.senzhi.service.ReportService;
import com.bjfu.senzhi.service.RoleService;
import com.bjfu.senzhi.util.StatusDict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

@Service
public class ReportServiceImpl implements ReportService {
    private final ReportMapper reports;
    private final PostMapper posts;
    private final PostService moderation;
    private final BizHistoryService history;
    private final RoleService roles;

    public ReportServiceImpl(ReportMapper reports, PostMapper posts, PostService moderation,
                             BizHistoryService history, RoleService roles) {
        this.reports = reports;
        this.posts = posts;
        this.moderation = moderation;
        this.history = history;
        this.roles = roles;
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Long submit(Long reporterId, String bizType, Long bizId, String reason) {
        requireWritePermission(reporterId, "POST");
        requirePostType(bizType);
        requireId(bizId);
        String description = requiredText(reason, "举报原因");
        Post target = posts.lockForReview(bizId);
        if (target == null || !"PUBLISHED".equals(target.getStatus())) {
            throw new BizException(404, "未找到可举报的帖子");
        }
        if (reporterId.equals(target.getAuthorId())) {
            throw new BizException(403, "不能举报自己的帖子");
        }
        // 锁定帖子后做当前读，避免并发请求各自建立待处理记录。
        if (reports.findPending(bizId, reporterId) != null) {
            throw new BizException(409, "该帖子已有您的待处理举报");
        }
        ReportRecord report = new ReportRecord();
        report.setBizId(bizId);
        report.setReporterId(reporterId);
        report.setReason(description);
        if (reports.insert(report) != 1 || report.getId() == null) {
            throw new BizException(500, "举报保存失败");
        }
        history.record(BizHistoryService.OBJ_REPORT, report.getId(), null, "PENDING", "USER", null);
        return report.getId();
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<ReportRecord> page(Long handlerId, String status, String bizType, PageQuery query) {
        return page(handlerId, status, bizType, null, query);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<ReportRecord> page(Long handlerId, String status, String bizType, String keyword, PageQuery query) {
        requirePermission(handlerId, "CONTENT_AUDIT");
        if (bizType != null && !bizType.isEmpty()) {
            requirePostType(bizType);
        }
        String filter = status == null || status.isEmpty() ? "PENDING" : status;
        if (!StatusDict.isValid(StatusDict.REPORT, filter)) {
            throw new BizException(422, "无效的举报状态");
        }
        String term = keyword == null ? "" : keyword.trim();
        if (term.codePointCount(0, term.length()) > 200) throw new BizException(422, "关键词最多 200 个字符");
        String search = term.isEmpty() ? null : term;
        PageQuery page = new PageQuery(query.getPageNum(), query.getPageSize());
        long total = reports.count(filter, search);
        long lastPage = total == 0 ? 1 : (total - 1) / page.getPageSize() + 1;
        page.setPageNum((int) Math.min(page.getPageNum(), lastPage));
        long offset = (page.getPageNum() - 1L) * page.getPageSize();
        return PageResult.of(total, page, reports.page(filter, search, offset, page.getPageSize()));
    }

    @Override
    @Transactional(readOnly = true)
    public ReportRecord get(Long handlerId, Long reportId) {
        requirePermission(handlerId, "CONTENT_AUDIT");
        requireId(reportId);
        return requireReport(reports.get(reportId));
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ReportRecord handle(Long handlerId, Long reportId, String status, String opinion) {
        requireWritePermission(handlerId, "CONTENT_AUDIT");
        requireId(reportId);
        if (!StatusDict.isValid(StatusDict.REPORT, status)
                || !("ACCEPTED".equals(status) || "REJECTED".equals(status))) {
            throw new BizException(422, "请选择举报处理结果");
        }
        String reason = requiredText(opinion, "处理意见");
        ReportRecord initial = requireReport(reports.get(reportId));
        // 已锁处理人，再锁帖子和举报。联动下架复用同一事务的行锁。
        Post target = posts.lockForReview(initial.getBizId());
        ReportRecord current = requireReport(reports.lock(reportId));
        if (!initial.getBizId().equals(current.getBizId()) || !"PENDING".equals(current.getStatus())) {
            throw new BizException(409, "举报状态已变化，请刷新后重试");
        }
        boolean accepted = "ACCEPTED".equals(status);
        if (accepted && (target == null || !"PUBLISHED".equals(target.getStatus()))) {
            throw new BizException(409, "目标帖子已不可下架，请核对其他审核或举报记录");
        }
        if (reports.finish(reportId, handlerId, status, reason) != 1) {
            throw new BizException(409, "举报状态已变化，请刷新后重试");
        }
        if (accepted) {
            moderation.review(handlerId, current.getBizId(), "OFFLINE", reason);
        }
        history.record(BizHistoryService.OBJ_REPORT, reportId, "PENDING", status, "ADMIN", reason);
        return requireReport(reports.get(reportId));
    }

    private ReportRecord requireReport(ReportRecord report) {
        if (report == null) {
            throw new BizException(404, "未找到帖子举报");
        }
        return report;
    }

    private void requireWritePermission(Long userId, String permission) {
        requireIdOrLogin(userId);
        if (!roles.hasFuncForUpdate(userId, permission)) {
            throw new BizException(403, "没有执行此操作的权限");
        }
    }

    private void requirePermission(Long userId, String permission) {
        requireIdOrLogin(userId);
        if (!roles.hasFunc(userId, permission)) {
            throw new BizException(403, "没有执行此操作的权限");
        }
    }

    private void requireIdOrLogin(Long id) {
        if (id == null || id <= 0) {
            throw new BizException(401, "请先登录");
        }
    }

    private void requireId(Long id) {
        if (id == null || id <= 0) {
            throw new BizException(422, "无效的对象 ID");
        }
    }

    private void requirePostType(String type) {
        if (!"POST".equals(type)) {
            throw new BizException(422, "本轮只处理帖子举报");
        }
    }

    private String requiredText(String value, String field) {
        if (value == null || value.codePoints().allMatch(c -> Character.isWhitespace(c) || Character.isSpaceChar(c))) {
            throw new BizException(422, "请填写" + field);
        }
        String text = value.trim();
        if (text.codePointCount(0, text.length()) > 500
                || !StandardCharsets.UTF_8.newEncoder().canEncode(text)) {
            throw new BizException(422, field + "最多 500 个有效字符");
        }
        return text;
    }
}
