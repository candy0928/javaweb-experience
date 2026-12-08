package com.bjfu.senzhi.dto;
import java.util.List;
import com.bjfu.senzhi.util.StatusDict;
public class ChatDetail {
    private final ChatSessionRow session;
    private final List<ChatMessageRow> messages;
    public ChatDetail(ChatSessionRow session, List<ChatMessageRow> messages) { this.session=session; this.messages=messages; }
    public ChatSessionRow getSession() { return session; }
    public List<ChatMessageRow> getMessages() { return messages; }
    /** 以最近一条机器回答的模式为准：REMOTE_MODEL 视为真实模型回答，其余为模拟。 */
    public String getResultSource() {
        if (messages != null) {
            for (int i = messages.size() - 1; i >= 0; i--) {
                ChatMessageRow row = messages.get(i);
                if (row != null && "BOT".equals(row.getMsgType())) {
                    // REMOTE_MODEL 标签来自 ANSWER_MODE 字典；用标签反查模式值
                    return "外部模型".equals(row.getModeLabel()) ? "MODEL" : "SIMULATED";
                }
            }
        }
        return "SIMULATED";
    }

    public boolean isModelAnswer() { return "MODEL".equals(getResultSource()); }
    public String getResultSourceLabel() { return StatusDict.label(StatusDict.RESULT_SOURCE, getResultSource()); }
}
