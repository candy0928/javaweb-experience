package com.bjfu.senzhi.service.qa;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import java.io.InputStream;
import java.util.List;
import java.util.Locale;
/** 确定性匹配：完整问题优先，其次按文件顺序命中任意关键词，最后固定未命中提示。 */
@Service
public class MockAnswerEngine {
    private final List<Template> templates;
    public MockAnswerEngine() {
        try (InputStream in=getClass().getResourceAsStream("/qa/m5-qa-templates.json")) {
            if (in==null) { throw new IllegalStateException("问答模板资源不存在"); }
            templates=new ObjectMapper().readValue(in, new TypeReference<List<Template>>() {});
            if (templates.size()!=20) { throw new IllegalStateException("需要20组问答模板"); }
        } catch (Exception e) { throw new IllegalStateException("加载模拟问答模板失败",e); }
    }
    public Answer answer(String question) {
        String text=question.trim().toLowerCase(Locale.ROOT);
        for (Template t:templates) {
            if (t.question.toLowerCase(Locale.ROOT).equals(text)) {
                return new Answer("TEMPLATE",t.answer);
            }
        }
        for (Template t:templates) {
            for (String keyword:t.keywords) {
                if (text.contains(keyword.toLowerCase(Locale.ROOT))) {
                    return new Answer("KEYWORD",t.answer);
                }
            }
        }
        return new Answer("TEMPLATE","当前模拟问答未命中已有模板，请尝试描述物种、影像采集、观察记录或平台操作问题。本回答不是大模型生成，相关知识参考以实际列出的来源为准。");
    }
    public static class Template {
        public String id, category, question, answer, sourceNote;
        public List<String> keywords;
    }
    public static class Answer {
        public final String mode, content;
        public Answer(String mode,String content) {
            this.mode=mode;
            this.content=content;
        }
    }
}
