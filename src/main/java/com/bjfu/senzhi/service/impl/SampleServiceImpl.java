package com.bjfu.senzhi.service.impl;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.entity.SpeciesSample;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.SampleMapper;
import com.bjfu.senzhi.service.SampleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;

@Service
public class SampleServiceImpl implements SampleService {

    @Autowired
    private SampleMapper sampleMapper;

    @Override
    public PageResult<SpeciesSample> page(String mediaType, String sampleStatus, Long speciesId,
                                          PageQuery query) {
        long total = sampleMapper.countPage(mediaType, sampleStatus, speciesId);
        java.util.List<SpeciesSample> list = (total == 0) ? new ArrayList<SpeciesSample>()
                : sampleMapper.selectPage(mediaType, sampleStatus, speciesId,
                        query.getOffset(), query.getPageSize());
        return PageResult.of(total, query, list);
    }

    @Override
    public SpeciesSample detail(Long sampleId) {
        if (sampleId == null || sampleId <= 0) {
            throw new BizException(422, "无效的样本 ID");
        }
        SpeciesSample sample = sampleMapper.selectById(sampleId);
        if (sample == null) {
            throw new BizException(404, "样本不存在");
        }
        return sample;
    }

    @Override
    public long countBySpecies(Long speciesId, String mediaType) {
        if (speciesId == null || speciesId <= 0) {
            return 0;
        }
        return sampleMapper.countBySpecies(speciesId, mediaType);
    }

    @Override
    public long countUnidentified() {
        return sampleMapper.countUnidentified();
    }
}
