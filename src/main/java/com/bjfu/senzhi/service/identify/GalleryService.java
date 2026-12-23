package com.bjfu.senzhi.service.identify;

import com.bjfu.senzhi.entity.identify.FileInfo;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.identify.GalleryMapper;
import com.bjfu.senzhi.mapper.identify.IdentifyFileMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
public class GalleryService {
    private final GalleryMapper gallery;
    private final IdentifyFileMapper files;
    private final LocalImageStorage storage;

    public GalleryService(GalleryMapper gallery, IdentifyFileMapper files, LocalImageStorage storage) {
        this.gallery = gallery;
        this.files = files;
        this.storage = storage;
    }

    public Set<Long> used(List<Long> ids) {
        if (ids.isEmpty()) return Collections.emptySet();
        List<String> tables = gallery.communityTables();
        return new HashSet<>(gallery.usedImages(ids, tables.contains("post_image"), tables.contains("post_revision")));
    }

    private FileInfo lock(Long owner, Long id) {
        if (owner == null || owner < 1 || id == null || id < 1) throw new BizException(422, "图片编号无效");
        FileInfo file = files.lockOwnedFile(id, owner);
        if (file == null || !"IMAGE".equals(file.getMediaType()))
            throw new BizException(404, "图片不存在或无权操作");
        return file;
    }

    @Transactional
    public void rename(Long owner, Long id, String base) {
        FileInfo file = lock(owner, id);
        if (base == null || base.trim().isEmpty()) throw new BizException(422, "请输入图片名称");
        String old = file.getOriginalName();
        String name = base.trim() + old.substring(old.lastIndexOf('.'));
        storage.validateMetadata(name, file.getFileType());
        if (!name.equals(old) && gallery.rename(owner, id, name) != 1)
            throw new BizException(409, "图片已变更，请刷新");
    }

    @Transactional
    public int remove(Long owner, List<Long> input) {
        if (input == null || input.isEmpty() || input.size() > 100 || input.contains(null))
            throw new BizException(422, "请选择 1 至 100 张图片");
        // 固定加锁顺序，与绑定附件共用文件行锁。整批验证后才更新。
        List<Long> ids = new ArrayList<>(new TreeSet<>(input));
        for (Long id : ids) lock(owner, id);
        Set<Long> busy = used(ids);
        if (!busy.isEmpty()) throw new BizException(409, "图片 " + busy + " 已被业务引用，本次未删除任何图片");
        if (gallery.remove(owner, ids) != ids.size()) throw new BizException(409, "图片已变更，请刷新");
        return ids.size();
    }
}
