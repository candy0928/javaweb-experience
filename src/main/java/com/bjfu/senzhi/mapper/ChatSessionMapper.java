package com.bjfu.senzhi.mapper;

import com.bjfu.senzhi.entity.ChatSession;
import org.apache.ibatis.annotations.Param;
import java.util.List;

public interface ChatSessionMapper {
    ChatSession findOwned(@Param("sessionId") Long sessionId, @Param("userId") Long userId);
    ChatSession lockOwned(@Param("sessionId") Long sessionId, @Param("userId") Long userId);
    int insert(ChatSession session);
    int countByUser(@Param("userId") Long userId, @Param("keyword") String keyword);
    List<ChatSession> selectPageByUser(@Param("userId") Long userId,
                                       @Param("offset") int offset, @Param("limit") int limit, @Param("keyword") String keyword);
}
