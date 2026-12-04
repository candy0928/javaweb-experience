package com.bjfu.senzhi.service;

import com.bjfu.senzhi.entity.ApiConfig;

import java.util.List;

/** 外部接口配置（任务书 8(1)）。 */
public interface ApiConfigService {

    List<ApiConfig> page(String keyword, String status, int pageNum, int pageSize);

    int count(String keyword, String status);

    ApiConfig detail(Long id);

    void save(ApiConfig config, Long operatorId);

    void updateStatus(Long id, String status, Long operatorId);

    void delete(Long id, Long operatorId);
}
