package com.bjfu.senzhi.dto;

public class PostLikeResult {
    private final boolean liked;
    private final long likeCount;

    public PostLikeResult(boolean liked, long likeCount) {
        this.liked = liked;
        this.likeCount = likeCount;
    }

    public boolean isLiked() { return liked; }
    public long getLikeCount() { return likeCount; }
}
