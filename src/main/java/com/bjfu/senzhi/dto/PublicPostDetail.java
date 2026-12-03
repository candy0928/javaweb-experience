package com.bjfu.senzhi.dto;

public class PublicPostDetail {
    private final PublicPost post;
    private final PageResult<PublicPostComment> comments;
    private final boolean liked;

    public PublicPostDetail(PublicPost post, PageResult<PublicPostComment> comments, boolean liked) {
        this.post = post;
        this.comments = comments;
        this.liked = liked;
    }

    public PublicPost getPost() { return post; }
    public PageResult<PublicPostComment> getComments() { return comments; }
    public boolean isLiked() { return liked; }
}
