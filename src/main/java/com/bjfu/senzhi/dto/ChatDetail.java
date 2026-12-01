package com.bjfu.senzhi.dto;
import java.util.List;
import com.bjfu.senzhi.util.StatusDict;
public class ChatDetail {
    private final ChatSessionRow session;
    private final List<ChatMessageRow> messages;
    public ChatDetail(ChatSessionRow session, List<ChatMessageRow> messages) { this.session=session; this.messages=messages; }
    public ChatSessionRow getSession() { return session; }
    public List<ChatMessageRow> getMessages() { return messages; }
    public String getResultSource() { return "SIMULATED"; }
    public String getResultSourceLabel() { return StatusDict.label(StatusDict.RESULT_SOURCE, getResultSource()); }
}
