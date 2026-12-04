package com.bjfu.senzhi.service;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.entity.ReportRecord;

public interface ReportService {
    Long submit(Long reporterId, String bizType, Long bizId, String reason);
    PageResult<ReportRecord> page(Long handlerId, String status, String bizType, PageQuery query);
    PageResult<ReportRecord> page(Long handlerId, String status, String bizType, String keyword, PageQuery query);
    ReportRecord get(Long handlerId, Long reportId);
    ReportRecord handle(Long handlerId, Long reportId, String status, String opinion);
}
