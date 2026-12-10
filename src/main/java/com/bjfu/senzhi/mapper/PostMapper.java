package com.bjfu.senzhi.mapper;

import com.bjfu.senzhi.dto.PostInteractionCounts;
import com.bjfu.senzhi.dto.PublicPost;
import com.bjfu.senzhi.dto.PublicPostComment;
import com.bjfu.senzhi.entity.Post;
import com.bjfu.senzhi.entity.ContentReview;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface PostMapper {
    int insertDraft(@Param("post") Post post);
    long countOwned(@Param("authorId") Long authorId, @Param("status") String status, @Param("keyword") String keyword);
    List<Post> selectOwnedPage(@Param("authorId") Long authorId, @Param("status") String status, @Param("keyword") String keyword,
                              @Param("offset") long offset, @Param("limit") int limit);
    Post selectOwnedById(@Param("id") Long id, @Param("authorId") Long authorId);
    Post lockOwnedById(@Param("id") Long id, @Param("authorId") Long authorId);
    boolean hasDraftRelations(@Param("id") Long id);
    String latestRejectionOpinion(@Param("id") Long id);
    int updateDraft(@Param("post") Post post);
    /** 状态迁移：仅当当前状态为 from 时生效（作者本人校验）。 */
    int updateOwnedStatus(@Param("id") Long id, @Param("authorId") Long authorId,
                          @Param("from") String from, @Param("to") String to);
    /** 审核通过：把修订稿写回公开版本。 */
    int applyRevision(@Param("id") Long id, @Param("title") String title, @Param("content") String content);
    int setStatus(@Param("id") Long id, @Param("status") String status);

    /** 后台批量删除科普内容（逻辑删除）。 */
    int softDelete(@Param("id") Long id);
    int submitOwned(@Param("id") Long id, @Param("authorId") Long authorId, @Param("status") String status);
    int deleteDraft(@Param("id") Long id, @Param("authorId") Long authorId);
    int sendOfflineToReview(@Param("id") Long id, @Param("operatorId") Long operatorId);
    long countPublished(@Param("category") String category, @Param("keyword") String keyword);

    /** 后台科普内容列表（按分类与状态筛选，不限定作者） */
    long countAdminByCategory(@Param("category") String category, @Param("status") String status);

    List<Post> selectAdminByCategory(@Param("category") String category, @Param("status") String status,
                                     @Param("offset") long offset, @Param("limit") int limit);

    Post selectByIdAny(@Param("id") Long id);

    /** 后台编辑科普内容：不限作者与状态（管理员/超管维护） */
    /** 科普内容状态：发布/下架时补 publish_time，避免 ck_post_publish_time 约束 */
    int setScienceStatus(@Param("id") Long id, @Param("status") String status);

    int updateAdminScience(@Param("id") Long id, @Param("title") String title,
                           @Param("content") String content, @Param("operatorId") Long operatorId);
    List<PublicPost> selectPublishedPage(@Param("category") String category, @Param("keyword") String keyword,
                                        @Param("offset") long offset, @Param("limit") int limit);
    PublicPost selectPublishedById(@Param("id") Long id);
    List<PostInteractionCounts> selectInteractionCounts(@Param("postIds") List<Long> postIds);
    List<PublicPostComment> selectPublicComments(@Param("postId") Long postId,
                                                @Param("offset") long offset, @Param("limit") int limit);
    Long lockCommentAuthor(@Param("userId") Long userId);
    boolean hasRecentComment(@Param("userId") Long userId);
    int insertComment(@Param("postId") Long postId, @Param("userId") Long userId,
                      @Param("content") String content);
    Integer selectLikeDeleted(@Param("postId") Long postId, @Param("userId") Long userId);
    int insertLike(@Param("postId") Long postId, @Param("userId") Long userId);
    int updateLikeDeleted(@Param("postId") Long postId, @Param("userId") Long userId,
                          @Param("deleted") int deleted);
    long countActiveLikes(@Param("postId") Long postId);
    long countReviewQueue(@Param("status") String status, @Param("category") String category,
                          @Param("keyword") String keyword);
    List<Post> selectReviewQueue(@Param("status") String status, @Param("category") String category,
                                 @Param("keyword") String keyword, @Param("offset") long offset,
                                 @Param("limit") int limit);
    Post selectForReview(@Param("id") Long id);
    Post lockForReview(@Param("id") Long id);
    int finishReview(@Param("id") Long id, @Param("operatorId") Long operatorId,
                     @Param("expectedStatus") String expectedStatus, @Param("status") String status,
                     @Param("opinion") String opinion);
    List<Long> selectRejectionIds(@Param("id") Long id);
    int insertReview(@Param("review") ContentReview review);
}
