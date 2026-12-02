package com.bjfu.senzhi.entity.identify;
import java.util.Date;
/** 已完成的专家复核结论；不覆盖原始识别结果。 */
public class Verification {
    public Long id, objectId, expertId, speciesId, createBy, updateBy;
    public String objectType, conclusion, opinion, beforeSnapshot;
    public Date verifyTime, createTime, updateTime;
    public Integer deleted;
}
