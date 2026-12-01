package com.bjfu.senzhi.service;
import com.bjfu.senzhi.dto.ChatDetail;
/** userId仅接受登录态身份；前端仅可指定sessionId和问题正文。 */
public interface ChatConversationService {
    ChatDetail detail(Long userId, Long sessionId);
    void send(Long userId, Long sessionId, String question);
}
