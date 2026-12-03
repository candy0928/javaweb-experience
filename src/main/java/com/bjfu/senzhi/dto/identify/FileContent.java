package com.bjfu.senzhi.dto.identify;
import com.bjfu.senzhi.entity.identify.FileInfo;
import java.io.*;
/** 后端流句柄，调用者try-with-resources关闭；metadata为无磁盘路径的副本。禁止JSON输出本句柄。 */
public final class FileContent implements AutoCloseable {
    private final RelatedFileContent delegate;
    public FileContent(RelatedFileContent delegate) { this.delegate=delegate; }
    public InputStream getContent() { return delegate.getStream(); }
    public FileInfo getMetadata() {
        FileInfo f=new FileInfo(); f.setId(delegate.getFileId()); f.setFileSize(delegate.getFileSize());
        f.setFileType(delegate.getFileType()); f.setMediaType(delegate.getMediaType()); return f;
    }
    public void close() throws IOException { delegate.close(); }
}
