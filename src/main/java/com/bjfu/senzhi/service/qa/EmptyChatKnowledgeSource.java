package com.bjfu.senzhi.service.qa;
import com.bjfu.senzhi.entity.AnswerReference;
import java.util.Collections;
import java.util.List;
/** Explicit empty source for isolated callers/tests; the application uses VerifiedKnowledgeSource. */
public class EmptyChatKnowledgeSource implements ChatKnowledgeSource {
    public List<AnswerReference> findVerifiedReferences(Long userId, String question) { return Collections.emptyList(); }
}
