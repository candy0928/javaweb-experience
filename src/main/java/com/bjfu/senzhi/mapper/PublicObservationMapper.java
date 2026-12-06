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

    /** 物种聚焦时的头部信息（中文名/学名/生境） */
    Map<String, Object> selectSpeciesBrief(@Param("speciesId") Long speciesId);

    /** 某条公开观察绑定的样本媒体（图片/音频） */
    java.util.List<Map<String, Object>> selectMedia(@Param("observationId") Long observationId);

    /** 校验样本确实绑定到该公开观察，返回 fileId */
    Map<String, Object> selectPublicMediaFile(@Param("observationId") Long observationId,
                                              @Param("sampleId") Long sampleId);

    /** 按 file_info ID 取文件元数据 */
    com.bjfu.senzhi.entity.identify.FileInfo selectFile(@Param("fileId") Long fileId);
}
