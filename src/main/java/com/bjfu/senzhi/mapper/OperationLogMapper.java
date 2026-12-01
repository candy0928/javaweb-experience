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
}
