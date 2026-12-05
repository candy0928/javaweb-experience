package com.bjfu.senzhi.service.qa;

import com.bjfu.senzhi.dto.species.KnowledgeRelationView;
import com.bjfu.senzhi.entity.AnswerReference;
import com.bjfu.senzhi.entity.KnowledgeEntity;
import com.bjfu.senzhi.service.KnowledgeService;
import org.junit.*;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.util.*;
import static org.junit.Assert.*;

/** Contract unit tests with explicit service fixtures, not evidence of live database IDs. */
public class VerifiedKnowledgeSourceTest {
    private Fixture knowledge;
    private VerifiedKnowledgeSource source;

    @Before public void setup() {
        knowledge = new Fixture();
        source = new VerifiedKnowledgeSource(knowledge);
    }

    @Test public void emptyQuestionOrInvalidCallerNeverListsDefaultEntities() {
        for (String question : Arrays.asList(null, "", "  ")) {
            assertTrue(source.findVerifiedReferences(7L, question).isEmpty());
        }
        assertTrue(source.findVerifiedReferences(null, "林地").isEmpty());
        assertTrue(source.findVerifiedReferences(0L, "林地").isEmpty());
        assertEquals(0, knowledge.searches);
    }

    @Test public void usesTrimmedLiteralQueryAndBoundedActualSearchContract() {
        assertTrue(source.findVerifiedReferences(7L, "  林地  ").isEmpty());
        assertEquals("林地", knowledge.keyword);
        assertNull(knowledge.entityType);
        assertEquals(5, knowledge.limit);
        assertEquals(1, knowledge.searches);
        assertEquals(0, knowledge.detailCalls.size());
    }

    @Test public void savesDetailIdAndDescriptionRatherThanSearchSnapshotOrTemplate() {
        KnowledgeEntity candidate = entity(501L, "旧林地名称");
        KnowledgeEntity detail = entity(501L, "林地");
        detail.setIntro("当前详情"); detail.setSource("课程设计构造数据");
        knowledge.results = Arrays.asList(candidate); knowledge.details.put(501L, detail);
        AnswerReference ref = source.findVerifiedReferences(7L, "林地").get(0);
        assertEquals("KNOWLEDGE", ref.getRefType());
        assertEquals(detail.getId(), ref.getRefId());
        assertNull(ref.getMessageId());
        assertTrue(ref.getRefDesc().contains("当前详情"));
        assertTrue(ref.getRefDesc().contains("课程设计构造数据"));
        assertFalse(ref.getRefDesc().contains("旧林地名称"));
        assertEquals(Arrays.asList(501L), knowledge.detailCalls);
        assertEquals(0, knowledge.relationCalls);
    }

    @Test public void detailRemovedSinceSearchProducesNoReference() {
        knowledge.results = Arrays.asList(entity(501L, "林地"));
        assertTrue(source.findVerifiedReferences(7L, "林地").isEmpty());
    }

    @Test public void detailWithDifferentIdOrNoLongerMatchingQueryIsNotCited() {
        knowledge.results = Arrays.asList(entity(501L, "林地"));
        knowledge.details.put(501L, entity(502L, "林地"));
        assertTrue(source.findVerifiedReferences(7L, "林地").isEmpty());
        knowledge.details.put(501L, entity(501L, "湿地"));
        assertTrue(source.findVerifiedReferences(7L, "林地").isEmpty());
    }

    @Test public void duplicateAndMalformedCandidatesDoNotInventReferences() {
        KnowledgeEntity value = entity(501L, "林地");
        knowledge.results = Arrays.asList(null, entity(null, "林地"), entity(0L, "林地"), value, value);
        knowledge.details.put(501L, value);
        assertEquals(1, source.findVerifiedReferences(7L, "林地").size());
        assertEquals(Arrays.asList(501L), knowledge.detailCalls);
    }

    @Test public void optionalSpeciesIdDoesNotEnableSpeciesReferencesOrRelationExpansion() {
        KnowledgeEntity value = entity(501L, "林地"); value.setSpeciesId(601L);
        knowledge.results = Arrays.asList(value); knowledge.details.put(501L, value);
        List<AnswerReference> refs = source.findVerifiedReferences(7L, "林地");
        assertEquals(1, refs.size()); assertEquals("KNOWLEDGE", refs.get(0).getRefType());
        assertEquals(Long.valueOf(501L), refs.get(0).getRefId());
        assertEquals(0, knowledge.relationCalls);
    }

