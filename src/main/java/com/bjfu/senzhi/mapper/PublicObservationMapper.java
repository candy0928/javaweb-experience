package com.bjfu.senzhi.mapper;

import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/** 游客可看的观察记录（任务书 3(3)：经审核且可公开的观察列表）。 */
public interface PublicObservationMapper {

    /** 只返回 APPROVED + PUBLIC 的记录；不返回精确坐标，只给生境与区域描述 */
    List<Map<String, Object>> selectPublic(@Param("speciesId") Long speciesId, @Param("limit") int limit);

    /** 图谱节点用：按 ID 取一条可公开观察（不可公开返回 null） */
    Map<String, Object> selectPublicById(@Param("id") Long id);
}
