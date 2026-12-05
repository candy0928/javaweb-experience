package com.bjfu.senzhi.service.admin;

import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.admin.AnnouncementMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

/** 公告实现。方法名 save/change/remove 会被 AOP 记录到操作日志。 */
@Service
public class AnnouncementServiceImpl implements AnnouncementService {

    private static final List<String> STATUSES = Arrays.asList("DRAFT", "PUBLISHED", "OFFLINE");

    @Autowired
    private AnnouncementMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public List<Map<String, Object>> page(int pageNum, int pageSize) {
        int page = pageNum < 1 ? 1 : pageNum;
        return mapper.selectPage((page - 1) * pageSize, pageSize);
    }

    @Override
    @Transactional(readOnly = true)
    public long count() {
        return mapper.count();
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, Object> detail(Long id) {
        Map<String, Object> row = id == null ? null : mapper.selectById(id);
        if (row == null) {
            throw new BizException(404, "公告不存在");
        }
        return row;
    }

    @Override
    @Transactional
    public void save(Long id, String title, String content, String status, Long operatorId) {
        String t = title == null ? "" : title.trim();
        if (t.isEmpty()) {
            throw new BizException(422, "公告标题不能为空");
        }
        if (t.length() > 120) {
            throw new BizException(422, "标题不超过 120 字");
        }
        String c = content == null ? "" : content.trim();
        if (c.isEmpty()) {
            throw new BizException(422, "公告正文不能为空");
        }
        if (c.length() > 5000) {
            throw new BizException(422, "公告正文不超过 5000 字");
        }
        String s = STATUSES.contains(status) ? status : "DRAFT";
        if (id == null) {
            mapper.insert(t, c, s, operatorId);
        } else {
            detail(id);
            mapper.update(id, t, c, s, operatorId);
        }
    }

    @Override
    @Transactional
    public void changeStatus(Long id, String status, Long operatorId) {
        if (!STATUSES.contains(status)) {
            throw new BizException(422, "公告状态无效");
        }
        detail(id);
        mapper.updateStatus(id, status, operatorId);
    }

    @Override
    @Transactional
    public void remove(Long id, Long operatorId) {
        detail(id);
        mapper.logicalDelete(id, operatorId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Map<String, Object>> published(int limit) {
        return mapper.selectPublished(limit <= 0 ? 5 : limit);
    }
}
