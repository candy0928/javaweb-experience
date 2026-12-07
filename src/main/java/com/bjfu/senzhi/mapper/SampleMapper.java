package com.bjfu.senzhi.mapper;

import com.bjfu.senzhi.entity.SpeciesSample;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 物种样本 Mapper（owner：成员4）。
 *
 * <p>统计口径：deleted=0；详情页"图像 X 份 / 音频 Y 份"按 media_type 分开计数，
 * 没有也要显示 0，由页面兜底。</p>
 */
public interface SampleMapper {

    int insertFromObservation(@Param("speciesId") Long speciesId, @Param("fileId") Long fileId,
                              @Param("mediaType") String mediaType, @Param("sourceType") String sourceType,
                              @Param("observationId") Long observationId, @Param("creatorId") Long creatorId);

    Long lockActiveSampleId(@Param("fileId") Long fileId);

    List<SpeciesSample> listForObservation(@Param("observationId") Long observationId);

    int linkObservation(@Param("sampleId") Long sampleId, @Param("observationId") Long observationId);

    long countPage(@Param("mediaType") String mediaType, @Param("sampleStatus") String sampleStatus,
                   @Param("speciesId") Long speciesId);

    List<SpeciesSample> selectPage(@Param("mediaType") String mediaType,
                                   @Param("sampleStatus") String sampleStatus,
                                   @Param("speciesId") Long speciesId,
                                   @Param("offset") long offset, @Param("limit") int limit);

    SpeciesSample selectById(@Param("id") Long id);

    /** 详情页样本计数：deleted=0，mediaType 传 IMAGE/AUDIO */
    long countBySpecies(@Param("speciesId") Long speciesId, @Param("mediaType") String mediaType);

    /** 待鉴定样本数（概览/看板用） */
    long countUnidentified();
}
