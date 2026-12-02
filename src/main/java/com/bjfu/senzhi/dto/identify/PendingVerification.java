package com.bjfu.senzhi.dto.identify;
import java.math.BigDecimal;
import java.util.Date;
/** 面向VERIFY权限用户的最小结果投影，不含文件路径或物种名称。 */
public class PendingVerification {
    public Long resultId, taskId, speciesId;
    public String taskNo, taskType, mediaType, resultSource;
    public BigDecimal confidence;
    public Date createTime;
}
