package com.bjfu.senzhi.dto;

/** 社区页面使用的有效互动计数。 */
public class PostInteractionCounts {
    private final Long postId;
    private final long commentCount;
    private final long likeCount;

    public PostInteractionCounts(Long postId, long commentCount, long likeCount) {
        this.postId = postId;
        this.commentCount = commentCount;
        this.likeCount = likeCount;
    }

    public Long getPostId() { return postId; }
    public long getCommentCount() { return commentCount; }
    public long getLikeCount() { return likeCount; }
}
