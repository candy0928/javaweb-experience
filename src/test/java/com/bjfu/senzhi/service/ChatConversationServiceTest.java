package com.bjfu.senzhi.service;
import com.bjfu.senzhi.dto.*;
import com.bjfu.senzhi.entity.*;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.*;
import com.bjfu.senzhi.service.impl.ChatConversationServiceImpl;
import com.bjfu.senzhi.service.qa.*;
import org.junit.Before;
import org.junit.Test;
import java.lang.reflect.Field;
import java.util.*;
import static org.junit.Assert.*;
/** 替身验证业务分支，事务回滚另用真实HTTP/MySQL验收。引用正向仅是内部边界测试。 */
public class ChatConversationServiceTest {
    private ChatConversationServiceImpl service;
    private Sessions sessions;
    private Messages messages;
    private List<AnswerReference> sources;
    @Before public void setup() throws Exception {
        service=new ChatConversationServiceImpl();sessions=new Sessions();messages=new Messages();sources=new ArrayList<>();
        inject("sessionMapper",sessions);inject("messageMapper",messages);inject("answerEngine",new MockAnswerEngine());
        inject("knowledgeSource",(ChatKnowledgeSource)(userId,question)->sources);
    }
    private void inject(String name,Object value) throws Exception { Field f=service.getClass().getDeclaredField(name);f.setAccessible(true);f.set(service,value); }
    private void rejected(int code,Runnable action) { try { action.run();fail("expected rejection"); } catch(BizException e) { assertEquals(code,e.getCode()); } }
    @Test public void unauthenticatedNeverReachesStorage() { rejected(401,()->service.send(null,1L,"问题"));rejected(401,()->service.detail(null,1L));assertEquals(0,sessions.calls); }
    @Test public void invalidSessionIdIs404() { rejected(404,()->service.detail(3L,-1L));assertEquals(0,sessions.calls); }
    @Test public void missingOtherOrDeletedSessionIs404() { sessions.visible=false;rejected(404,()->service.detail(3L,7L));rejected(404,()->service.send(3L,7L,"问题"));assertTrue(messages.inserted.isEmpty()); }
    @Test public void blankAndOversizeQuestionsDoNotWrite() { rejected(422,()->service.send(3L,7L,"  "));char[] chars=new char[2001];Arrays.fill(chars,'x');rejected(422,()->service.send(3L,7L,new String(chars)));assertTrue(messages.inserted.isEmpty()); }
    @Test public void savesUserAndBotWithModeAndNoInventedReferences() { service.send(3L,7L,"如何创建问答会话？");assertEquals(2,messages.inserted.size());assertEquals("USER",messages.inserted.get(0).getMsgType());assertNull(messages.inserted.get(0).getAnswerMode());assertEquals("BOT",messages.inserted.get(1).getMsgType());assertEquals("TEMPLATE",messages.inserted.get(1).getAnswerMode());assertEquals(Long.valueOf(3),sessions.user);assertTrue(messages.refs.isEmpty()); }
    @Test public void sourceBoundaryReferencesLinkToBotOnly() { AnswerReference ref=new AnswerReference();ref.setRefType("SPECIES");ref.setRefId(42L);sources.add(ref);service.send(3L,7L,"问题");assertEquals(messages.inserted.get(1).getId(),ref.getMessageId());assertEquals(1,messages.refs.size()); }
    @Test public void invalidGuideReferenceFails() { AnswerReference ref=new AnswerReference();ref.setRefType("GUIDE");ref.setRefId(42L);sources.add(ref);try { service.send(3L,7L,"问题");fail(); } catch(IllegalStateException expected) { assertTrue(messages.refs.isEmpty()); } }
    @Test public void insertFailureIsNotReportedAsSuccess() { messages.fail=true;try { service.send(3L,7L,"问题");fail(); } catch(IllegalStateException expected) { assertTrue(messages.refs.isEmpty()); } }
    @Test public void detailUsesTrustedOwnerAndReturnsDTO() { ChatDetail detail=service.detail(3L,7L);assertEquals(Long.valueOf(3),sessions.user);assertEquals("会话",detail.getSession().getTitle());assertEquals("SIMULATED",detail.getResultSource());assertTrue(detail.getMessages().isEmpty()); }
    private static class Sessions implements ChatSessionMapper {
        boolean visible=true;int calls;Long user;
        public ChatSession findOwned(Long id,Long uid) { calls++;user=uid;if(!visible)return null;ChatSession s=new ChatSession();s.setId(id);s.setTitle("会话");return s; }
        public ChatSession lockOwned(Long id,Long uid) { return findOwned(id,uid); }
        public int insert(ChatSession s) { return 1; }
        public int countByUser(Long uid,String keyword) { return 0; }
        public List<ChatSession> selectPageByUser(Long uid,int offset,int limit,String keyword) { return Collections.emptyList(); }
    }
    private static class Messages implements ChatMessageMapper {
        public ChatMessage findOwnedBot(Long id,Long user){throw new AssertionError("not used by conversation");}
        public ChatMessage lockOwnedBot(Long id,Long user){throw new AssertionError("not used by conversation");}
        public String questionBeforeBot(Long id,Long user){throw new AssertionError("not used by conversation");}
        boolean fail;List<ChatMessage> inserted=new ArrayList<>();List<AnswerReference> refs=new ArrayList<>();
        public int insert(ChatMessage m) { if(fail)return 0;m.setId(100L+inserted.size());inserted.add(m);return 1; }
        public int insertReference(AnswerReference ref) { refs.add(ref);return 1; }
        public List<ChatMessage> history(Long id,Long uid) { return Collections.emptyList(); }
        public List<AnswerReference> references(Long id,Long uid) { return Collections.emptyList(); }
    }
}
