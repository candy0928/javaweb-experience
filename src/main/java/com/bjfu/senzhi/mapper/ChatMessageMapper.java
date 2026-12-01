package com.bjfu.senzhi.mapper;
import com.bjfu.senzhi.entity.ChatMessage;
import com.bjfu.senzhi.entity.AnswerReference;
import org.apache.ibatis.annotations.Param;
import java.util.List;
public interface ChatMessageMapper {
    int insert(ChatMessage message);
    int insertReference(AnswerReference reference);
    List<ChatMessage> history(@Param("sessionId") Long sessionId, @Param("userId") Long userId);
    List<AnswerReference> references(@Param("sessionId") Long sessionId, @Param("userId") Long userId);
}
