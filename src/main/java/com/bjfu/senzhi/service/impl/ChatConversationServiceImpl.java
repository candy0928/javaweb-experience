package com.bjfu.senzhi.service.impl;
import com.bjfu.senzhi.dto.*;
import com.bjfu.senzhi.entity.*;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.ChatMessageMapper;
import com.bjfu.senzhi.mapper.ChatSessionMapper;
import com.bjfu.senzhi.service.ChatConversationService;
import com.bjfu.senzhi.service.qa.ChatKnowledgeSource;
import com.bjfu.senzhi.service.qa.MockAnswerEngine;
import com.bjfu.senzhi.util.StatusDict;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
@Service
public class ChatConversationServiceImpl implements ChatConversationService {
    public static final int MAX_QUESTION_LENGTH=2000;
    @Autowired private ChatSessionMapper sessionMapper;
    @Autowired private ChatMessageMapper messageMapper;
    @Autowired private MockAnswerEngine answerEngine;
    /** 可选大模型：api_config 启用时才调用，未启用/失败自动回退本地模板。 */
    @Autowired(required = false) private com.bjfu.senzhi.service.qa.LlmChatClient llm;
    @Autowired private ChatKnowledgeSource knowledgeSource;
    private void identity(Long userId, Long sessionId) {
        if (userId==null || userId<=0) { throw new BizException(401,"请先登录"); }
        if (sessionId==null || sessionId<=0) { throw new BizException(404,"会话不存在或不可访问"); }
    }
    private ChatSession requireSession(ChatSession row) {
        if (row==null) { throw new BizException(404,"会话不存在或不可访问"); }
        return row;
    }
    @Transactional(readOnly=true)
    public ChatDetail detail(Long userId, Long sessionId) {
        identity(userId,sessionId);
        ChatSession row=requireSession(sessionMapper.findOwned(sessionId,userId));
        Map<Long,List<ChatReferenceRow>> refs=new HashMap<>();
        Map<String,Boolean> availability=new HashMap<>();
        for (AnswerReference ref:messageMapper.references(sessionId,userId)) {
            String key=(ref.getRefType()==null?"":ref.getRefType())+":"+ref.getRefId();
            Boolean available=availability.get(key);
            if (available==null) {
                // 历史引用按 owner 当前可见性复核；同一引用在一次详情请求内只查一次。
                available=knowledgeSource.isAvailable(ref.getRefType(),ref.getRefId());
                availability.put(key,available);
            }
            refs.computeIfAbsent(ref.getMessageId(), k->new ArrayList<>()).add(new ChatReferenceRow(ref,available));
        }
        List<ChatMessageRow> messages=new ArrayList<>();
        for (ChatMessage message:messageMapper.history(sessionId,userId)) {
            messages.add(new ChatMessageRow(message,refs.getOrDefault(message.getId(),Collections.emptyList())));
        }
        return new ChatDetail(new ChatSessionRow(row),messages);
    }
    @Transactional
    public void send(Long userId, Long sessionId, String question) {
        identity(userId,sessionId);
        String text=question==null ? "" : question.trim();
        if (text.isEmpty() || text.length()>MAX_QUESTION_LENGTH) { throw new BizException(422,"问题需为1至2000个字符"); }
        // 锁本人有效会话，串行化同一会话的问答对；其他写入口也须先锁父行。
        requireSession(sessionMapper.lockOwned(sessionId,userId));
        // 先做知识检索：既作为引用落库，也作为大模型上下文（轻量 RAG）
        java.util.List<AnswerReference> verified = knowledgeSource.findVerifiedReferences(userId, text);
        java.util.List<String> context = new java.util.ArrayList<String>();
        for (AnswerReference ref : verified) {
            if (ref != null && ref.getRefDesc() != null) context.add(ref.getRefDesc());
        }
        // 默认走本地模板；只有 api_config 显式启用大模型时才调用，失败自动回退模板
        String llmAnswer = llm == null ? null : llm.ask(text, context);
        MockAnswerEngine.Answer answer = llmAnswer == null
                ? answerEngine.answer(text)
                : new MockAnswerEngine.Answer("REMOTE_MODEL", llmAnswer);
        ChatMessage user=message(sessionId,"USER",text,null);
        save(user);
        ChatMessage bot=message(sessionId,"BOT",answer.content,answer.mode);
        save(bot);
        Set<String> referenceKeys=new HashSet<>();
        for (AnswerReference ref:verified) {
            if (ref==null || ref.getRefId()==null || ref.getRefId()<=0 || !StatusDict.isValid(StatusDict.REF_TYPE,ref.getRefType())) {
                throw new IllegalStateException("来源适配器返回了无效引用");
            }
            if (!referenceKeys.add(ref.getRefType()+":"+ref.getRefId())) { continue; }
            ref.setMessageId(bot.getId());
            if (messageMapper.insertReference(ref)!=1) { throw new IllegalStateException("引用写入失败"); }
        }
    }
    private void save(ChatMessage value) {
        if (messageMapper.insert(value)!=1 || value.getId()==null) { throw new IllegalStateException("消息写入失败"); }
    }
    private ChatMessage message(Long sessionId,String type,String content,String mode) {
        ChatMessage value=new ChatMessage();value.setSessionId(sessionId);value.setMsgType(type);value.setContent(content);value.setAnswerMode(mode);return value;
    }
}
