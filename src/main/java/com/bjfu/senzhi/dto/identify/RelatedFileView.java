package com.bjfu.senzhi.dto.identify;
/** 附件列表安全投影，不包含上传者、文件名或存储路径。 */
public class RelatedFileView {
 private Long fileId;private String mediaType;
 public Long getFileId(){return fileId;} public void setFileId(Long value){fileId=value;}
 public String getMediaType(){return mediaType;} public void setMediaType(String value){mediaType=value;}
}
