package com.bjfu.senzhi.dto;

import com.bjfu.senzhi.entity.ChatSession;
import java.util.Date;

/** 页面投影，不暴露用户归属或删除标志。 */
public class ChatSessionRow {
    private final Long id;
    private final String title;
    private final Date createTime;
    public ChatSessionRow(ChatSession session) {
        id = session.getId(); title = session.getTitle(); createTime = session.getCreateTime();
    }
    public Long getId() { return id; }
    public String getTitle() { return title; }
    public Date getCreateTime() { return createTime; }
}
