package com.bjfu.senzhi.service.impl;

import com.bjfu.senzhi.entity.ApiConfig;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.ApiConfigMapper;
import com.bjfu.senzhi.mapper.OperationLogMapper;
import com.bjfu.senzhi.service.ApiConfigService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ApiConfigServiceImpl implements ApiConfigService {

    private static final String STATUS_ACTIVE = "ACTIVE";
    private static final String STATUS_INACTIVE = "INACTIVE";
    private static final String MODE_SIMULATED = "SIMULATED";
    private static final String MODE_REMOTE = "REMOTE_API";

    @Autowired
    private ApiConfigMapper apiConfigMapper;

    @Autowired
    private OperationLogMapper operationLogMapper;

    @Override
    @Transactional(readOnly = true)
    public List<ApiConfig> page(String keyword, String status, int pageNum, int pageSize) {
        int page = pageNum < 1 ? 1 : pageNum;
        List<ApiConfig> rows = apiConfigMapper.selectPage(keyword, status, (page - 1) * pageSize, pageSize);
        for (ApiConfig row : rows) {
            // 只下发"是否已配置"，不把密钥送到浏览器
            row.setSecretConfigured(row.getSecretKey() != null && !row.getSecretKey().isEmpty());
            row.setSecretKey(null);
        }
        return rows;
    }

    @Override
    @Transactional(readOnly = true)
    public int count(String keyword, String status) {
        return apiConfigMapper.countAll(keyword, status);
    }

    @Override
    @Transactional(readOnly = true)
    public ApiConfig detail(Long id) {
        ApiConfig config = apiConfigMapper.selectById(id);
        if (config == null) {
            throw new BizException(404, "接口配置不存在");
        }
        config.setSecretConfigured(config.getSecretKey() != null && !config.getSecretKey().isEmpty());
        config.setSecretKey(null);
        return config;
    }

    @Override
    @Transactional
    public void save(ApiConfig config, Long operatorId) {
        if (config.getApiCode() == null || config.getApiCode().trim().isEmpty()) {
            throw new BizException(422, "接口编码不能为空");
        }
        if (config.getApiName() == null || config.getApiName().trim().isEmpty()) {
            throw new BizException(422, "接口名称不能为空");
        }
        String code = config.getApiCode().trim().toUpperCase();
        ApiConfig exists = apiConfigMapper.selectByCode(code);
        if (config.getId() == null) {
            if (exists != null) {
                throw new BizException(409, "接口编码 " + code + " 已存在");
            }
            config.setApiCode(code);
            config.setCallMode(normalizeMode(config.getCallMode()));
            config.setStatus(normalizeStatus(config.getStatus()));
            apiConfigMapper.insert(config);
            operationLogMapper.insert(operatorId, "ADMIN", "ApiConfig", "CREATE",
                    "新增接口配置 " + code, "SUCCESS", null, null);
        } else {
            if (exists != null && !exists.getId().equals(config.getId())) {
                throw new BizException(409, "接口编码 " + code + " 已被其它配置占用");
            }
            config.setApiCode(code);
            config.setCallMode(normalizeMode(config.getCallMode()));
            apiConfigMapper.update(config);
            operationLogMapper.insert(operatorId, "ADMIN", "ApiConfig", "UPDATE",
                    "修改接口配置 " + code, "SUCCESS", null, null);
        }
    }

    @Override
    @Transactional
    public void updateStatus(Long id, String status, Long operatorId) {
        ApiConfig config = apiConfigMapper.selectById(id);
        if (config == null) {
            throw new BizException(404, "接口配置不存在");
        }
        if (!STATUS_ACTIVE.equals(status) && !STATUS_INACTIVE.equals(status)) {
            throw new BizException(422, "状态只能是 ACTIVE 或 INACTIVE");
        }
        apiConfigMapper.updateStatus(id, status);
        operationLogMapper.insert(operatorId, "ADMIN", "ApiConfig", STATUS_ACTIVE.equals(status) ? "ENABLE" : "DISABLE",
                "接口配置 " + config.getApiCode(), "SUCCESS", null, null);
    }

    @Override
    @Transactional
    public void delete(Long id, Long operatorId) {
        ApiConfig config = apiConfigMapper.selectById(id);
        if (config == null) {
            throw new BizException(404, "接口配置不存在");
        }
        apiConfigMapper.logicalDelete(id);
        operationLogMapper.insert(operatorId, "ADMIN", "ApiConfig", "DELETE",
                "删除接口配置 " + config.getApiCode(), "SUCCESS", null, null);
    }

    private String normalizeMode(String mode) {
        if (MODE_REMOTE.equals(mode)) {
            return MODE_REMOTE;
        }
        return MODE_SIMULATED;
    }

    private String normalizeStatus(String status) {
        return STATUS_INACTIVE.equals(status) ? STATUS_INACTIVE : STATUS_ACTIVE;
    }
}
