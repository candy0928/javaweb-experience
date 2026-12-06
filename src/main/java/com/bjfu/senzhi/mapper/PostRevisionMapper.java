package com.bjfu.senzhi.mapper;

import com.bjfu.senzhi.entity.PostRevision;
import org.apache.ibatis.annotations.Param;

public interface PostRevisionMapper {
    PostRevision findPending(@Param("postId") Long postId);
    int insert(PostRevision revision);
    int updatePending(PostRevision revision);
    int markRejected(@Param("postId") Long postId, @Param("opinion") String opinion,
                     @Param("reviewerId") Long reviewerId);
    int deletePending(@Param("postId") Long postId);
}
