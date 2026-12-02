package com.bjfu.senzhi.dto;
import com.bjfu.senzhi.entity.ChatMessage;
import com.bjfu.senzhi.util.StatusDict;
import java.util.Date;
import java.util.List;
public class ChatMessageRow {
    private final ChatMessage message;
    private final List<ChatReferenceRow> references;
    public ChatMessageRow(ChatMessage message, List<ChatReferenceRow> references) { this.message=message; this.references=references; }
    public Long getId() { return message.getId(); }
    public String getContent() { return message.getContent(); }
    public String getMsgType() { return message.getMsgType(); }
    public String getTypeLabel() { return StatusDict.label(StatusDict.CHAT_MSG, message.getMsgType()); }
    public String getModeLabel() { return message.getAnswerMode()==null ? "" : StatusDict.label(StatusDict.ANSWER_MODE, message.getAnswerMode()); }
    public Date getCreateTime() { return message.getCreateTime(); }
    public List<ChatReferenceRow> getReferences() { return references; }
}
