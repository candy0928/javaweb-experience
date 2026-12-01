package com.bjfu.senzhi.mapper;

import org.apache.ibatis.annotations.Param;

/** 业务状态历史 SQL（owner：成员1） */
public interface BizHistoryMapper {

    int insert(@Param("objType") String objType,
               @Param("objId") Long objId,
               @Param("oldStatus") String oldStatus,
               @Param("newStatus") String newStatus,
               @Param("operatorId") Long operatorId,
               @Param("execIdentity") String execIdentity,
               @Param("reason") String reason);
}
