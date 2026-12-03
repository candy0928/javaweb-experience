package com.bjfu.senzhi.service;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.entity.SpeciesSample;

/**
 * 物种样本服务（owner：成员4）。
 *
 * <p>接口清单（组长 2026-12-03 要求）：page / detail / countBySpecies / countUnidentified。
 * 样本数据待成员2/3 提供真实 file_id 清单后灌入，本轮先提供查询能力。</p>
 */
public interface SampleService {

    /** 样本分页（mediaType / sampleStatus / speciesId 可空） */
    PageResult<SpeciesSample> page(String mediaType, String sampleStatus, Long speciesId, PageQuery query);

    /** 样本详情（已删除抛 404） */
    SpeciesSample detail(Long sampleId);

    /** 某物种某介质的样本数（详情页"图像 X 份 / 音频 Y 份"，无记录返回 0） */
    long countBySpecies(Long speciesId, String mediaType);

    /** 待鉴定样本数 */
    long countUnidentified();
}
