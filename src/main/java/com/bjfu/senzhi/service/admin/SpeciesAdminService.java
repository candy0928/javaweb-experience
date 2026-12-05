package com.bjfu.senzhi.service.admin;

import com.bjfu.senzhi.entity.Species;

/** 物种资料后台维护（任务书 8(1)）：只改资料字段，不动分类归属与审核状态。 */
public interface SpeciesAdminService {

    SpeciessPage page(String keyword, String category, int pageNum, int pageSize);

    /** 编辑回显 */
    Species detail(Long id);

    /** 保存资料：校验 + 更新 + 写操作日志（AOP 自动记录） */
    void updateInfo(Long id, String nameCn, String nameLatin, String protectionLevel,
                    String habitat, String morphology, String intro, String source, Long operatorId);

    /** 列表 + 总数的小载体（避免为一个页面新增 DTO 文件） */
    final class SpeciessPage {
        private final java.util.List<Species> list;
        private final long total;

        public SpeciessPage(java.util.List<Species> list, long total) {
            this.list = list;
            this.total = total;
        }

        public java.util.List<Species> getList() { return list; }
        public long getTotal() { return total; }
    }
}
