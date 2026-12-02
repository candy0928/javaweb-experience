package com.bjfu.senzhi.dto.identify;
import com.bjfu.senzhi.entity.identify.*;
import java.util.List;
public class IdentifyTaskDetail {
    public final IdentifyTask task;
    public final List<IdentifyResult> results;
    public IdentifyTaskDetail(IdentifyTask task, List<IdentifyResult> results) { this.task=task; this.results=results; }
}
