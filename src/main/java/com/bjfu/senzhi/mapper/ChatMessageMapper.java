package com.bjfu.senzhi.mapper;
import com.bjfu.senzhi.entity.ChatMessage;
import com.bjfu.senzhi.entity.AnswerReference;
import org.apache.ibatis.annotations.Param;
import java.util.List;
public interface ChatMessageMapper {
    ChatMessage findOwnedBot(@Param("messageId") Long messageId, @Param("userId") Long userId);
    ChatMessage lockOwnedBot(@Param("messageId") Long messageId, @Param("userId") Long userId);
    String questionBeforeBot(@Param("messageId") Long messageId, @Param("userId") Long userId);
    int insert(ChatMessage message);
    int insertReference(AnswerReference reference);
    List<ChatMessage> history(@Param("sessionId") Long sessionId, @Param("userId") Long userId);
    List<AnswerReference> references(@Param("sessionId") Long sessionId, @Param("userId") Long userId);
}
