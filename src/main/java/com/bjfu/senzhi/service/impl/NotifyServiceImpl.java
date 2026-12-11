package com.bjfu.senzhi.service.impl;

import com.bjfu.senzhi.dto.NotifyRow;
import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.NotifyMapper;
import com.bjfu.senzhi.service.NotifyService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;

/** 站内通知实现（owner：成员1） */
@Service
public class NotifyServiceImpl implements NotifyService {

    private static final Logger log = LoggerFactory.getLogger(NotifyServiceImpl.class);

    @Autowired
    private NotifyMapper notifyMapper;

    /**
     * REQUIRES_NEW：独立事务，通知失败不回滚业务；
     * 内部 catch 所有异常，只记日志（契约要求"不抛异常"）。
     */
    @Override
    public boolean push(Long receiverId, String bizType, Long bizId, String title, String content) {
        // 默认幂等键保持旧行为：bizType#bizId
        String dedupeKey = (bizType == null || bizId == null) ? null : (bizType + "#" + bizId);
        return push(receiverId, bizType, bizId, dedupeKey, title, content);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean push(Long receiverId, String bizType, Long bizId, String dedupeKey,
                        String title, String content) {
        if (receiverId == null || bizType == null || bizId == null) {
            log.warn("通知参数不完整，跳过：receiverId={} bizType={} bizId={}", receiverId, bizType, bizId);
            return false;
        }
        if (dedupeKey == null || dedupeKey.trim().isEmpty()) {
            dedupeKey = bizType + "#" + bizId;
        }
        try {
            int rows = notifyMapper.insertIgnore(receiverId, bizType, bizId, dedupeKey.trim(),
                    (title == null ? "" : title), (content == null ? "" : content));
            if (rows == 0) {
                log.debug("通知已存在（幂等命中）：{} {} {}", receiverId, bizType, bizId);
            }
            return rows > 0;
        } catch (Exception e) {
            log.warn("推送通知失败（不影响业务）：{} {} {} -> {}", receiverId, bizType, bizId, e.getMessage());
            return false;
        }
    }

    @Override
    public PageResult<NotifyRow> page(Long receiverId, String readFlag, PageQuery query) {
        PageQuery q = (query == null) ? new PageQuery() : query;
        int total = notifyMapper.count(receiverId, readFlag);
        List<NotifyRow> list = (total == 0)
                ? Collections.<NotifyRow>emptyList()
                : notifyMapper.selectPage(receiverId, readFlag, q.getOffset(), q.getPageSize());
        return PageResult.of(total, q, list);
    }

    @Override
    public int unreadCount(Long receiverId) {
        return (receiverId == null) ? 0 : notifyMapper.countUnread(receiverId);
    }

    @Override
    @org.springframework.transaction.annotation.Transactional
    public com.bjfu.senzhi.dto.DeleteResult deleteMine(final Long receiverId, List<Long> ids) {
        return com.bjfu.senzhi.util.BatchDeleteRunner.run(ids, new com.bjfu.senzhi.util.BatchDeleteRunner.Deleter() {
            @Override
            public String deleteOne(Long id) {
                int rows = notifyMapper.softDeleteBatch(receiverId, java.util.Collections.singletonList(id));
                return rows == 1 ? null : "通知不存在或已删除";
            }
        });
    }

    @Override
    public com.bjfu.senzhi.dto.NotifyRow get(Long receiverId, Long id) {
        return notifyMapper.selectMine(receiverId, id);
    }

    @Override
    public int markRead(Long receiverId, List<Long> ids) {
        if (receiverId == null || ids == null || ids.isEmpty()) {
            throw new BizException(422, "请选择要标记的通知");
        }
        return notifyMapper.markRead(receiverId, ids);
    }
}
