package com.bjfu.senzhi.mapper.qa;

import com.bjfu.senzhi.dto.qa.IdentifySourceView;
import org.apache.ibatis.annotations.Param;

/**
 * 专家问题来源的只读查询（成员5自有Mapper，不修改成员2的Mapper/Service）。
 * 只做本人结果复核，不写入 identify_result / identify_task。
 */
public interface ExpertQuestionSourceMapper {
    /**
     * 按“结果ID + 当前用户”查询有效识别结果。
     * 过滤：结果与所属任务均未删除、任务成功、任务提交者为本人。
     * 查询不到即视为不存在或无权访问，不区分两种情况，避免泄露他人数据。
     */
    IdentifySourceView findOwnedIdentifyResult(@Param("resultId") Long resultId,
            @Param("ownerId") Long ownerId);
}
