package com.bjfu.senzhi.service;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.entity.SpeciesSample;

/**
 * 物种样本服务（owner：成员4）。
 *
 * <p>提供样本查询、统计和已验收观察的样本登记。</p>
 */
public interface SampleService {

    /** 从已验收观察的有效附件建档。每个文件只建一个样本，可关联多条观察。 */
    void create(Long speciesId, Long fileId, String mediaType, String sourceType,
                Long observationId, Long creatorId);

    /** 供已完成对象级鉴权的调用方查询观察的样本关联。 */
    java.util.List<SpeciesSample> listForObservation(Long observationId);

    /** 样本分页（mediaType / sampleStatus / speciesId 可空） */
    PageResult<SpeciesSample> page(String mediaType, String sampleStatus, Long speciesId, PageQuery query);

    /** 样本详情（已删除抛 404） */
    SpeciesSample detail(Long sampleId);

    /** 某物种某介质的样本数（详情页"图像 X 份 / 音频 Y 份"，无记录返回 0） */
    long countBySpecies(Long speciesId, String mediaType);

    /** 待鉴定样本数 */
    long countUnidentified();
}
