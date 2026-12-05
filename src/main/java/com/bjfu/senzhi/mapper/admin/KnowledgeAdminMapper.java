package com.bjfu.senzhi.mapper.admin;

import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/** 知识关系维护（后台）：查询、新增、逻辑删。 */
public interface KnowledgeAdminMapper {

    /** 关系分页（可按物种、关系类型筛选）；附带物种名与实体名 */
    List<Map<String, Object>> selectRelations(@Param("speciesId") Long speciesId,
                                              @Param("relationType") String relationType,
                                              @Param("offset") int offset,
                                              @Param("limit") int limit);

    long countRelations(@Param("speciesId") Long speciesId,
                        @Param("relationType") String relationType);

    /** 同一物种 + 实体 + 类型是否已存在有效关系（防重复） */
    int countSameRelation(@Param("speciesId") Long speciesId,
                          @Param("entityId") Long entityId,
                          @Param("relationType") String relationType);

    int insertRelation(@Param("speciesId") Long speciesId,
                       @Param("entityId") Long entityId,
                       @Param("relationType") String relationType,
                       @Param("relationDesc") String relationDesc,
                       @Param("source") String source,
                       @Param("operatorId") Long operatorId);

    /** 逻辑删：deleted = 1 */
    int disableRelation(@Param("id") Long id, @Param("operatorId") Long operatorId);

    /** 恢复被删关系（重新绑定同一组合时） */
    int restoreRelation(@Param("speciesId") Long speciesId,
                        @Param("entityId") Long entityId,
                        @Param("relationType") String relationType,
                        @Param("relationDesc") String relationDesc,
                        @Param("operatorId") Long operatorId);

    /** 知识实体下拉（按类型） */
    List<Map<String, Object>> selectEntities(@Param("entityType") String entityType);
}
