package com.bjfu.senzhi.service.impl;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.entity.ChatSession;
import com.bjfu.senzhi.dto.ChatSessionRow;
import java.util.stream.Collectors;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.ChatSessionMapper;
import com.bjfu.senzhi.service.ChatSessionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ChatSessionServiceImpl implements ChatSessionService {
    @Autowired
    private ChatSessionMapper chatSessionMapper;

    private void requireUser(Long userId) {
        if (userId == null || userId <= 0) {
            throw new BizException(401, "请先登录");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<ChatSessionRow> pageMine(Long userId, PageQuery query) {
        return pageMine(userId, query, null);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<ChatSessionRow> pageMine(Long userId, PageQuery query, String keyword) {
        requireUser(userId);
        String text = keyword == null ? "" : keyword.trim();
        if (text.length() > 200) { throw new BizException(422, "标题关键词最多200个字符"); }
        String pattern = text.isEmpty() ? null : "%" + text.replace("=", "==").replace("%", "=%").replace("_", "=_") + "%";
        PageQuery q = query == null ? new PageQuery() : new PageQuery(query.getPageNum(), query.getPageSize());
        int total = chatSessionMapper.countByUser(userId, pattern);
        int pages = Math.max(1, (int) (((long) total + q.getPageSize() - 1) / q.getPageSize()));
        // 先收敛页码再计算offset，防止极大pageNum溢出；空页回有效页。
        q.setPageNum(Math.min(q.getPageNum(), pages));
        return PageResult.of(total, q, chatSessionMapper.selectPageByUser(userId, q.getOffset(), q.getPageSize(), pattern).stream().map(ChatSessionRow::new).collect(Collectors.toList()));
    }

    @Override
    @Transactional
    public Long create(Long userId, String title) {
        requireUser(userId);
        String value = title == null ? "" : title.trim();
        if (value.isEmpty()) { value = "新会话"; }
        if (value.length() > 200) {
            throw new BizException(422, "会话标题最多200个字符");
        }
        ChatSession session = new ChatSession();
        session.setUserId(userId);
        session.setTitle(value);
        if (chatSessionMapper.insert(session) != 1 || session.getId() == null) {
            throw new BizException(500, "创建会话失败，请稍后重试");
        }
        return session.getId();
    }
}
