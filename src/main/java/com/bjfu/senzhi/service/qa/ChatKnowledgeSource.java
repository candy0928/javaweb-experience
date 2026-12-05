package com.bjfu.senzhi.service.qa;
import java.util.List;
import com.bjfu.senzhi.entity.AnswerReference;
/** 成员5内部替换边界，不代表成员4最终接口。
 * 实现方必须确认目标实际存在、有效且当前用户可见，才返回SPECIES/KNOWLEDGE引用。
 * 不得把模板编号当作ref_id；真实适配器经KnowledgeService检索并复核实体。
 */
public interface ChatKnowledgeSource {
    List<AnswerReference> findVerifiedReferences(Long userId, String question);

    /**
     * 历史引用当前是否仍可见。默认 true 以兼容既有适配器/测试替身；
     * 真实适配器只对 KNOWLEDGE 调 owner 详情复核，查不到或异常按不可用处理。
     */
    default boolean isAvailable(String refType, Long refId) {
        return true;
    }
}
