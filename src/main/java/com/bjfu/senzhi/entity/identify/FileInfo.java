package com.bjfu.senzhi.entity.identify;

/** 成员2：file_info内部实体；不直接暴露存储路径。 */
public class FileInfo {
    private Long id;
    private String originalName;
    private String serverName;
    private String serverPath;
    private String fileType;
    private Long fileSize;
    private String mediaType;
    private Long uploaderId;
    private Long orgId;
    private String accessScope;
    private String sha256;
    private Integer imageWidth;
    private Integer imageHeight;
    private java.util.Date createTime;
    private java.util.Date updateTime;
    private Integer deleted;
    public Long getId() { return id; }
    public void setId(Long value) { this.id = value; }
    public String getOriginalName() { return originalName; }
    public void setOriginalName(String value) { this.originalName = value; }
    public String getServerName() { return serverName; }
    public void setServerName(String value) { this.serverName = value; }
    public String getServerPath() { return serverPath; }
    public void setServerPath(String value) { this.serverPath = value; }
    public String getFileType() { return fileType; }
    public void setFileType(String value) { this.fileType = value; }
    public Long getFileSize() { return fileSize; }
    public void setFileSize(Long value) { this.fileSize = value; }
    public String getMediaType() { return mediaType; }
    public void setMediaType(String value) { this.mediaType = value; }
    public Long getUploaderId() { return uploaderId; }
    public void setUploaderId(Long value) { this.uploaderId = value; }
    public Long getOrgId() { return orgId; }
    public void setOrgId(Long value) { this.orgId = value; }
    public String getAccessScope() { return accessScope; }
    public void setAccessScope(String value) { this.accessScope = value; }
    public String getSha256() { return sha256; }
    public void setSha256(String value) { this.sha256 = value; }
    public Integer getImageWidth() { return imageWidth; }
    public void setImageWidth(Integer value) { this.imageWidth = value; }
    public Integer getImageHeight() { return imageHeight; }
    public void setImageHeight(Integer value) { this.imageHeight = value; }
    public java.util.Date getCreateTime() { return createTime; }
    public void setCreateTime(java.util.Date value) { this.createTime = value; }
    public java.util.Date getUpdateTime() { return updateTime; }
    public void setUpdateTime(java.util.Date value) { this.updateTime = value; }
    public Integer getDeleted() { return deleted; }
    public void setDeleted(Integer value) { this.deleted = value; }
}
