package com.bjfu.senzhi.service.admin;

import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.SpeciesMapper;
import com.bjfu.senzhi.mapper.admin.KnowledgeAdminMapper;
import com.bjfu.senzhi.util.StatusDict;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 知识关系维护实现。方法名以 add/remove 开头，AOP 会自动记录操作日志。 */
@Service
public class KnowledgeAdminServiceImpl implements KnowledgeAdminService {

    @Autowired
    private KnowledgeAdminMapper knowledgeAdminMapper;

    @Autowired
    private SpeciesMapper speciesMapper;

    @Override
    @Transactional(readOnly = true)
    public List<Map<String, Object>> relations(Long speciesId, String relationType, int pageNum, int pageSize) {
        int page = pageNum < 1 ? 1 : pageNum;
        return knowledgeAdminMapper.selectRelations(speciesId, blank(relationType),
                (page - 1) * pageSize, pageSize);
    }

    @Override
    @Transactional(readOnly = true)
    public long count(Long speciesId, String relationType) {
        return knowledgeAdminMapper.countRelations(speciesId, blank(relationType));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Map<String, Object>> entities(String entityType) {
        return knowledgeAdminMapper.selectEntities(blank(entityType));
    }

    @Override
    @Transactional
    public void addRelation(Long speciesId, Long entityId, String relationType,
                            String relationDesc, String source, Long operatorId) {
        if (speciesId == null || speciesId <= 0) {
            throw new BizException(422, "请选择物种");
        }
        if (entityId == null || entityId <= 0) {
            throw new BizException(422, "请选择知识实体");
        }
        String type = blank(relationType);
        if (type == null || !StatusDict.isValid(StatusDict.KNOWLEDGE_RELATION, type)) {
            throw new BizException(422, "关系类型无效");
        }
        String desc = limit(relationDesc, 500, "关系说明");
        String src = limit(source, 200, "资料来源");

        if (knowledgeAdminMapper.countSameRelation(speciesId, entityId, type) > 0) {
            throw new BizException(409, "该物种已存在同类型、同实体的关联");
        }
        // 之前删过的同组合：恢复而不是重复插入
        int restored = knowledgeAdminMapper.restoreRelation(speciesId, entityId, type, desc, operatorId);
        if (restored > 0) {
            return;
        }
        knowledgeAdminMapper.insertRelation(speciesId, entityId, type, desc, src, operatorId);
    }

    @Override
    @Transactional
    public void removeRelation(Long id, Long operatorId) {
        if (id == null || id <= 0) {
            throw new BizException(422, "关系编号无效");
        }
        if (knowledgeAdminMapper.disableRelation(id, operatorId) != 1) {
            throw new BizException(404, "关联不存在或已删除");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<Map<String, Object>> speciesOptions() {
        List<Map<String, Object>> options = new ArrayList<Map<String, Object>>();
        for (com.bjfu.senzhi.entity.Species s : speciesMapper.selectPage(null, null, null, 0, 200)) {
            Map<String, Object> row = new LinkedHashMap<String, Object>();
            row.put("id", s.getId());
            row.put("name", s.getNameCn());
            options.add(row);
        }
        return options;
    }

    private String blank(String value) {
        return value == null || value.trim().isEmpty() ? null : value.trim();
    }

    private String limit(String value, int max, String label) {
        String text = blank(value);
        if (text == null) {
            return null;
        }
        if (text.length() > max) {
            throw new BizException(422, label + "不超过 " + max + " 字");
        }
        return text;
    }
}
