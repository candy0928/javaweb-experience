package com.bjfu.senzhi.mapper;

import org.apache.ibatis.annotations.Param;

/** 关键操作日志（owner：成员1；其他模块可通过 AOP 或显式调 Service 写入） */
public interface OperationLogMapper {

    int insert(@Param("operatorId") Long operatorId,
               @Param("execIdentity") String execIdentity,
               @Param("bizType") String bizType,
               @Param("action") String action,
               @Param("targetDesc") String targetDesc,
               @Param("result") String result,
               @Param("failReason") String failReason,
               @Param("ip") String ip);

    /** 日志分页：操作人账号 / 业务类型 / 结果 / 日期区间（闭区间，yyyy-MM-dd） */
    java.util.List<java.util.Map<String, Object>> selectPage(@Param("offset") int offset,
                                                            @Param("limit") int limit,
                                                            @Param("operator") String operator,
                                                            @Param("bizType") String bizType,
                                                            @Param("result") String result,
                                                            @Param("from") String from,
                                                            @Param("to") String to);

    /** 日志总数（分页用），参数含义同 {@link #selectPage} */
    int countAll(@Param("operator") String operator,
                 @Param("bizType") String bizType,
                 @Param("result") String result,
                 @Param("from") String from,
                 @Param("to") String to);

    /** 出现过的业务类型（筛选下拉） */
    java.util.List<String> distinctBizTypes();
}
