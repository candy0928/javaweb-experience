package com.bjfu.senzhi.entity;

import java.util.Date;

/**
 * 外部接口配置。
 *
 * <p>{@code secretKey} 只用于后端调用外部接口，页面只显示"已配置/未配置"，不回传明文。</p>
 */
public class ApiConfig {

    private Long id;
    private String apiCode;
    private String apiName;
    private String baseUrl;
    private String modelName;
    private String secretKey;
    private String callMode;
    private String status;
    private String remark;
    private Date createTime;
    private Integer deleted;

    /** 页面展示用：是否已设置密钥（1/0），不是密钥本身 */
    private boolean secretConfigured;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getApiCode() { return apiCode; }
    public void setApiCode(String apiCode) { this.apiCode = apiCode; }

    public String getApiName() { return apiName; }
    public void setApiName(String apiName) { this.apiName = apiName; }

    public String getBaseUrl() { return baseUrl; }
    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }

    public String getSecretKey() { return secretKey; }
    public void setSecretKey(String secretKey) { this.secretKey = secretKey; }

    public String getModelName() { return modelName; }
    public void setModelName(String modelName) { this.modelName = modelName; }

    public String getCallMode() { return callMode; }
    public void setCallMode(String callMode) { this.callMode = callMode; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }

    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }

    public Integer getDeleted() { return deleted; }
    public void setDeleted(Integer deleted) { this.deleted = deleted; }

    public boolean isSecretConfigured() { return secretConfigured; }
    public void setSecretConfigured(boolean secretConfigured) { this.secretConfigured = secretConfigured; }
}
