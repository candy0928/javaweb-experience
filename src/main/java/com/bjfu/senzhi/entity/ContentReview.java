package com.bjfu.senzhi.entity;

public class ContentReview {
    private Long id;
    private final Long postId;
    private final Long operatorId;
    private final String result;
    private final String opinion;

    public ContentReview(Long postId, Long operatorId, String result, String opinion) {
        this.postId = postId;
        this.operatorId = operatorId;
        this.result = result;
        this.opinion = opinion;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getPostId() { return postId; }
    public Long getOperatorId() { return operatorId; }
    public String getResult() { return result; }
    public String getOpinion() { return opinion; }
}
