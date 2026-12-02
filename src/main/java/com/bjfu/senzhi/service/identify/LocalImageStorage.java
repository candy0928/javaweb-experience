package com.bjfu.senzhi.service.identify;

import com.bjfu.senzhi.entity.identify.FileInfo;
import com.bjfu.senzhi.exception.BizException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.http.MediaType;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.FileImageInputStream;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** 文件只落在仓库外。临时文件/最终文件归本次上传所有，失败不会删除他人的文件。 */
@Component
public class LocalImageStorage {
    private static final Logger log = LoggerFactory.getLogger(LocalImageStorage.class);
    public static final long MAX_IMAGE_BYTES = 20L * 1024 * 1024;
    public static final String SIZE_MESSAGE = "文件不能超过 20MB，请压缩或换一张图片";
    private final Path root;
    private final long maxBytes;
    /**
     * 上传根目录：优先取系统属性 {@code senzhi.m2.uploadRoot}，
     * 否则用"用户目录/senzhi/runtime/upload/identify"（仓库与 webapps 之外，跨平台）。
     *
     * <p>原默认值写死了 Windows 盘符路径，在 macOS/Linux 上不是绝对路径，
     * 会导致构造器抛异常、整个 Spring 容器启动失败。</p>
     */
    private static Path defaultRoot() {
        String configured = System.getProperty("senzhi.m2.uploadRoot");
        if (configured != null && !configured.trim().isEmpty()) {
            return Paths.get(configured.trim());
        }
        return Paths.get(System.getProperty("user.home"), "senzhi", "runtime", "upload", "identify");
    }

