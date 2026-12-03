package com.bjfu.senzhi.mapper;

import com.bjfu.senzhi.dto.species.KnowledgeRelationView;
import com.bjfu.senzhi.entity.KnowledgeEntity;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 知识实体 + 知识关系三元组 Mapper（owner：成员4）。
 *
 * <p>可见口径（供问答引用/关系图）：
 * knowledge_entity.deleted=0；knowledge_relation.deleted=0 且 audit_status='APPROVED'。</p>
 */
public interface KnowledgeMapper {

    /* ---------- 知识关系（三元组，两侧名称已解析） ---------- */

    /** 某对象（SPECIES/ENTITY/OBSERVATION）作为主体或客体参与的已审核关系 */
    List<KnowledgeRelationView> selectRelationsOf(@Param("type") String type,
                                                   @Param("refId") Long refId,
                                                   @Param("limit") int limit);

    /* ---------- 知识实体 ---------- */

    /** 挂接某对象的实体：type=SPECIES 按 species_id，type=TAXON 按 taxon_node_id */
    List<KnowledgeEntity> selectEntitiesOf(@Param("type") String type,
                                           @Param("refId") Long refId,
                                           @Param("limit") int limit);

    KnowledgeEntity selectEntityById(@Param("id") Long id);

    /** 问答检索：名称/简介关键词 + 类型过滤（成员5 联调用） */
    List<KnowledgeEntity> searchEntities(@Param("keyword") String keyword,
                                         @Param("entityType") String entityType,
                                         @Param("limit") int limit);

    long countEntities();

    long countRelations();
}
