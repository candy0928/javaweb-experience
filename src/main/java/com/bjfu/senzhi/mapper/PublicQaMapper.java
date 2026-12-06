package com.bjfu.senzhi.mapper;

import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/** 前台「已公开问答」（任务书 5(4)：公开问答内容） */
public interface PublicQaMapper {

    /** 只返回 is_public=1 且已答复的问题 */
    List<Map<String, Object>> selectPublic(@Param("limit") int limit);

    Map<String, Object> selectPublicById(@Param("id") Long id);
}
