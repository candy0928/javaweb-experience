package com.bjfu.senzhi.mapper;

import com.bjfu.senzhi.entity.Post;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface PostMapper {

    int insertDraft(@Param("post") Post post);

    long countOwned(@Param("authorId") Long authorId);

    List<Post> selectOwnedPage(@Param("authorId") Long authorId,
                               @Param("offset") long offset, @Param("limit") int limit);

    Post selectOwnedById(@Param("id") Long id, @Param("authorId") Long authorId);

    int submitDraft(@Param("id") Long id, @Param("authorId") Long authorId);
}
