package com.bjfu.senzhi.entity.identify;
import java.util.Date;
/** 识别任务，不包含其他成员物种或观察记录。 */
public class IdentifyTask {
    public Long id, submitterId, fileId, orgId, createBy, updateBy;
    public String taskNo, taskType, mediaType, callMode, status, errorReason;
    public Date requestTime, finishTime, createTime, updateTime;
    public Integer retryCount, deleted;
}
