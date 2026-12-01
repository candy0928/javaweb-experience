package com.bjfu.senzhi.service.qa;
import org.springframework.stereotype.Service;
import com.bjfu.senzhi.entity.AnswerReference;
import java.util.Collections;
import java.util.List;
@Service
public class EmptyChatKnowledgeSource implements ChatKnowledgeSource {
    public List<AnswerReference> findVerifiedReferences(Long userId, String question) { return Collections.emptyList(); }
}
