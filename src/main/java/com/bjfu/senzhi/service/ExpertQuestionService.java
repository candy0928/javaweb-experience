package com.bjfu.senzhi.service;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.entity.ExpertQuestion;
import com.bjfu.senzhi.entity.SysUser;
import java.util.List;

public interface ExpertQuestionService {
    Long create(String title,String direction,String background);
    PageResult<ExpertQuestion> page(String scope,String status,PageQuery query);
    ExpertQuestion detail(Long id);
    void assign(Long id,Long expertId);
    void accept(Long id);
    void reject(Long id,String reason);
    boolean canDispatch();
    boolean canClose();
    boolean isExpert();
    List<SysUser> eligibleExperts();
}
