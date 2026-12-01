package com.bjfu.senzhi.service;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.dto.ChatSessionRow;

/** userId必须由Controller从有效loginUser取得，不能绑定前端userId。 */
public interface ChatSessionService {
    PageResult<ChatSessionRow> pageMine(Long userId, PageQuery query);
    PageResult<ChatSessionRow> pageMine(Long userId, PageQuery query, String keyword);
    Long create(Long userId, String title);
}
