package com.bjfu.senzhi.service;
import com.bjfu.senzhi.dto.*;
import com.bjfu.senzhi.dto.identify.IdentifyTaskDetail;
import com.bjfu.senzhi.entity.identify.IdentifyTask;
import java.math.BigDecimal;
/** 成员2拥有任务/结果写入口，成员3直接注入本接口。操作人始终取CurrentUser。 */
public interface IdentifyTaskService {
    Long createTask(String taskType, String mediaType, Long fileId);
    /** 当前阶段每任务保存一个候选；成功即终态，重复保存返回409；speciesId只做正数校验。 */
    Long saveResult(Long taskId, Long speciesId, BigDecimal confidence, String source);
    PageResult<IdentifyTask> pageMine(PageQuery page);
    IdentifyTaskDetail detailMine(Long taskId);
    void markProcessing(Long taskId);
    /** 只存固定脱敏说明，不接收外部异常文本或凭据。 */
    void markFailed(Long taskId);
}
