package com.bjfu.senzhi.service;

import com.bjfu.senzhi.entity.Observation;
import java.util.List;

/** 成员2/3的观察转存入口：actorId 必须由调用方从登录态取得，不能绑定表单。 */
public interface ObservationService {
    Long createObservation(Observation input, List<Long> fileIds, Long actorId);
    void editObservation(Long id, Observation input, List<Long> fileIds, Long actorId);
    void submitObservation(Long id, Long actorId);
    Observation getObservation(Long id, Long actorId);
}
