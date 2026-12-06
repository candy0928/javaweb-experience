package com.bjfu.senzhi.service;

import com.bjfu.senzhi.dto.ChatDetail;
import com.bjfu.senzhi.dto.ChatMessageRow;
import com.bjfu.senzhi.dto.ChatReferenceRow;
import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.exception.BizException;
import org.junit.*;
import org.springframework.context.support.ClassPathXmlApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.context.request.*;
import javax.servlet.http.HttpServletRequest;
import javax.sql.DataSource;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;
import static org.junit.Assert.*;

/**
 * 真实 Spring/MySQL 知识引用验证：独立库、独立端口，不连接正式库。
 * 覆盖：自然语言命中、短问题命中、无关问题、引用落库到本次 BOT、实体删除后历史引用不可用、他人会话不可见。
 * 运行：M5_KNOWLEDGE_IT=YES M5_KNOWLEDGE_DB=senzhi_m5_knowledge_xxx
 *       mvn -Dtest=ChatKnowledgeDatabaseIT test
 */
public class ChatKnowledgeDatabaseIT {
    private static ClassPathXmlApplicationContext context;
    private static ChatSessionService sessions;
    private static ChatConversationService conversation;
    private static JdbcTemplate jdbc;

    private static void login(long id) {
        SysUser user = new SysUser(); user.setId(id); user.setStatus("ENABLED");
        HttpServletRequest request = (HttpServletRequest) Proxy.newProxyInstance(
                ChatKnowledgeDatabaseIT.class.getClassLoader(), new Class[]{HttpServletRequest.class},
                (proxy, method, args) -> method.getName().equals("getAttribute") ? user : null);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }

    @BeforeClass public static void open() throws Exception {
        Assume.assumeTrue("YES".equals(System.getenv("M5_KNOWLEDGE_IT")));
        String db = System.getenv("M5_KNOWLEDGE_DB");
        assertNotNull(db);
        assertTrue(db.matches("senzhi_m5_knowledge_[a-z0-9_]+"));
        Properties local = new Properties();
        try (InputStream in = ChatKnowledgeDatabaseIT.class.getResourceAsStream("/jdbc.properties.local")) {
            assertNotNull("缺少本机隔离库配置 jdbc.properties.local", in);
            local.load(new InputStreamReader(in, "UTF-8"));
        }
        assertTrue(local.getProperty("jdbc.url").startsWith("jdbc:mysql://127.0.0.1:13368/" + db + "?"));
        context = new ClassPathXmlApplicationContext("spring/spring-context.xml");
        jdbc = new JdbcTemplate(context.getBean(DataSource.class));
        com.bjfu.senzhi.support.TestDatabaseGuard.requireIsolated(context.getBean(DataSource.class));
        assertEquals(Integer.valueOf(13368), jdbc.queryForObject("SELECT @@port", Integer.class));
        assertEquals(db, jdbc.queryForObject("SELECT DATABASE()", String.class));
        assertEquals(Integer.valueOf(0), jdbc.queryForObject("SELECT COUNT(*) FROM answer_reference", Integer.class));
        assertTrue(jdbc.queryForObject("SELECT COUNT(*) FROM knowledge_entity WHERE deleted=0", Integer.class) >= 15);
        sessions = context.getBean(ChatSessionService.class);
        conversation = context.getBean(ChatConversationService.class);
    }

    @AfterClass public static void close() {
        RequestContextHolder.resetRequestAttributes();
        if (context != null) context.close();
    }

    private Long send(String question) {
        login(3);
        Long session = sessions.create(3L, "M5KNOW-" + UUID.randomUUID());
        conversation.send(3L, session, question);
        return session;
    }

    private Long bot(Long session) {
        return jdbc.queryForObject("SELECT id FROM chat_message WHERE session_id=? AND msg_type='BOT' ORDER BY id DESC LIMIT 1", Long.class, session);
    }

    private List<Map<String, Object>> references(Long bot) {
        return jdbc.queryForList("SELECT ref_type,ref_id,ref_desc FROM answer_reference WHERE message_id=?", bot);
    }

    /** 用户问题包含实体名称：提取后命中真实 seed 实体“温带落叶阔叶林”。 */
    @Test public void naturalLanguageQuestionCitesRealEntity() {
        Long session = send("温带落叶阔叶林有哪些特点？");
        Long entityId = jdbc.queryForObject("SELECT id FROM knowledge_entity WHERE name='温带落叶阔叶林' AND deleted=0", Long.class);
        List<Map<String, Object>> refs = references(bot(session));
        assertEquals(1, refs.size());
        assertEquals("KNOWLEDGE", refs.get(0).get("ref_type"));
        assertEquals(entityId.longValue(), ((Number) refs.get(0).get("ref_id")).longValue());
        assertTrue(String.valueOf(refs.get(0).get("ref_desc")).contains("温带落叶阔叶林"));
        assertTrue(String.valueOf(refs.get(0).get("ref_desc")).contains("课程设计构造数据"));
    }

    /** 实体名称包含用户问题：短问题“阔叶林”仍命中同一实体。 */
    @Test public void shortQuestionInsideEntityNameStillCites() {
        Long session = send("阔叶林");
        List<Map<String, Object>> refs = references(bot(session));
        assertEquals(1, refs.size());
        assertEquals("温带落叶阔叶林",
                jdbc.queryForObject("SELECT name FROM knowledge_entity WHERE id=?", String.class, refs.get(0).get("ref_id")));
    }

    /** 无关问题不产生引用，但 USER/BOT 仍正常保存。 */
    @Test public void unrelatedQuestionKeepsAnswerWithoutReference() {
        Long session = send("zz-今天天气怎么样");
        assertEquals(Integer.valueOf(2),
                jdbc.queryForObject("SELECT COUNT(*) FROM chat_message WHERE session_id=?", Integer.class, session));
        assertTrue(references(bot(session)).isEmpty());
    }

    /** 实体逻辑删除后，历史引用标记不可用，且详情不返回异常。 */
    @Test public void deletedEntityMakesHistoricalReferenceUnavailable() {
        Long session = send("温带落叶阔叶林有哪些特点？");
        Long entityId = jdbc.queryForObject("SELECT id FROM knowledge_entity WHERE name='温带落叶阔叶林' AND deleted=0", Long.class);
        jdbc.update("UPDATE knowledge_entity SET deleted=1 WHERE id=?", entityId);
        try {
            ChatDetail detail = conversation.detail(3L, session);
            boolean seen = false;
            for (ChatMessageRow message : detail.getMessages()) {
                for (ChatReferenceRow ref : message.getReferences()) {
                    if ("KNOWLEDGE".equals(ref.getRefType())) {
                        assertFalse(ref.isAvailable());
                        seen = true;
                    }
                }
            }
            assertTrue("应能看到历史引用并标记不可用", seen);
        } finally {
            jdbc.update("UPDATE knowledge_entity SET deleted=0 WHERE id=?", entityId);
        }
    }

    /** 他人不能读取本会话及引用。 */
    @Test public void otherUserCannotReadSessionReferences() {
        Long session = send("温带落叶阔叶林有哪些特点？");
        login(8);
        try {
            conversation.detail(8L, session);
            fail();
        } catch (BizException expected) {
            assertEquals(404, expected.getCode());
        }
    }
}
