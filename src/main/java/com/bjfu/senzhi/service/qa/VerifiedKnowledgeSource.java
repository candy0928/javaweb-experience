package com.bjfu.senzhi.service.qa;

import com.bjfu.senzhi.dto.species.KnowledgeRelationView;
import com.bjfu.senzhi.entity.AnswerReference;
import com.bjfu.senzhi.entity.KnowledgeEntity;
import com.bjfu.senzhi.service.KnowledgeService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * 成员5 的真实知识适配器：只调用成员4 的只读 {@link KnowledgeService}，
 * 不碰其 Mapper/SQL，也不把关键词本身当成来源。
 *
 * <p>检索策略：先从问题中做轻量关键词提取（去疑问词/停用词、按标点与并列词切分），
 * 最多查询 {@value #MAX_CANDIDATES} 个候选；合并去重后再用 {@code getEntity}
 * 逐条复核真实实体，最多产出 {@value #SEARCH_LIMIT} 条 KNOWLEDGE 引用。</p>
 *
 * <p>降级：知识查询（检索/详情）异常只在本适配器边界记录 warn 并返回空引用，
 * 保留原有模拟问答；本地 answer_reference 写入失败仍由调用方事务抛出。</p>
 */
@Service
public class VerifiedKnowledgeSource implements ChatKnowledgeSource {
    private static final Logger log = LoggerFactory.getLogger(VerifiedKnowledgeSource.class);
    private static final int SEARCH_LIMIT = 5;
    private static final int MAX_CANDIDATES = 6;
    private static final int MAX_VERIFY = 10;
    private static final int DESCRIPTION_LIMIT = 300;
    private static final int CANDIDATE_MAX_LENGTH = 30;

    /** 长词优先剥离，避免“有哪些”被拆成“有”“哪些”。 */
    private static final String[] LEADING = {
            "请帮我", "能告诉我", "我想了解", "我想知道", "我想问", "想了解", "想知道",
            "介绍一下", "说明一下", "告诉我", "请问", "请", "麻烦", "帮我",
            "如何", "怎么", "怎样", "为什么", "为何", "什么", "哪些", "哪里", "哪儿",
            "是否", "能否", "可以", "关于", "有关", "对于", "介绍一下", "介绍", "说明",
            "讲讲", "说说", "看看", "请问"
    };
    private static final String[] TRAILING = {
            "有哪些特点", "有什么特点", "是什么", "有哪些", "有什么", "怎么样", "怎么办",
            "在哪里", "在哪儿", "在什么地方", "介绍一下", "说明一下", "是什么行为",
            "的相关知识", "相关内容", "相关知识",
            "特点", "特征", "习性", "分布", "情况", "介绍", "说明", "知识", "内容",
            "问题", "答案", "时候", "动物", "植物", "鸟类", "以及", "还有", "怎么", "如何",
            "为什么", "吗", "呢", "吧", "呀", "啊", "的", "了"
    };

    private final KnowledgeService knowledge;

    public VerifiedKnowledgeSource(KnowledgeService knowledge) {
        this.knowledge = knowledge;
    }

    @Override
    public List<AnswerReference> findVerifiedReferences(Long userId, String question) {
        if (userId == null || userId <= 0 || question == null || question.trim().isEmpty()) {
            return Collections.emptyList();
        }
        try {
            return find(userId, question);
        } catch (RuntimeException error) {
            // 只在知识查询边界降级；不吞本地 answer_reference 写入异常。
            log.warn("知识检索不可用，本轮降级为无引用", error);
            return Collections.emptyList();
        }
    }

    private List<AnswerReference> find(Long userId, String question) {
        List<String> candidates = candidates(question);
        if (candidates.isEmpty()) {
            return Collections.emptyList();
        }
        Map<Long, KnowledgeEntity> matches = new LinkedHashMap<>();
        for (String keyword : candidates) {
            List<KnowledgeEntity> found = knowledge.searchEntities(keyword, null, SEARCH_LIMIT);
            if (found == null) {
                continue;
            }
            for (KnowledgeEntity match : found) {
                if (match != null && match.getId() != null && match.getId() > 0) {
                    matches.putIfAbsent(match.getId(), match);
                }
            }
        }
        List<AnswerReference> references = new ArrayList<>();
        int verified = 0;
        for (KnowledgeEntity match : matches.values()) {
            if (references.size() >= SEARCH_LIMIT || verified >= MAX_VERIFY) {
                break;
            }
            verified++;
            KnowledgeEntity entity = knowledge.getEntity(match.getId());
            // getEntity 是 owner 的 deleted=0 查询；详情消失/ID 不一致/不再匹配都不引用。
            if (entity == null || !match.getId().equals(entity.getId()) || !matchesAny(entity, candidates)) {
                continue;
            }
            AnswerReference reference = new AnswerReference();
            reference.setRefType("KNOWLEDGE");
            reference.setRefId(entity.getId());
            reference.setRefDesc(description(entity));
            references.add(reference);
        }
        return references;
    }

    /**
     * 历史 KNOWLEDGE 引用的当前有效性：仅当实体仍 deleted=0（owner 的 getEntity 口径）才可用。
     * 非 KNOWLEDGE 引用暂不启用来回校验（本轮只生成 KNOWLEDGE），保持原展示。
     * 查询异常按“不可用”处理，宁可显示不可用，也不展示旧描述。
     */
    @Override
    public boolean isAvailable(String refType, Long refId) {
        if (!"KNOWLEDGE".equals(refType)) {
            return true;
        }
        if (refId == null || refId <= 0) {
            return false;
        }
        try {
            return knowledge.getEntity(refId) != null;
        } catch (RuntimeException error) {
            log.warn("知识引用有效性复核失败，按不可用展示，refId=" + refId, error);
            return false;
        }
    }

    /**
     * Connect the actual relation contract without using its unresolved endpoint visibility rules
     * to generate citations or answer text. No web route or automatic relation expansion is enabled.
     */
    public List<KnowledgeRelationView> relationsOfEntity(Long entityId) {
        if (entityId == null || entityId <= 0 || knowledge.getEntity(entityId) == null) {
            return Collections.emptyList();
        }
        return knowledge.relationsOf("ENTITY", entityId);
    }

    private List<String> candidates(String question) {
        String normalized = question.trim().toLowerCase(Locale.ROOT);
        Set<String> values = new LinkedHashSet<>();
        for (String clause : normalized.split("[，。！？；：、,.!?;:\\s]+")) {
            if (clause.isEmpty()) {
                continue;
            }
            String stripped = strip(clause);
            add(values, stripped);
            // 长句去停用词后可能留下被疑问词隔开的实体片段，按内容片段继续提取。
            for (String segment : contentSegments(clause)) {
                add(values, strip(segment));
                add(values, segment);
            }
            add(values, clause);
            // 并列实体（A和B、A与B）先拆开，再各自去疑问词/内容片段。
            for (String part : clause.split("[和与及]")) {
                String value = strip(part);
                add(values, value);
                add(values, part);
                for (String segment : contentSegments(value)) {
                    add(values, strip(segment));
                    add(values, segment);
                }
            }
            if (values.size() >= MAX_CANDIDATES) {
                break;
            }
        }
        List<String> result = new ArrayList<>(values);
        return result.size() <= MAX_CANDIDATES ? result : result.subList(0, MAX_CANDIDATES);
    }

    private List<String> contentSegments(String clause) {
        String value = clause;
        for (String word : LEADING) {
            value = value.replace(word, " ");
        }
        for (String word : TRAILING) {
            value = value.replace(word, " ");
        }
        List<String> segments = new ArrayList<>();
        for (String segment : value.split("[\\s的是在了有和与及或吗呢吧呀啊]+")) {
            if (!segment.trim().isEmpty()) {
                segments.add(segment.trim());
            }
        }
        return segments;
    }

    private void add(Set<String> values, String value) {
        if (value == null) {
            return;
        }
        String candidate = value.trim();
        if (candidate.length() < 2 || candidate.length() > CANDIDATE_MAX_LENGTH) {
            return;
        }
        if (values.size() < MAX_CANDIDATES) {
            values.add(candidate);
        }
    }

    private String strip(String clause) {
        String value = clause;
        for (int round = 0; round < 4; round++) {
            String before = value;
            for (String word : LEADING) {
                if (value.startsWith(word)) {
                    value = value.substring(word.length());
                }
            }
            for (String word : TRAILING) {
                if (value.endsWith(word)) {
                    value = value.substring(0, value.length() - word.length());
                }
            }
            value = value.trim();
            if (value.equals(before)) {
                break;
            }
        }
        return value;
    }

    private boolean matchesAny(KnowledgeEntity entity, List<String> candidates) {
        for (String candidate : candidates) {
            if (contains(entity.getName(), candidate) || contains(entity.getIntro(), candidate)) {
                return true;
            }
        }
        return false;
    }

    private boolean contains(String value, String literal) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(literal);
    }

    private String description(KnowledgeEntity entity) {
        StringBuilder value = new StringBuilder("相关知识参考：");
        if (entity.getName() != null) value.append(entity.getName());
        if (entity.getSource() != null && !entity.getSource().trim().isEmpty()) {
            value.append("；来源：").append(entity.getSource().trim());
        }
        if (entity.getIntro() != null && !entity.getIntro().trim().isEmpty()) {
            value.append("；摘要：").append(entity.getIntro().trim());
        }
        String text = value.toString();
        return text.codePointCount(0, text.length()) <= DESCRIPTION_LIMIT ? text
                : text.substring(0, text.offsetByCodePoints(0, DESCRIPTION_LIMIT));
    }
}
