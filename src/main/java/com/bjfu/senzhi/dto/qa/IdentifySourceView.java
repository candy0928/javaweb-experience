package com.bjfu.senzhi.dto.qa;

import java.math.BigDecimal;

/**
 * 专家问题的 IDENTIFY 来源只读投影。
 * 由 identify_result JOIN identify_task 得到，用于在创建事务内复核
 * “结果属于本人、任务与结果均未删除、任务成功、物种与文件来自真实记录”。
 * 不写成员2的表，也不作为前端可直接提交的授权凭据。
 */
public class IdentifySourceView {
    private Long resultId, taskId, speciesId, fileId;
    private String taskNo, taskStatus, resultSource, description;
    private BigDecimal confidence;

    public Long getResultId() { return resultId; }
    public void setResultId(Long value) { resultId=value; }
    public Long getTaskId() { return taskId; }
    public void setTaskId(Long value) { taskId=value; }
    public Long getSpeciesId() { return speciesId; }
    public void setSpeciesId(Long value) { speciesId=value; }
    public Long getFileId() { return fileId; }
    public void setFileId(Long value) { fileId=value; }
    public String getTaskNo() { return taskNo; }
    public void setTaskNo(String value) { taskNo=value; }
    public String getTaskStatus() { return taskStatus; }
    public void setTaskStatus(String value) { taskStatus=value; }
    public String getResultSource() { return resultSource; }
    public void setResultSource(String value) { resultSource=value; }
    public String getDescription() { return description; }
    public void setDescription(String value) { description=value; }
    public BigDecimal getConfidence() { return confidence; }
    public void setConfidence(BigDecimal value) { confidence=value; }
}