    public LocalImageStorage() {
        this(defaultRoot(), MAX_IMAGE_BYTES);
    }
    public LocalImageStorage(Path root, long maxBytes) {
        if (root == null || !root.isAbsolute() || maxBytes < 1 || maxBytes > MAX_IMAGE_BYTES)
            throw new IllegalArgumentException("Invalid M2 storage configuration");
        this.root = root.normalize(); this.maxBytes = maxBytes;
        for (Path p = this.root; p != null; p = p.getParent()) {
            if (Files.exists(p.resolve(".git")) || (p.getFileName()!=null && "webapps".equalsIgnoreCase(p.getFileName().toString())))
                throw new IllegalArgumentException("M2 uploads must be outside repositories and webapps");
        }
    }
    public long getMaxBytes() { return maxBytes; }
    public Path getRoot() { return root; }
    public String validateName(String name) {
        if (name == null || name.trim().isEmpty() || name.length() > 200 || !name.equals(name.trim())
                || name.contains("/") || name.contains("\\") || name.contains("..") || name.contains(":"))
            throw new BizException(422, "文件名不合法");
        for (char c : name.toCharArray()) if (Character.isISOControl(c)) throw new BizException(422, "文件名不合法");
        int dot = name.lastIndexOf('.');
        String ext = dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
        if (!("jpg".equals(ext) || "jpeg".equals(ext) || "png".equals(ext)))
            throw new BizException(415, "仅支持 JPG、JPEG、PNG 图片");
        return ext;
    }
    /** 声明类型只是第一道校验；后续仍校验签名和完整ImageIO解码。 */
    public String validateMetadata(String name, String contentType) {
        String extension = validateName(name);
        if (contentType == null || contentType.trim().isEmpty())
            throw new BizException(415, "图片Content-Type不能为空");
        final String mime;
        try {
            MediaType parsed = MediaType.parseMediaType(contentType);
            mime = (parsed.getType() + "/" + parsed.getSubtype()).toLowerCase(Locale.ROOT);
        } catch (IllegalArgumentException e) {
            throw new BizException(415, "图片Content-Type无效");
        }
        String expected = "png".equals(extension) ? "image/png" : "image/jpeg";
        if (!expected.equals(mime)) throw new BizException(415, "扩展名与Content-Type不一致");
        return extension;
    }
    private void safeDirectory(Path directory) throws IOException {
        // Reject symlinks in every existing ancestor, including Windows junction aliases resolved by realPath.
        for (Path p = directory; p != null; p = p.getParent())
            if (Files.isSymbolicLink(p)) throw new IOException("Storage directory must not be a symbolic link");
        Files.createDirectories(directory);
        if (!directory.toRealPath().startsWith(root.toRealPath())) throw new IOException("Storage directory escaped root");
    }
    public FileInfo store(InputStream input, String originalName, String contentType, long declaredSize) throws IOException {
        String extension = validateMetadata(originalName, contentType);
        if (input == null) throw new BizException(422, "请选择图片");
        if (declaredSize > maxBytes) throw new BizException(413, SIZE_MESSAGE);
        safeDirectory(root); Path temporary = null, target = null; boolean success = false;
        try {
            Path tempDir = root.resolve(".tmp"); safeDirectory(tempDir);
            temporary = Files.createTempFile(tempDir, "m2-", ".part");
            MessageDigest digest = sha256(); long size = 0;
            try (OutputStream out = Files.newOutputStream(temporary)) {
                byte[] buffer = new byte[8192]; int n;
                while ((n = input.read(buffer)) != -1) {
                    if (n == 0) continue;
                    size += n;
                    if (size > maxBytes) throw new BizException(413, SIZE_MESSAGE);
                    digest.update(buffer, 0, n); out.write(buffer, 0, n);
                }
            }
            if (size == 0) throw new BizException(422, "不能上传空文件");
            if (declaredSize >= 0 && size != declaredSize) throw new BizException(422, "图片传输不完整，请重试");
            Image image = decode(temporary, extension);
            String month = LocalDate.now(ZoneId.of("Asia/Shanghai")).format(DateTimeFormatter.ofPattern("yyyyMM"));
            Path directory = root.resolve(month); safeDirectory(directory);
            String serverName = UUID.randomUUID().toString() + image.suffix;
            target = directory.resolve(serverName);
            Files.move(temporary, target); // no REPLACE_EXISTING; never overwrite another upload
            FileInfo f = new FileInfo(); f.setOriginalName(originalName); f.setServerName(serverName);
            f.setServerPath(month + "/" + serverName); f.setFileSize(size); f.setFileType(image.mime);
            f.setMediaType("IMAGE"); f.setAccessScope("PRIVATE"); f.setImageWidth(image.width); f.setImageHeight(image.height);
            StringBuilder hash = new StringBuilder(); for (byte b : digest.digest()) hash.append(String.format("%02x", b & 255));
            f.setSha256(hash.toString()); success = true; return f;
        } finally {
            cleanup(temporary);
            if (!success) cleanup(target);
        }
    }
    private Image decode(Path path, String extension) throws IOException {
        byte[] signature = new byte[8];
        try (InputStream in = Files.newInputStream(path)) { int n = in.read(signature); if (n < 3) throw new BizException(415, "图片内容无效"); }
        boolean png = Arrays.equals(signature, new byte[]{(byte)137,80,78,71,13,10,26,10});
        boolean jpeg = (signature[0]&255)==255 && (signature[1]&255)==216 && (signature[2]&255)==255;
        if ((!png && !jpeg) || (png != "png".equals(extension))) throw new BizException(415, "文件扩展名与真实图片格式不匹配");
        try (FileImageInputStream stream = new FileImageInputStream(path.toFile())) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(stream);
            if (!readers.hasNext()) throw new BizException(415, "无法解析图片内容");
            ImageReader reader = readers.next();
            try {
                reader.setInput(stream, true, true);
                String format = reader.getFormatName();
                if (!(png ? "png".equalsIgnoreCase(format) : ("jpeg".equalsIgnoreCase(format) || "jpg".equalsIgnoreCase(format))))
                    throw new BizException(415, "真实图片格式不受支持");
                int w = reader.getWidth(0), h = reader.getHeight(0);
                if (w < 1 || h < 1 || w > 10000 || h > 10000 || (long)w*h > 20000000)
                    throw new BizException(422, "图片尺寸过大或无效");
                BufferedImage decoded = reader.read(0);
                if (decoded == null) throw new BizException(415, "图片内容损坏");
                decoded.flush(); return new Image(w,h,png ? ".png" : ".jpg",png ? "image/png" : "image/jpeg");
            } catch (javax.imageio.IIOException e) { throw new BizException(415, "图片内容损坏"); }
            finally { reader.dispose(); }
        }
    }
    private static MessageDigest sha256() {
        try { return MessageDigest.getInstance("SHA-256"); } catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
    public Path ownedPath(FileInfo f) throws IOException {
        if (f == null || f.getServerPath() == null) throw new IOException("Missing file path");
        Path relative = Paths.get(f.getServerPath());
        if (relative.isAbsolute() || relative.toString().contains("..") || relative.toString().contains(":")) throw new IOException("Invalid stored path");
        Path path = root.resolve(relative).normalize();
        if (!path.startsWith(root) || !Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)
                || !path.toRealPath().startsWith(root.toRealPath())) throw new IOException("Stored file is unavailable");
        if (f.getFileSize() == null || Files.size(path) != f.getFileSize()) throw new IOException("Stored file size differs");
        return path;
    }
    public void remove(FileInfo f) { if (f != null) cleanup(root.resolve(f.getServerPath()).normalize()); }
    private void cleanup(Path path) {
        if (path == null || !path.normalize().startsWith(root)) return;
        try { Files.deleteIfExists(path); } catch (IOException e) { log.warn("M2上传清理失败，需人工对账：{}",path); }
    }
    private static class Image {
        final int width,height; final String suffix,mime;
        Image(int w,int h,String suffix,String mime) {width=w;height=h;this.suffix=suffix;this.mime=mime;}
    }
}
