package com.bjfu.senzhi.dto.identify;
import java.io.*;
/** 后端专用资源句柄，不得JSON序列化；调用方必须关闭。不含路径/存储元数据。 */
public final class RelatedFileContent implements AutoCloseable {
 private final java.util.concurrent.atomic.AtomicBoolean closed=new java.util.concurrent.atomic.AtomicBoolean();
 private final Long fileId,size;private final String mediaType,mime;private final InputStream stream;
 public RelatedFileContent(Long id,Long size,String media,String mime,InputStream stream){fileId=id;this.size=size;mediaType=media;this.mime=mime;this.stream=stream;}
 public Long getFileId(){return fileId;} public Long getFileSize(){return size;}
 public String getMediaType(){return mediaType;} public String getFileType(){return mime;}
 public InputStream getStream(){return stream;} public void close()throws IOException{if(closed.compareAndSet(false,true))stream.close();}
}
