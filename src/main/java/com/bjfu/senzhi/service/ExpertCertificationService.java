package com.bjfu.senzhi.service;
import com.bjfu.senzhi.dto.ExpertProfileRow;
import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
/** 所有操作人都由Service从CurrentUser登录态获取，不接收前端userId/operatorId。 */
public interface ExpertCertificationService {
    ExpertProfileRow mine();
    Long apply(String direction,String intro);
    PageResult<ExpertProfileRow> page(String status,PageQuery query);
    void audit(Long profileId,String decision,String opinion);
    boolean canAudit();
}
