package com.bjfu.senzhi.service;

import com.bjfu.senzhi.dto.species.KnowledgeRelationView;
import com.bjfu.senzhi.entity.KnowledgeEntity;

import java.util.List;

/**
 * 知识数据查询服务（owner：成员4）。
 *
 * <p>接口清单（组长 2026-12-03 要求）：relationsOf / entitiesOf；
 * 另为成员5 问答联调提供 searchEntities / getEntity（HTTP 面在 /api/knowledge/**）。</p>
 *
 * <p><b>可见性与删除过滤规则（成员5 契约第 4 条，最终口径）：</b>
 * 问答模块可引用的知识必须同时满足：
 * <ol>
 *   <li>knowledge_entity.deleted = 0（逻辑删除的实体不可引用）</li>
 *   <li>knowledge_relation.deleted = 0 且 audit_status = 'APPROVED'
 *      （PENDING/REJECTED 的关系不可用于回答溯源）</li>
 *   <li>三元组引用的 species / entity 对象必须存在且未删除
 *       （SQL 侧已过滤，名称解析不到的侧不展示）</li>
 * </ol>
 * 即：实体看 deleted，关系看 deleted + 审核状态，两侧对象看目标表自身有效性。</p>
 */
public interface KnowledgeService {

    /**
     * 某对象参与的知识关系（作为主体或客体，名称已解析）。
     *
     * @param type  SPECIES / ENTITY / OBSERVATION
     * @param refId 对象真实 ID
     */
    List<KnowledgeRelationView> relationsOf(String type, Long refId);

    /** 挂接某对象的实体：type=SPECIES（物种专属）/ TAXON（分类共通） */
    List<KnowledgeEntity> entitiesOf(String type, Long refId);

    /* ---------- 以下为成员5 问答联调提供的检索能力 ---------- */

    /** 关键词检索实体（名称优先、简介次之；entityType 可空） */
    List<KnowledgeEntity> searchEntities(String keyword, String entityType, int limit);

    /** 实体详情（已删除返回 null） */
    KnowledgeEntity getEntity(Long entityId);

    /** 已审核三元组总数（概览统计） */
    long countRelations();
}
