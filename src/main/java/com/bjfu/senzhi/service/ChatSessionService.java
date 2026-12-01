package com.bjfu.senzhi.service;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.entity.ChatSession;

/** userId必须由Controller从有效loginUser取得，不能绑定前端userId。 */
public interface ChatSessionService {
    PageResult<ChatSession> pageMine(Long userId, PageQuery query);
    Long create(Long userId, String title);
}
