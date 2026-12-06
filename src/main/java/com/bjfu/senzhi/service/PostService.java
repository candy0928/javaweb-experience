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
    /** 修改已发布帖：保存修订稿，公开版本保持不变，状态转「修订待审」。 */
    Post saveRevision(Long authorId, Long postId, String category, String title, String content, java.util.List<Long> imageFileIds);
    /** 当前待审修订（无则 null）。 */
    com.bjfu.senzhi.entity.PostRevision pendingRevision(Long postId);
    /** 作者本人读取任意状态的帖子（编辑页用）。 */
    Post ownedByAuthor(Long authorId, Long postId);
    /** 待审修订里引用的图片 ID（审核预览用）。 */
    java.util.List<Long> pendingRevisionImageIds(Long postId);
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
