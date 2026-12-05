package com.bjfu.senzhi.mapper.admin;

import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/** 公告（后台维护 + 前台展示）。 */
public interface AnnouncementMapper {

    List<Map<String, Object>> selectPage(@Param("offset") int offset, @Param("limit") int limit);

    long count();

    int insert(@Param("title") String title,
               @Param("content") String content,
               @Param("status") String status,
               @Param("operatorId") Long operatorId);

    int update(@Param("id") Long id,
               @Param("title") String title,
               @Param("content") String content,
               @Param("status") String status,
               @Param("operatorId") Long operatorId);

    int updateStatus(@Param("id") Long id,
                     @Param("status") String status,
                     @Param("operatorId") Long operatorId);

    int logicalDelete(@Param("id") Long id, @Param("operatorId") Long operatorId);

    java.util.Map<String, Object> selectById(@Param("id") Long id);

    /** 前台：已发布公告，按发布时间倒序 */
    List<Map<String, Object>> selectPublished(@Param("limit") int limit);
}
