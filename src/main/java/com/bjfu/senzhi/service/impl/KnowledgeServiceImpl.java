package com.bjfu.senzhi.service.impl;

import com.bjfu.senzhi.dto.species.KnowledgeRelationView;
import com.bjfu.senzhi.entity.KnowledgeEntity;
import com.bjfu.senzhi.mapper.KnowledgeMapper;
import com.bjfu.senzhi.service.KnowledgeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class KnowledgeServiceImpl implements KnowledgeService {

    /** 单对象关系/实体上限保护（防大对象拖垮页面） */
    private static final int DEFAULT_LIMIT = 100;

    @Autowired
    private KnowledgeMapper knowledgeMapper;

    @Override
    public List<KnowledgeRelationView> relationsOf(String type, Long refId) {
        if (type == null || refId == null || refId <= 0) {
            return new ArrayList<KnowledgeRelationView>();
        }
        return knowledgeMapper.selectRelationsOf(type, refId, DEFAULT_LIMIT);
    }

    @Override
    public List<KnowledgeEntity> entitiesOf(String type, Long refId) {
        if (type == null || refId == null || refId <= 0) {
            return new ArrayList<KnowledgeEntity>();
        }
        return knowledgeMapper.selectEntitiesOf(type, refId, DEFAULT_LIMIT);
    }

    @Override
    public List<KnowledgeEntity> searchEntities(String keyword, String entityType, int limit) {
        int cap = (limit <= 0 || limit > 50) ? 10 : limit;
        String kw = (keyword == null) ? null : keyword.trim();
        if (kw != null && kw.isEmpty()) {
            kw = null;
        }
        return knowledgeMapper.searchEntities(kw, entityType, cap);
    }

    @Override
    public KnowledgeEntity getEntity(Long entityId) {
        if (entityId == null || entityId <= 0) {
            return null;
        }
        return knowledgeMapper.selectEntityById(entityId);
    }

    @Override
    public long countRelations() {
        return knowledgeMapper.countRelations();
    }
}
