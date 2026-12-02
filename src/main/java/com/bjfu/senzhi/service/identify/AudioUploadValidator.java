package com.bjfu.senzhi.service.identify;

import com.bjfu.senzhi.exception.BizException;
import org.springframework.http.MediaType;
import java.io.*;
import java.nio.file.*;

/** 音频仅验证声明和文件头，不解码，也不宣称文件可播放。 */
public final class AudioUploadValidator {
    public static final long MAX_BYTES = 10L * 1024 * 1024;
    public static final String SIZE_MESSAGE = "音频文件不能超过 10MB";
    private AudioUploadValidator() { }
    public static boolean supports(String extension) {
        return "mp3".equals(extension) || "wav".equals(extension);
    }
    public static String validateMime(String extension, String contentType) {
        final String mime;
        try {
            MediaType type = MediaType.parseMediaType(contentType == null ? "" : contentType);
            mime = (type.getType() + "/" + type.getSubtype()).toLowerCase(java.util.Locale.ROOT);
        } catch (IllegalArgumentException e) { throw new BizException(415, "音频Content-Type无效"); }
        if ("mp3".equals(extension) && "audio/mpeg".equals(mime)) return "audio/mpeg";
        if ("wav".equals(extension) && ("audio/wav".equals(mime) || "audio/x-wav".equals(mime))) return "audio/wav";
        throw new BizException(415, "音频扩展名与Content-Type不一致");
    }
    public static String validateHeader(Path path, String extension) throws IOException {
        byte[] header = new byte[12];
        try (DataInputStream in = new DataInputStream(Files.newInputStream(path))) {
            try { in.readFully(header, 0, "mp3".equals(extension) ? 3 : 12); }
            catch (EOFException e) { throw new BizException(415, "音频文件头不完整"); }
        }
        if ("mp3".equals(extension)) {
            if (header[0]=='I' && header[1]=='D' && header[2]=='3') return "audio/mpeg";
        } else if (header[0]=='R' && header[1]=='I' && header[2]=='F' && header[3]=='F'
                && header[8]=='W' && header[9]=='A' && header[10]=='V' && header[11]=='E') return "audio/wav";
        throw new BizException(415, "音频文件头与扩展名不匹配");
    }
}
