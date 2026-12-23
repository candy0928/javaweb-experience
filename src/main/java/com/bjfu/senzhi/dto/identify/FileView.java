package com.bjfu.senzhi.dto.identify;

import com.bjfu.senzhi.entity.identify.FileInfo;

import com.fasterxml.jackson.annotation.JsonIgnore;

/** 页面和JSON投影，只包含安全展示字段，不返回uploaderId/serverPath/sha256。 */
public class FileView {
    private final FileInfo file;
    public FileView(FileInfo file) { this.file = file; }
    public String getMediaType() { return file.getMediaType(); }
    public Long getFileId() { return file.getId(); }
    public String getOriginalName() { return file.getOriginalName(); }
    public String getFileType() { return file.getFileType(); }
    public Long getFileSize() { return file.getFileSize(); }
    /** 只供 JSP 判断是否本人图片；JSON 输出不暴露上传者编号。 */
    @JsonIgnore
    public Long getUploaderId() { return file.getUploaderId(); }
    public Integer getImageWidth() { return file.getImageWidth(); }
    public Integer getImageHeight() { return file.getImageHeight(); }
    public java.util.Date getCreateTime() { return file.getCreateTime(); }
    /** 应用内路径，不包含contextPath；页面使用c:url。 */
    public String getUrl() { return "/api/file/" + file.getId() + "/content"; }
}
