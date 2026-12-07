package com.bjfu.senzhi.service.impl;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.entity.SpeciesSample;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.SampleMapper;
import com.bjfu.senzhi.service.SampleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;

@Service
public class SampleServiceImpl implements SampleService {

    @Autowired
    private SampleMapper sampleMapper;

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void create(Long speciesId, Long fileId, String mediaType, String sourceType,
                       Long observationId, Long creatorId) {
        if (!"OBSERVATION".equals(sourceType) || fileId == null || observationId == null
                || creatorId == null || !("IMAGE".equals(mediaType) || "AUDIO".equals(mediaType))) {
            throw new BizException(422, "观察样本来源或附件无效");
        }
        sampleMapper.insertFromObservation(speciesId, fileId, mediaType, sourceType, observationId, creatorId);
        // The file's unique sample row serializes concurrent links, including retries.
        Long sampleId = sampleMapper.lockActiveSampleId(fileId);
        if (sampleId != null) {
            sampleMapper.linkObservation(sampleId, observationId);
        }
    }

    @Override
    public java.util.List<SpeciesSample> listForObservation(Long observationId) {
        return sampleMapper.listForObservation(observationId);
    }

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
