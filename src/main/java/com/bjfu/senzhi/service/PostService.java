package com.bjfu.senzhi.service;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.DeleteResult;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.dto.PostLikeResult;
import com.bjfu.senzhi.dto.PublicPost;
import com.bjfu.senzhi.dto.PublicPostDetail;
import com.bjfu.senzhi.entity.Post;

import java.util.List;
import java.util.Map;

public interface PostService {
    Long saveDraft(Long authorId, String category, String title, String content);
    Long saveDraft(Long authorId, Long postId, String category, String title, String content);
    Post saveEditable(Long authorId, Long postId, String category, String title, String content);
    /** 带图片的保存（图片须为本人上传的有效图像文件）。 */
    Post saveEditable(Long authorId, Long postId, String category, String title, String content, java.util.List<Long> imageFileIds);
    /** 帖子图片文件 ID 列表（按顺序）。 */
    java.util.List<Long> imageFileIds(Long postId);
    /** 图片上传者（用于图片读取授权）。 */
    Long imageUploader(Long postId, Long fileId);
    PageResult<Post> pageOwned(Long authorId, PageQuery query);
    PageResult<Post> pageOwned(Long authorId, String status, PageQuery query);
    PageResult<Post> pageOwned(Long authorId, String status, String keyword, PageQuery query);
    Post getOwnedDraft(Long authorId, Long postId);
    void submitDraft(Long authorId, Long postId);
    void deleteDraft(Long authorId, Long postId);
    DeleteResult batchDeleteDrafts(Long authorId, List<Long> ids);
    void sendOfflineToReview(Long operatorId, Long postId);
    PageResult<PublicPost> pagePublished(String category, String keyword, PageQuery query);
    PublicPost getPublished(Long postId);
    PublicPostDetail getPublishedDetail(Long postId, Long viewerId, PageQuery comments);
    void comment(Long userId, Long postId, String content);
    PostLikeResult setLiked(Long userId, Long postId, boolean liked);
    PageResult<Post> pageReviewQueue(Long operatorId, String status, String category, String keyword, PageQuery query);
    Post getForReview(Long operatorId, Long postId);
    Map<String, Object> review(Long operatorId, Long postId, String result, String opinion);
}
