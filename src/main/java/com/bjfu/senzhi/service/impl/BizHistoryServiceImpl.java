package com.bjfu.senzhi.service.impl;

import com.bjfu.senzhi.mapper.BizHistoryMapper;
import com.bjfu.senzhi.service.BizHistoryService;
import com.bjfu.senzhi.util.CurrentUser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 业务状态历史实现（owner：成员1） */
@Service
public class BizHistoryServiceImpl implements BizHistoryService {

    private static final Logger log = LoggerFactory.getLogger(BizHistoryServiceImpl.class);

    @Autowired
    private BizHistoryMapper bizHistoryMapper;

    @Override
    @Transactional
    public void record(String objType, Long objId, String oldStatus, String newStatus,
                       String execIdentity, String reason) {
        if (objType == null || objId == null) {
            log.warn("状态历史参数不足，跳过：objType={} objId={}", objType, objId);
            return;
        }
        Long operatorId = CurrentUser.id();
        if (operatorId == null) {
            // 非 Web 线程（如定时任务）没有登录态；用 0 占位并告警，不阻塞业务
            operatorId = 0L;
            log.warn("记录状态历史时取不到登录用户，使用 0 占位：{} {}", objType, objId);
        }
        bizHistoryMapper.insert(objType, objId, oldStatus, newStatus, operatorId, execIdentity, reason);
    }

    @Override
    @Transactional
    public void record(String objType, Long objId, String oldStatus, String newStatus) {
        record(objType, objId, oldStatus, newStatus, null, null);
    }
}
