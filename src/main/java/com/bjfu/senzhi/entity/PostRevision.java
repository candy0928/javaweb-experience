package com.bjfu.senzhi.entity;

import java.util.Date;

/** 已发布帖的修订稿：审核通过前不影响公开版本。 */
public class PostRevision {
    private Long id;
    private Long postId;
    private String title;
    private String content;
    private String imageIds;
    private String status;
    private String reviewOpinion;
    private Long reviewerId;
    private Date createTime;
    private Date reviewTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getPostId() { return postId; }
    public void setPostId(Long postId) { this.postId = postId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getImageIds() { return imageIds; }
    public void setImageIds(String imageIds) { this.imageIds = imageIds; }
    public java.util.List<Long> imageFileIds() {
        java.util.List<Long> ids = new java.util.ArrayList<>();
        if (imageIds == null) return ids;
        for (String part : imageIds.split(",")) {
            try {
                long id = Long.parseLong(part.trim());
                if (id > 0) ids.add(id);
            } catch (NumberFormatException ignored) {
                // 兼容历史记录中的空项。
            }
        }
        return ids;
    }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getReviewOpinion() { return reviewOpinion; }
    public void setReviewOpinion(String reviewOpinion) { this.reviewOpinion = reviewOpinion; }
    public Long getReviewerId() { return reviewerId; }
    public void setReviewerId(Long reviewerId) { this.reviewerId = reviewerId; }
    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
    public Date getReviewTime() { return reviewTime; }
    public void setReviewTime(Date reviewTime) { this.reviewTime = reviewTime; }
}
