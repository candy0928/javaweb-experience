package com.bjfu.senzhi.controller.identify;

import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.service.identify.LocalImageStorage;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.MultipartHttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * 二轮保留原解析器的字段/数量/大小防护，仅检查Spring已解析的数据。
 * 不再读原始请求流，不创建第二个multipart解析器，不把图片缓冲到byte[]。
 * 文件名、扩展名/MIME、真实签名和ImageIO解码在Service/LocalImageStorage中执行。
 */
public final class MultipartImageReader {
    private MultipartImageReader() { }
    public static void validateResolved(MultipartHttpServletRequest request, MultipartFile file, long maxBytes) {
        if(file==null)throw new BizException(422,"请选择文件");
        int files=0;
        for(Map.Entry<String,List<MultipartFile>> entry:request.getMultiFileMap().entrySet()) {
            if(!"file".equals(entry.getKey()))throw new BizException(422,"不支持的上传字段");
            files+=entry.getValue().size();
        }
        if(files!=1)throw new BizException(422,"每次只能上传一个文件，字段名为file");
        int fields=files;
        for(Map.Entry<String,String[]> entry:request.getParameterMap().entrySet()) {
            // bizType is a compatibility hint only, never a trusted ownership/association input.
            if(!"bizType".equals(entry.getKey()))throw new BizException(422,"不支持的上传字段");
            String[] values=entry.getValue();
            if(values==null)throw new BizException(422,"业务类型无效");
            fields+=values.length;
            for(String value:values)
                if(value==null||value.getBytes(StandardCharsets.UTF_8).length>64)throw new BizException(422,"业务类型过长");
        }
        if(fields>4)throw new BizException(422,"上传字段过多");
        long limit=LocalImageStorage.isAudioName(file.getOriginalFilename()) ? Math.min(maxBytes,com.bjfu.senzhi.service.identify.AudioUploadValidator.MAX_BYTES) : maxBytes;
        if(file.getSize()>limit)throw new BizException(413,LocalImageStorage.sizeMessage(file.getOriginalFilename()));
        if(file.getSize()<0||file.isEmpty())throw new BizException(422,"不能上传空文件");
    }
}
