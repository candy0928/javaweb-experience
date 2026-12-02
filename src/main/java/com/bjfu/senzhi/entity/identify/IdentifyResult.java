package com.bjfu.senzhi.entity.identify;
import java.util.Date;
import java.math.BigDecimal;
/** speciesId为逻辑引用，本模块不查询物种表。 */
public class IdentifyResult {
    public Long id, taskId, speciesId, createBy, updateBy;
    public Integer rankNo, targetCount, deleted;
    public String individualCode, boxesJson, resultSource, description;
    public BigDecimal score;
    public Date createTime, updateTime;
}