    @Test public void introMatchAndCaseInsensitiveLiteralRemainSupported() {
        KnowledgeEntity value = entity(501L, "Habitat"); value.setIntro("Mixed Forest habitat");
        knowledge.results = Arrays.asList(value); knowledge.details.put(501L, value);
        assertEquals(1, source.findVerifiedReferences(7L, "forest").size());
    }

    @Test public void descriptionFitsColumnWithoutSplittingSupplementaryCharacters() {
        KnowledgeEntity value = entity(501L, "林地");
        value.setIntro(String.join("", Collections.nCopies(400, "\uD83C\uDF33")));
        knowledge.results = Arrays.asList(value); knowledge.details.put(501L, value);
        String desc = source.findVerifiedReferences(7L, "林地").get(0).getRefDesc();
        assertEquals(300, desc.codePointCount(0, desc.length()));
        assertFalse(Character.isHighSurrogate(desc.charAt(desc.length() - 1)));
        assertFalse(desc.contains("来源："));
    }

    @Test public void evenUnexpectedOversizedSearchResultsHaveBoundedDetailQueries() {
        List<KnowledgeEntity> values = new ArrayList<>();
        for (long id = 1; id <= 8; id++) {
            KnowledgeEntity value = entity(id, "林地"); values.add(value); knowledge.details.put(id, value);
        }
        knowledge.results = values;
        assertEquals(5, source.findVerifiedReferences(7L, "林地").size());
        assertEquals(5, knowledge.detailCalls.size());
    }

    // ---------- 自然语言关键词提取与多候选 ----------

    @Test public void questionContainingEntityNameIsExtractedAndCited() {
        knowledge.catalog = Arrays.asList(entity(1L, "温带落叶阔叶林"));
        knowledge.details.put(1L, entity(1L, "温带落叶阔叶林"));
        List<AnswerReference> refs = source.findVerifiedReferences(7L, "温带落叶阔叶林有哪些特点？");
        assertEquals(1, refs.size());
        assertEquals(Long.valueOf(1L), refs.get(0).getRefId());
        assertTrue(knowledge.keywords.contains("温带落叶阔叶林"));
        assertTrue(knowledge.searches <= 6);
    }

    @Test public void shortQuestionInsideEntityNameStillMatches() {
        knowledge.catalog = Arrays.asList(entity(1L, "温带落叶阔叶林"));
        knowledge.details.put(1L, entity(1L, "温带落叶阔叶林"));
        assertEquals(1, source.findVerifiedReferences(7L, "阔叶林").size());
    }

    @Test public void unrelatedQuestionProducesNoReference() {
        knowledge.catalog = Arrays.asList(entity(1L, "温带落叶阔叶林"));
        knowledge.details.put(1L, entity(1L, "温带落叶阔叶林"));
        assertTrue(source.findVerifiedReferences(7L, "今天天气怎么样").isEmpty());
        assertTrue(knowledge.searches <= 6);
    }

    @Test public void multipleCandidatesMergeAndDedupe() {
        KnowledgeEntity first = entity(1L, "温带落叶阔叶林");
        KnowledgeEntity second = entity(2L, "山地针叶林");
        knowledge.catalog = Arrays.asList(first, second);
        knowledge.details.put(1L, first); knowledge.details.put(2L, second);
        List<AnswerReference> refs = source.findVerifiedReferences(7L, "温带落叶阔叶林和山地针叶林有什么区别？");
        Set<Long> ids = new HashSet<>();
        for (AnswerReference ref : refs) ids.add(ref.getRefId());
        assertEquals(new HashSet<>(Arrays.asList(1L, 2L)), ids);
        assertTrue(knowledge.searches <= 6);
        assertTrue(knowledge.detailCalls.size() <= 2);
    }

    @Test public void atMostSixCandidatesAreQueried() {
        knowledge.catalog = Arrays.asList(entity(1L, "温带落叶阔叶林"));
        source.findVerifiedReferences(7L,
                "请问温带落叶阔叶林、山地针叶林、城市湿地、河湖湿地、城市公园绿地、林缘灌丛分别是什么？");
        assertTrue(knowledge.searches <= 6);
    }

    // ---------- 异常降级 ----------

    @Test public void knowledgeSearchFailureDegradesToEmptyReferences() {
        knowledge.failSearch = true;
        assertTrue(source.findVerifiedReferences(7L, "温带落叶阔叶林有哪些特点？").isEmpty());
    }

