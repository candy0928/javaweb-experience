package com.bjfu.senzhi.service;

import com.bjfu.senzhi.entity.SpeciesSuggestion;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.SpeciesSuggestionMapper;
import com.bjfu.senzhi.util.CurrentUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/** 物种知识建议：专家提交、管理员审核，通过后直接更新物种档案字段。 */
@Service
public class SpeciesSuggestionService {

    /** 字段白名单：code → 物种表列 / 中文名 */
    private static final Map<String, String> COLUMNS = new LinkedHashMap<String, String>();
    private static final Map<String, String> LABELS = new LinkedHashMap<String, String>();
    static {
        COLUMNS.put("HABITAT", "habitat");       LABELS.put("HABITAT", "栖息环境");
        COLUMNS.put("MORPHOLOGY", "morphology"); LABELS.put("MORPHOLOGY", "形态特征");
        COLUMNS.put("INTRO", "intro");           LABELS.put("INTRO", "物种简介");
        LABELS.put("PROTECTION", "保护级别");     COLUMNS.put("PROTECTION", "protection_level");
        COLUMNS.put("SOURCE", "资料来源");        COLUMNS.put("SOURCE", "source");
    }

    private final SpeciesSuggestionMapper mapper;
    private final RoleService roles;

    @Autowired
    public SpeciesSuggestionService(SpeciesSuggestionMapper mapper, RoleService roles) {
        this.mapper = mapper;
        this.roles = roles;
    }

    public static Map<String, String> fields() { return Collections.unmodifiableMap(LABELS); }

    public static String labelOf(String code) { return LABELS.get(code); }

    private Long actor() {
        Long id = CurrentUser.id();
        if (id == null || id < 1) throw new BizException(401, "请先登录");
        return id;
    }

    public boolean canSuggest() {
        Long id = CurrentUser.id();
        return id != null && roles.hasFunc(id, "SPECIES_SUGGEST");
    }

    public boolean canReview() {
        Long id = CurrentUser.id();
        return id != null && roles.hasFunc(id, "SPECIES_MANAGE");
    }

    @Transactional(rollbackFor = Exception.class)
    public Long submit(Long speciesId, String fieldCode, String value, String reason) {
        return submit(speciesId, null, fieldCode, value, reason);
    }

    @Transactional(rollbackFor = Exception.class)
    public Long submit(Long speciesId, String speciesName, String fieldCode, String value, String reason) {
        Long expert = actor();
        if (!canSuggest()) throw new BizException(403, "没有提交物种建议的权限");
        if ((speciesId == null || speciesId <= 0) && speciesName != null && !speciesName.trim().isEmpty()) {
            speciesId = mapper.idByName(speciesName.trim());
        }
        if (speciesId == null || speciesId <= 0) throw new BizException(422, "请填写或选择物种（名称需与图鉴一致）");
        if (fieldCode == null || !COLUMNS.containsKey(fieldCode)) throw new BizException(422, "请选择建议的字段");
        String v = value == null ? "" : value.trim();
        if (v.length() < 2) throw new BizException(422, "建议内容至少 2 个字");
        if (v.length() > 4000) throw new BizException(422, "建议内容不能超过 4000 字");
        String r = reason == null ? "" : reason.trim();
        if (r.length() < 5) throw new BizException(422, "请填写不少于 5 个字的依据说明");
        if (r.length() > 500) throw new BizException(422, "依据说明不能超过 500 字");
        SpeciesSuggestion row = new SpeciesSuggestion();
        row.setSpeciesId(speciesId);
        row.setExpertId(expert);
        row.setFieldCode(fieldCode);
        row.setSuggestedValue(v);
        row.setReason(r);
        mapper.insert(row);
        return row.getId();
    }

    @Transactional(readOnly = true)
    public List<SpeciesSuggestion> mine(String status, int pageNum, int pageSize) {
        Long expert = actor();
        int size = Math.max(1, Math.min(pageSize, 100));
        int page = Math.max(1, pageNum);
        List<SpeciesSuggestion> list = mapper.listMine(expert, status, (page - 1) * size, size);
        decorate(list);
        return list;
    }

    @Transactional(readOnly = true)
    public long countMine(String status) { return mapper.countMine(actor(), status); }

    @Transactional(readOnly = true)
    public List<SpeciesSuggestion> all(String status, int pageNum, int pageSize) {
        Long id = actor();
        if (!canReview()) throw new BizException(403, "没有审核物种建议的权限");
        int size = Math.max(1, Math.min(pageSize, 100));
        int page = Math.max(1, pageNum);
        List<SpeciesSuggestion> list = mapper.listAll(status, (page - 1) * size, size);
        decorate(list);
        return list;
    }

    @Transactional(readOnly = true)
    public long countAll(String status) {
        actor();
        if (!canReview()) throw new BizException(403, "没有审核物种建议的权限");
        return mapper.countAll(status);
    }

    @Transactional(rollbackFor = Exception.class)
    public void review(Long id, boolean approve, String note) {
        Long reviewer = actor();
        if (!canReview()) throw new BizException(403, "没有审核物种建议的权限");
        SpeciesSuggestion row = id == null ? null : mapper.find(id);
        if (row == null) throw new BizException(404, "建议不存在");
        if (!"PENDING".equals(row.getStatus())) throw new BizException(409, "该建议已处理，请刷新");
        String n = note == null ? "" : note.trim();
        if (n.length() > 500) throw new BizException(422, "审核意见不能超过 500 字");
        if (!approve && n.isEmpty()) throw new BizException(422, "驳回请填写审核意见");
        String column = COLUMNS.get(row.getFieldCode());
        if (approve && column != null) {
            mapper.updateSpeciesField(row.getSpeciesId(), column, row.getSuggestedValue());
        }
        if (mapper.review(id, approve ? "APPROVED" : "REJECTED", reviewer, n) != 1) {
            throw new BizException(409, "该建议已被处理，请刷新");
        }
    }

    public List<Map<String, Object>> speciesOptions() { return mapper.speciesOptions(); }

    private void decorate(List<SpeciesSuggestion> list) {
        for (SpeciesSuggestion s : list) {
            s.setFieldLabel(LABELS.get(s.getFieldCode()));
            s.setStatusLabel(statusLabel(s.getStatus()));
        }
    }

    public static String statusLabel(String status) {
        if ("APPROVED".equals(status)) return "已采纳";
        if ("REJECTED".equals(status)) return "未采纳";
        return "待审核";
    }
}
