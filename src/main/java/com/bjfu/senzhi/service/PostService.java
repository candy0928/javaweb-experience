package com.bjfu.senzhi.service;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.entity.Post;

public interface PostService {

    Long saveDraft(Long authorId, String category, String title, String content);

    PageResult<Post> pageOwned(Long authorId, PageQuery query);

    void submitDraft(Long authorId, Long id);
}
