package com.bjfu.senzhi.mapper;

import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface PostImageMapper {
    int deleteByPost(@Param("postId") Long postId);
    int insert(@Param("postId") Long postId, @Param("fileId") Long fileId, @Param("uploaderId") Long uploaderId, @Param("sortNo") int sortNo);
    Long uploaderOf(@Param("postId") Long postId, @Param("fileId") Long fileId);
    List<Long> listFileIds(@Param("postId") Long postId);
}
