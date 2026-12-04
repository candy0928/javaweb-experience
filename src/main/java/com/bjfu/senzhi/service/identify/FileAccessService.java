package com.bjfu.senzhi.service.identify;
import com.bjfu.senzhi.dto.identify.FileContent;
import java.io.IOException;
/** 正式受控附件读取契约；actorId必须与CurrentUser一致。 */
public interface FileAccessService {
    java.util.List<com.bjfu.senzhi.dto.identify.RelatedFileView> listRelated(Long actorId, String bizType, Long bizId);
    FileContent readRelated(Long actorId, String bizType, Long bizId, Long fileId) throws IOException;
}
