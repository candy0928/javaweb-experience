package com.bjfu.senzhi.dto.audio;

import com.bjfu.senzhi.dto.identify.FileView;
import com.bjfu.senzhi.dto.identify.IdentifyTaskDetail;
import com.bjfu.senzhi.entity.identify.IdentifyResult;
import com.bjfu.senzhi.util.StatusDict;
import java.math.BigDecimal;
import java.util.Date;

/** 适配成员2的字段DTO为JSP JavaBean，不暴露文件存储路径。 */
public class SoundTaskView {
    private final IdentifyTaskDetail detail;
    private final FileView file;
    private final com.bjfu.senzhi.entity.Species species;
    public SoundTaskView(IdentifyTaskDetail detail, FileView file) { this(detail, file, null); }
    public SoundTaskView(IdentifyTaskDetail detail, FileView file, com.bjfu.senzhi.entity.Species species) { this.detail = detail; this.file = file; this.species = species; }
    public boolean isHasSpecies() { return species != null && species.getId().equals(getSpeciesId()); }
    public String getSpeciesName() { return isHasSpecies() ? species.getNameCn() : null; }
    public String getScientificName() { return isHasSpecies() ? species.getNameLatin() : null; }
    public Long getId() { return detail.task.id; }
    public String getTaskNo() { return detail.task.taskNo; }
    public String getStatus() { return detail.task.status; }
    public String getStatusLabel() { return StatusDict.label(StatusDict.IDENTIFY_TASK, getStatus()); }
    public String getTaskTypeLabel() { return StatusDict.label(StatusDict.IDENTIFY_TYPE, detail.task.taskType); }
    public String getMediaTypeLabel() { return StatusDict.label(StatusDict.MEDIA, detail.task.mediaType); }
    public Date getRequestTime() { return detail.task.requestTime; }
    public Date getFinishTime() { return detail.task.finishTime; }
    public String getErrorReason() { return detail.task.errorReason; }
    public FileView getFile() { return file; }
    private IdentifyResult result() { return detail.results == null || detail.results.isEmpty() ? null : detail.results.get(0); }
    public boolean isHasResult() { return result() != null; }
    public Long getResultId() { return result() == null ? null : result().id; }
    public Long getSpeciesId() { return result() == null ? null : result().speciesId; }
    public BigDecimal getConfidence() { return result() == null ? null : result().score; }
    public String getSourceLabel() { return StatusDict.label(StatusDict.RESULT_SOURCE, result() == null ? "SIMULATED" : result().resultSource); }
    public boolean isSimulated() { return result() == null ? "SIMULATED".equals(detail.task.callMode) : "SIMULATED".equals(result().resultSource); }
}
