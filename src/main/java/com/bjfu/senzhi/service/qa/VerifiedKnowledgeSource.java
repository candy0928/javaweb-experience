package com.bjfu.senzhi.service.qa;

import com.bjfu.senzhi.dto.species.KnowledgeRelationView;
import com.bjfu.senzhi.entity.AnswerReference;
import com.bjfu.senzhi.entity.KnowledgeEntity;
import com.bjfu.senzhi.service.KnowledgeService;
import org.springframework.stereotype.Service;

import java.util.*;

/** Members' shared knowledge is queried through its owner service, never static seed IDs. */
@Service
public class VerifiedKnowledgeSource implements ChatKnowledgeSource {
    private static final int SEARCH_LIMIT = 5;
    private static final int DESCRIPTION_LIMIT = 300;
    private final KnowledgeService knowledge;

    public VerifiedKnowledgeSource(KnowledgeService knowledge) {
        this.knowledge = knowledge;
    }

    @Override
    public List<AnswerReference> findVerifiedReferences(Long userId, String question) {
        if (userId == null || userId <= 0 || question == null || question.trim().isEmpty()) {
            return Collections.emptyList();
        }
        // A blank public search lists entities; it must never become a fallback citation.
        String keyword = question.trim();
        List<KnowledgeEntity> matches = knowledge.searchEntities(keyword, null, SEARCH_LIMIT);
        if (matches == null || matches.isEmpty()) {
            return Collections.emptyList();
        }
        List<AnswerReference> references = new ArrayList<>();
        Set<Long> visited = new HashSet<>();
        for (KnowledgeEntity match : matches.subList(0, Math.min(matches.size(), SEARCH_LIMIT))) {
            if (match == null || match.getId() == null || match.getId() <= 0 || !visited.add(match.getId())) {
                continue;
            }
            KnowledgeEntity entity = knowledge.getEntity(match.getId());
            // getEntity is the owner's deleted=0 lookup; selected fields need not include deleted.
            if (entity == null || !match.getId().equals(entity.getId()) || !matches(keyword, entity)) {
                continue;
            }
            AnswerReference reference = new AnswerReference();
            reference.setRefType("KNOWLEDGE");
            reference.setRefId(entity.getId());
            reference.setRefDesc(description(entity));
            references.add(reference);
        }
        // SPECIES references and relation-derived citations await the remaining contract decisions.
        return references;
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

    private boolean matches(String keyword, KnowledgeEntity entity) {
        String literal = keyword.toLowerCase(Locale.ROOT);
        return contains(entity.getName(), literal) || contains(entity.getIntro(), literal);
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
