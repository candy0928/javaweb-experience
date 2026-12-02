package com.bjfu.senzhi.entity;

public class ExpertQuestionSupplement {
    private Long id;
    private Long questionId;
    private Long authorId;
    private String content;
    private java.util.Date createTime;
    private String authorName;
    public Long getId(){return id;}
    public void setId(Long value){id=value;}
    public Long getQuestionId(){return questionId;}
    public void setQuestionId(Long value){questionId=value;}
    public Long getAuthorId(){return authorId;}
    public void setAuthorId(Long value){authorId=value;}
    public String getContent(){return content;}
    public void setContent(String value){content=value;}
    public java.util.Date getCreateTime(){return createTime;}
    public void setCreateTime(java.util.Date value){createTime=value;}
    public String getAuthorName(){return authorName;}
    public void setAuthorName(String value){authorName=value;}
}
