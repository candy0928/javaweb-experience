package com.bjfu.senzhi.dto;

import com.bjfu.senzhi.util.StatusDict;
import com.fasterxml.jackson.annotation.JsonIgnore;

import java.util.Date;

/** 公开字段，避免返回审核意见和内部审计信息。 */
public class PublicPost {
    private Long id;
    private Long authorId;
    private String category;
    private String title;
    private String content;
    private String authorName;
    private Date publishTime;
    private PostInteractionCounts interactionCounts;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    @JsonIgnore
    public Long getAuthorId() { return authorId; }
    public void setAuthorId(Long authorId) { this.authorId = authorId; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getCategoryLabel() { return StatusDict.label(StatusDict.POST_CATEGORY, category); }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getAuthorName() { return authorName; }
    public void setAuthorName(String authorName) { this.authorName = authorName; }
    public Date getPublishTime() { return publishTime; }
    public void setPublishTime(Date publishTime) { this.publishTime = publishTime; }
    @JsonIgnore
    public long getCommentCount() { return interactionCounts == null ? 0 : interactionCounts.getCommentCount(); }
    @JsonIgnore
    public long getLikeCount() { return interactionCounts == null ? 0 : interactionCounts.getLikeCount(); }
    public void setInteractionCounts(PostInteractionCounts interactionCounts) {
        this.interactionCounts = interactionCounts;
    }
}
