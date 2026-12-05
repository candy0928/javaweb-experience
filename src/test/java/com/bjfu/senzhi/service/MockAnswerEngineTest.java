package com.bjfu.senzhi.service;
import com.bjfu.senzhi.service.qa.MockAnswerEngine;
import org.junit.Test;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import java.util.*;
import static org.junit.Assert.*;
public class MockAnswerEngineTest {
    @Test public void twentyTemplatesCoverFourCategoriesAndExactMatches() throws Exception {
        List<MockAnswerEngine.Template> rows=new ObjectMapper().readValue(getClass().getResourceAsStream("/qa/m5-qa-templates.json"),new TypeReference<List<MockAnswerEngine.Template>>(){});
        assertEquals(20,rows.size());Set<String> categories=new HashSet<>();MockAnswerEngine engine=new MockAnswerEngine();
        for(MockAnswerEngine.Template row:rows) { categories.add(row.category);assertFalse(row.keywords.isEmpty());assertTrue(row.sourceNote.contains("待对接"));assertEquals("TEMPLATE",engine.answer(row.question).mode);assertEquals(row.answer,engine.answer(row.question).content); }
        assertEquals(4,categories.size());
    }
    @Test public void keywordAndFallbackAreHonestAndDeterministic() {
        MockAnswerEngine engine=new MockAnswerEngine();assertEquals("KEYWORD",engine.answer("请告诉我如何创建会话吧").mode);
        MockAnswerEngine.Answer fallback=engine.answer("zz-no-match-987");assertEquals("TEMPLATE",fallback.mode);assertTrue(fallback.content.contains("未命中"));assertEquals(fallback.content,engine.answer("zz-no-match-987").content);
        assertTrue(fallback.content.contains("相关知识参考"));assertFalse(fallback.content.contains("暂无可核验的知识引用"));
    }
}
