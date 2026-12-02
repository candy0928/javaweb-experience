package com.bjfu.senzhi.mapper;

import com.bjfu.senzhi.dto.PublicPost;
import com.bjfu.senzhi.entity.Post;
import com.bjfu.senzhi.entity.ContentReview;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface PostMapper {
    int insertDraft(@Param("post") Post post);
    long countOwned(@Param("authorId") Long authorId, @Param("status") String status);
    List<Post> selectOwnedPage(@Param("authorId") Long authorId, @Param("status") String status,
                              @Param("offset") long offset, @Param("limit") int limit);
    Post selectOwnedById(@Param("id") Long id, @Param("authorId") Long authorId);
    int updateDraft(@Param("post") Post post);
    int submitOwned(@Param("id") Long id, @Param("authorId") Long authorId, @Param("status") String status);
    int deleteDraft(@Param("id") Long id, @Param("authorId") Long authorId);
    int sendOfflineToReview(@Param("id") Long id, @Param("operatorId") Long operatorId);
    long countPublished(@Param("category") String category, @Param("keyword") String keyword);
    List<PublicPost> selectPublishedPage(@Param("category") String category, @Param("keyword") String keyword,
                                        @Param("offset") long offset, @Param("limit") int limit);
    PublicPost selectPublishedById(@Param("id") Long id);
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
