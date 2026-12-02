package com.bjfu.senzhi.service.identify;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.dto.PageResult;
import com.bjfu.senzhi.dto.identify.FileView;
import com.bjfu.senzhi.entity.identify.FileInfo;
import java.io.*;

public interface IdentifyFileService {
    FileView upload(Long actorId, String filename, String contentType, InputStream content, long declaredSize) throws IOException;
    PageResult<FileView> pageMine(Long actorId, PageQuery query);
    FileInfo metadataMine(Long actorId, Long id);
    InputStream openMine(Long actorId, Long id) throws IOException;
    long maxImageBytes();
}