    @Test public void knowledgeDetailFailureDegradesToEmptyReferences() {
        knowledge.results = Arrays.asList(entity(501L, "林地"));
        knowledge.failDetail = true;
        assertTrue(source.findVerifiedReferences(7L, "林地").isEmpty());
    }

    // ---------- 历史引用有效性 ----------

    @Test public void availableKnowledgeReferenceIsVisibleOnlyWhileEntityExists() {
        knowledge.details.put(501L, entity(501L, "林地"));
        assertTrue(source.isAvailable("KNOWLEDGE", 501L));
        assertFalse(source.isAvailable("KNOWLEDGE", 502L));
        assertFalse(source.isAvailable("KNOWLEDGE", null));
        assertTrue(source.isAvailable("SPECIES", 42L));
    }

    @Test public void availabilityCheckFailureIsTreatedAsUnavailable() {
        knowledge.failDetail = true;
        assertFalse(source.isAvailable("KNOWLEDGE", 501L));
    }

    // ---------- 关系契约与 Bean ----------

    @Test public void relationsUseEntityContractOnlyAfterVisibleDetail() {
        KnowledgeEntity value = entity(501L, "林地"); knowledge.details.put(501L, value);
        KnowledgeRelationView relation = new KnowledgeRelationView(); relation.setId(701L);
        knowledge.relations = Arrays.asList(relation);
        assertSame(knowledge.relations, source.relationsOfEntity(501L));
        assertEquals("ENTITY", knowledge.relationType);
        assertEquals(Long.valueOf(501L), knowledge.relationId);
        assertEquals(1, knowledge.relationCalls);
    }

    @Test public void relationsOfMissingOrInvalidEntityNeverExpand() {
        assertTrue(source.relationsOfEntity(null).isEmpty());
        assertTrue(source.relationsOfEntity(0L).isEmpty());
        assertTrue(source.relationsOfEntity(501L).isEmpty());
        assertEquals(0, knowledge.relationCalls);
    }

    @Test public void componentScanSelectsExactlyOneSourceAndRetainsMockEngine() {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            context.getBeanFactory().registerSingleton("knowledgeService", knowledge);
            context.scan("com.bjfu.senzhi.service.qa"); context.refresh();
            assertEquals(1, context.getBeansOfType(ChatKnowledgeSource.class).size());
            assertTrue(context.getBean(ChatKnowledgeSource.class) instanceof VerifiedKnowledgeSource);
            assertNotNull(context.getBean(MockAnswerEngine.class));
        }
    }

    private static KnowledgeEntity entity(Long id, String name) {
        KnowledgeEntity entity = new KnowledgeEntity(); entity.setId(id); entity.setName(name); return entity;
    }

    private static class Fixture implements KnowledgeService {
        List<KnowledgeEntity> results = Collections.emptyList();
        List<KnowledgeEntity> catalog = new ArrayList<>();
        Map<Long, KnowledgeEntity> details = new HashMap<>();
        List<Long> detailCalls = new ArrayList<>();
        List<KnowledgeRelationView> relations = Collections.emptyList();
        List<String> keywords = new ArrayList<>();
        String keyword, entityType, relationType;
        int limit, searches, relationCalls;
        Long relationId;
        boolean failSearch, failDetail;

        public List<KnowledgeEntity> searchEntities(String keyword, String entityType, int limit) {
            this.keyword = keyword; this.entityType = entityType; this.limit = limit;
            keywords.add(keyword); searches++;
            if (failSearch) throw new IllegalStateException("knowledge search down");
            if (catalog.isEmpty()) return results;
            List<KnowledgeEntity> found = new ArrayList<>();
            for (KnowledgeEntity entity : catalog) {
                if (entity.getName() != null && entity.getName().contains(keyword)) found.add(entity);
            }
            return found.size() > limit ? found.subList(0, limit) : found;
        }
        public KnowledgeEntity getEntity(Long id) {
            if (failDetail) throw new IllegalStateException("knowledge detail down");
            detailCalls.add(id); return details.get(id);
        }
        public List<KnowledgeRelationView> relationsOf(String type, Long refId) {
            relationType = type; relationId = refId; relationCalls++; return relations;
        }
        public List<KnowledgeEntity> entitiesOf(String type, Long refId) { throw new AssertionError("not enabled"); }
        public long countRelations() { throw new AssertionError("not used"); }
    }
}
