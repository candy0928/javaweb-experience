package com.bjfu.senzhi.dto;
import com.bjfu.senzhi.entity.AnswerReference;
import com.bjfu.senzhi.util.StatusDict;
/** 只显示经来源适配器验证的引用元数据，不拼接未经确认的目标URL。 */
public class ChatReferenceRow {
    private final String refType, refDesc;
    private final Long refId;
    public ChatReferenceRow(AnswerReference ref) { refType=ref.getRefType(); refId=ref.getRefId(); refDesc=ref.getRefDesc(); }
    public String getRefType() { return refType; }
    public String getRefTypeLabel() { return StatusDict.label(StatusDict.REF_TYPE, refType); }
    public Long getRefId() { return refId; }
    public String getRefDesc() { return refDesc; }
}
