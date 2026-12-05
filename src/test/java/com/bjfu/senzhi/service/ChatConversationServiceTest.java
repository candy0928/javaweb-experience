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
import java.lang.reflect.Proxy;
import java.util.*;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;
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
    @Test public void referencesDeduplicateByTypeAndIdWithinEachBot() {
        sources.add(reference("KNOWLEDGE",501L));sources.add(reference("KNOWLEDGE",501L));
        sources.add(reference("SPECIES",501L));
        service.send(3L,7L,"林地");
        assertEquals(2,messages.refs.size());
        assertEquals("KNOWLEDGE",messages.refs.get(0).getRefType());
        assertEquals("SPECIES",messages.refs.get(1).getRefType());
        for(AnswerReference ref:messages.refs)assertEquals(messages.inserted.get(1).getId(),ref.getMessageId());
    }
    @Test public void verifiedSourceIsSavedAgainstEachNewBotAndHistoryRemainsSimulated() throws Exception {
        useVerifiedSource();
        ChatConversationService transactional=transactionalService();
        transactional.send(3L,7L,"林地");transactional.send(3L,7L,"林地");
        assertEquals(4,messages.inserted.size());assertEquals(2,messages.refs.size());
        for(int pair=0;pair<2;pair++){
            ChatMessage bot=messages.inserted.get(pair*2+1);AnswerReference ref=messages.refs.get(pair);
            assertEquals("BOT",bot.getMsgType());assertEquals("TEMPLATE",bot.getAnswerMode());
            assertEquals(bot.getId(),ref.getMessageId());assertEquals("KNOWLEDGE",ref.getRefType());
            assertEquals(Long.valueOf(501L),ref.getRefId());
        }
        ChatDetail detail=transactional.detail(3L,7L);
        assertEquals("SIMULATED",detail.getResultSource());assertEquals(4,detail.getMessages().size());
        assertEquals(1,detail.getMessages().get(1).getReferences().size());
        assertEquals(1,detail.getMessages().get(3).getReferences().size());
    }
    @Test public void referenceInsertFailureRollsBackBothMessagesAndEarlierReference() {
        sources.add(reference("KNOWLEDGE",501L));sources.add(reference("KNOWLEDGE",502L));
        messages.failReferenceAt=2;
        try{transactionalService().send(3L,7L,"林地");fail();}catch(IllegalStateException expected){}
        assertTrue(messages.inserted.isEmpty());assertTrue(messages.refs.isEmpty());
    }
    @Test public void failedBotSaveDoesNotQueryKnowledgeOrLeaveUserMessage() throws Exception {
        messages.failMessageAt=2;
        inject("knowledgeSource",(ChatKnowledgeSource)(uid,q)->{throw new AssertionError("BOT must be saved first");});
        try{transactionalService().send(3L,7L,"林地");fail();}catch(IllegalStateException expected){}
        assertTrue(messages.inserted.isEmpty());assertTrue(messages.refs.isEmpty());
    }
    @Test public void referenceFailurePreservesPreviouslyCommittedConversation() {
        ChatConversationService transactional=transactionalService();
        transactional.send(3L,7L,"原有问题");
        ChatMessage priorBot=messages.inserted.get(1);
        sources.add(reference("KNOWLEDGE",501L));messages.failReferenceAt=1;
        try{transactional.send(3L,7L,"林地");fail();}catch(IllegalStateException expected){}
        assertEquals(2,messages.inserted.size());assertSame(priorBot,messages.inserted.get(1));
        assertTrue(messages.refs.isEmpty());
    }
    @Test public void historyHidesDescriptionWhenKnowledgeNoLongerAvailable() throws Exception {
        seedHistoryReference();
        inject("knowledgeSource",new ChatKnowledgeSource(){
            public List<AnswerReference> findVerifiedReferences(Long uid,String q){return Collections.emptyList();}
            public boolean isAvailable(String type,Long id){return false;}
        });
        ChatReferenceRow row=service.detail(3L,7L).getMessages().get(0).getReferences().get(0);
        assertFalse(row.isAvailable());
        assertNull(row.getRefDesc());
    }
    @Test public void historyKeepsDescriptionWhenKnowledgeStillAvailable() throws Exception {
        seedHistoryReference();
        inject("knowledgeSource",new ChatKnowledgeSource(){
            public List<AnswerReference> findVerifiedReferences(Long uid,String q){return Collections.emptyList();}
            public boolean isAvailable(String type,Long id){return true;}
        });
        ChatReferenceRow row=service.detail(3L,7L).getMessages().get(0).getReferences().get(0);
        assertTrue(row.isAvailable());
    }
    private void seedHistoryReference(){
        ChatMessage bot=new ChatMessage();bot.setId(101L);bot.setMsgType("BOT");bot.setContent("回答");messages.inserted.add(bot);
        AnswerReference ref=reference("KNOWLEDGE",501L);ref.setMessageId(101L);ref.setRefDesc("旧描述");messages.refs.add(ref);
    }
    private AnswerReference reference(String type,Long id){AnswerReference ref=new AnswerReference();ref.setRefType(type);ref.setRefId(id);return ref;}
    private void useVerifiedSource()throws Exception{
        KnowledgeEntity entity=new KnowledgeEntity();entity.setId(501L);entity.setName("林地");
        KnowledgeService owner=(KnowledgeService)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{KnowledgeService.class},(p,m,a)->{
            if("searchEntities".equals(m.getName()))return Arrays.asList(entity,entity);
            if("getEntity".equals(m.getName()))return entity;
            throw new AssertionError("Relation expansion must remain disabled: "+m.getName());
        });
        inject("knowledgeSource",new VerifiedKnowledgeSource(owner));
    }
    /** Spring executes the real @Transactional boundary; storage rollback is an in-memory model, not MySQL IT. */
    private ChatConversationService transactionalService(){
        AbstractPlatformTransactionManager manager=new AbstractPlatformTransactionManager(){
            int messageCount,referenceCount;
            protected Object doGetTransaction(){return new Object();}
            protected void doBegin(Object tx,TransactionDefinition definition){messageCount=messages.inserted.size();referenceCount=messages.refs.size();}
            protected void doCommit(DefaultTransactionStatus status){}
            protected void doRollback(DefaultTransactionStatus status){
                messages.inserted.subList(messageCount,messages.inserted.size()).clear();
                messages.refs.subList(referenceCount,messages.refs.size()).clear();
            }
        };
        ProxyFactory proxy=new ProxyFactory(service);
        proxy.addAdvice(new TransactionInterceptor(manager,new AnnotationTransactionAttributeSource()));
        return (ChatConversationService)proxy.getProxy();
    }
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
        boolean fail;int failMessageAt,failReferenceAt;List<ChatMessage> inserted=new ArrayList<>();List<AnswerReference> refs=new ArrayList<>();
        public int insert(ChatMessage m) { if(fail || inserted.size()+1==failMessageAt)return 0;m.setId(100L+inserted.size());inserted.add(m);return 1; }
        public int insertReference(AnswerReference ref) { if(refs.size()+1==failReferenceAt)return 0;refs.add(ref);return 1; }
        public List<ChatMessage> history(Long id,Long uid) { return new ArrayList<>(inserted); }
        public List<AnswerReference> references(Long id,Long uid) { return new ArrayList<>(refs); }
    }
}
