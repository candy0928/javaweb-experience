package com.bjfu.senzhi.service.admin;

import java.util.List;
import java.util.Map;

/** 知识关系维护（任务书 8(1)）：物种 ↔ 知识实体的关联增删。 */
public interface KnowledgeAdminService {

    List<Map<String, Object>> relations(Long speciesId, String relationType, int pageNum, int pageSize);

    long count(Long speciesId, String relationType);

    /** 知识实体下拉（按实体类型） */
    List<Map<String, Object>> entities(String entityType);

    /** 新增关联：重复组合会被拒（409）；被逻辑删过则恢复 */
    void addRelation(Long speciesId, Long entityId, String relationType,
                     String relationDesc, String source, Long operatorId);

    /** 逻辑删除关联 */
    void removeRelation(Long id, Long operatorId);

    /** 物种下拉（后台选物种用） */
    List<Map<String, Object>> speciesOptions();
}
