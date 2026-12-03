package com.bjfu.senzhi.service.identify;
import com.bjfu.senzhi.mapper.OperationLogMapper;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.*;
/** 公共Mapper写审计；独立事务，调用方捕获失败，不污染读取/外层业务事务。 */
@Service
public class RelatedFileReadAudit {
    private final OperationLogMapper logs;
    @Autowired public RelatedFileReadAudit(OperationLogMapper logs) { this.logs=logs; }
    @Transactional(propagation=Propagation.REQUIRES_NEW, rollbackFor=Exception.class)
    public void record(Long actor, Long fileId, String ip) {
        if(logs.insert(actor,null,"FILE","READ",String.valueOf(fileId),"SUCCESS",null,ip)!=1)
            throw new IllegalStateException("附件访问审计未保存");
    }
}
