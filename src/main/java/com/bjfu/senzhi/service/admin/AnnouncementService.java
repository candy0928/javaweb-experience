package com.bjfu.senzhi.service.admin;

import java.util.List;
import java.util.Map;

/** 公告维护与前台展示。 */
public interface AnnouncementService {

    List<Map<String, Object>> page(int pageNum, int pageSize);

    long count();

    Map<String, Object> detail(Long id);

    void save(Long id, String title, String content, String status, Long operatorId);

    void changeStatus(Long id, String status, Long operatorId);

    void remove(Long id, Long operatorId);

    /** 前台：已发布公告 */
    List<Map<String, Object>> published(int limit);
}
