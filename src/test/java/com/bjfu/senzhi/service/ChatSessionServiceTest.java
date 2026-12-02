package com.bjfu.senzhi.service;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.entity.ChatSession;
import com.bjfu.senzhi.dto.ChatSessionRow;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.ChatSessionMapper;
import com.bjfu.senzhi.service.impl.ChatSessionServiceImpl;
import org.junit.Before;
import org.junit.Test;
import java.lang.reflect.Field;
import java.util.Collections;
import java.util.List;
import static org.junit.Assert.*;

public class ChatSessionServiceTest {
    private ChatSessionServiceImpl service;
    private RecordingMapper mapper;
    @Before public void setup() throws Exception {
        service = new ChatSessionServiceImpl(); mapper = new RecordingMapper();
        Field f = ChatSessionServiceImpl.class.getDeclaredField("chatSessionMapper");
        f.setAccessible(true); f.set(service, mapper);
    }
    @Test public void unauthenticatedCreateCannotReachMapper() {
        try { service.create(null, "x"); fail(); } catch (BizException e) { assertEquals(401,e.getCode()); }
        assertNull(mapper.inserted);
    }
    @Test public void unauthenticatedListCannotReachMapper() {
        try { service.pageMine(null,new PageQuery()); fail(); } catch (BizException e) { assertEquals(401,e.getCode()); }
        assertNull(mapper.queriedUser);
    }
    @Test public void createsDefaultTitleForTrustedUser() {
        assertEquals(Long.valueOf(42),service.create(3L,"  "));
        assertEquals("新会话",mapper.inserted.getTitle());
        assertEquals(Long.valueOf(3),mapper.inserted.getUserId());
    }
    @Test public void excessiveTitleNeverWrites() {
        StringBuilder s = new StringBuilder(); for(int i=0;i<201;i++)s.append('a');
        try { service.create(3L,s.toString()); fail(); } catch(BizException e) { assertEquals(422,e.getCode()); }
        assertNull(mapper.inserted);
    }
    @Test public void pageUsesOnlyTrustedOwnerAndClampsOverflow() {
        mapper.total=21;
        PageResult<ChatSessionRow> p=service.pageMine(7L,new PageQuery(Integer.MAX_VALUE,10));
        assertEquals(Long.valueOf(7),mapper.queriedUser); assertEquals(20,mapper.offset);
        assertEquals(3,p.getPageNum()); assertEquals(21,p.getTotal());
    }
    @Test public void emptyListHasValidFirstPage() {
        PageResult<ChatSessionRow> p=service.pageMine(3L,new PageQuery(999,999));
        assertEquals(1,p.getPageNum()); assertEquals(10,p.getPageSize()); assertTrue(p.getList().isEmpty());
    }
    @Test public void failedInsertIsNotReportedAsSuccess() {
        mapper.failInsert=true;
        try { service.create(3L,"x"); fail(); } catch(BizException e) { assertEquals(500,e.getCode()); }
    }
    @Test public void keywordUsesLiteralWildcardsAndSameCountFilter() {
        service.pageMine(3L, new PageQuery(), "  50%_物种=  ");
        assertEquals("%50=%=_物种==%", mapper.pattern);
        assertEquals(mapper.pattern, mapper.listPattern);
    }
    @Test public void sessionListReturnsPageProjection() {
        ChatSession row = new ChatSession(); row.setId(8L); row.setTitle("标题");
        mapper.rows = Collections.singletonList(row);
        assertEquals("标题", service.pageMine(3L, null).getList().get(0).getTitle());
    }
    private static class RecordingMapper implements ChatSessionMapper {
        public ChatSession findOwned(Long sessionId, Long userId) { return null; }
        public ChatSession lockOwned(Long sessionId, Long userId) { return null; }
        ChatSession inserted; Long queriedUser; int total,offset; boolean failInsert;
        String pattern, listPattern;
        List<ChatSession> rows = Collections.emptyList();
        public int insert(ChatSession s) { inserted=s; if(failInsert)return 0; s.setId(42L); return 1; }
        public int countByUser(Long id, String keyword) { queriedUser=id;pattern=keyword; return total; }
        public List<ChatSession> selectPageByUser(Long id,int from,int limit,String keyword) { queriedUser=id;offset=from;listPattern=keyword;return rows; }
    }
}
