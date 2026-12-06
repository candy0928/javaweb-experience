package com.bjfu.senzhi.dto;
import com.bjfu.senzhi.entity.AnswerReference;
import com.bjfu.senzhi.util.StatusDict;
/** 只显示经来源适配器验证的引用元数据，不拼接未经确认的目标URL。 */
public class ChatReferenceRow {
    private final String refType, refDesc;
    private final Long refId;
    private final boolean available;
    public ChatReferenceRow(AnswerReference ref) { this(ref, true); }
    public ChatReferenceRow(AnswerReference ref, boolean available) {
        refType=ref.getRefType(); refId=ref.getRefId(); refDesc=ref.getRefDesc(); this.available=available;
    }
    public String getRefType() { return refType; }
    public String getRefTypeLabel() { return StatusDict.label(StatusDict.REF_TYPE, refType); }
    public Long getRefId() { return refId; }
    /** 不可用时连旧描述一起隐藏，避免任何视图复用历史快照泄露失效来源。 */
    public String getRefDesc() { return available ? refDesc : null; }
    /** 历史引用按 owner 当前可见性复核；false 时页面不得展示旧描述。 */
    public boolean isAvailable() { return available; }
    /** 可用引用给出真实目标地址；不可用引用不生成链接，避免指向已失效条目。 */
    public String getLinkUrl() {
        if (!available || refId == null || refId <= 0) return null;
        if ("KNOWLEDGE".equals(refType)) return "/knowledge/" + refId;
        if ("SPECIES".equals(refType)) return "/species/" + refId;
        return null;
    }
}
