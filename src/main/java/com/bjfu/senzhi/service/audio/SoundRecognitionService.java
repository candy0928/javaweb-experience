package com.bjfu.senzhi.service.audio;

import com.bjfu.senzhi.dto.audio.SoundTaskView;
import com.bjfu.senzhi.dto.identify.FileView;
import com.bjfu.senzhi.dto.identify.IdentifyTaskDetail;
import com.bjfu.senzhi.entity.identify.FileInfo;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.service.IdentifyTaskService;
import com.bjfu.senzhi.service.RoleService;
import com.bjfu.senzhi.service.identify.AudioUploadValidator;
import com.bjfu.senzhi.service.identify.IdentifyFileService;
import com.bjfu.senzhi.util.CurrentUser;
import java.math.BigDecimal;
import java.util.Arrays;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/** 成员3只编排Service，所有文件/任务/结果持久化均由成员2负责。 */
@Service
public class SoundRecognitionService {
    private static final Logger log = LoggerFactory.getLogger(SoundRecognitionService.class);
    // 固定的模拟分数，用来走通保存和展示流程，不是对音频运行模型算出的概率。
    private static final BigDecimal SIMULATED_CONFIDENCE = new BigDecimal("0.8500");
    private final IdentifyTaskService tasks;
    private final IdentifyFileService files;
    private final RoleService roles;
    @Autowired(required = false) private SoundDemoSpecies demo;
    @Autowired
    public SoundRecognitionService(IdentifyTaskService tasks, IdentifyFileService files, RoleService roles) {
        this.tasks = tasks; this.files = files; this.roles = roles;
    }
    public Long requireActor() {
        Long actor = CurrentUser.id();
        if (actor == null || actor < 1) throw new BizException(401, "请先登录");
        if (!roles.hasFunc(actor, "IDENTIFY")) throw new BizException(403, "没有声音辨识权限");
        return actor;
    }
    public FileView audioFile(Long fileId) {
        Long actor = requireActor();
        if (fileId == null || fileId < 1) throw new BizException(422, "请先上传音频");
        FileInfo file = files.metadataMine(actor, fileId);
        if (!"AUDIO".equals(file.getMediaType()) || !Arrays.asList("audio/mpeg", "audio/wav").contains(file.getFileType()))
            throw new BizException(415, "请选择本人上传的 MP3 或 WAV 音频");
        if (file.getFileSize() == null || file.getFileSize() <= 0) throw new BizException(422, "音频文件为空");
        if (file.getFileSize() > AudioUploadValidator.MAX_BYTES) throw new BizException(413, AudioUploadValidator.SIZE_MESSAGE);
        return new FileView(file);
    }
    // 故意不包裹外层事务：创建、处理及失败状态由成员2的事务入口分别保存。
    public Long createAndRecognize(Long fileId) {
        audioFile(fileId);
        Long id = tasks.createTask("SOUND_ID", "AUDIO", fileId);
        try {
            tasks.markProcessing(id);
            FileInfo metadata = files.metadataMine(requireActor(), fileId);
            if (demo != null && demo.isFailureSample(metadata)) throw new BizException(502, "模拟识别服务返回失败");
            // 只有已知录音指纹和正式物种同时核验通过才关联物种，其他录音仍待鉴定。
            com.bjfu.senzhi.entity.Species matched = demo == null ? null : demo.match(metadata);
            tasks.saveResult(id, matched == null ? null : matched.getId(), SIMULATED_CONFIDENCE, "SIMULATED");
        } catch (RuntimeException failure) {
            log.warn("声音模拟处理未完成 taskId={}", id);
            try { tasks.markFailed(id); }
            catch (RuntimeException stateFailure) { log.warn("声音任务状态需核对 taskId={}", id); }
        }
        return id;
    }
    public SoundTaskView detail(Long id) {
        requireActor();
        IdentifyTaskDetail detail = tasks.detailMine(id);
        if (!"SOUND_ID".equals(detail.task.taskType) || !"AUDIO".equals(detail.task.mediaType))
            throw new BizException(404, "声音任务不存在或无权访问");
        Long speciesId = detail.results == null || detail.results.isEmpty() ? null : detail.results.get(0).speciesId;
        return new SoundTaskView(detail, audioFile(detail.task.fileId), demo == null ? null : demo.valid(speciesId));
    }
    public boolean canSaveObservation(SoundTaskView task) {
        requireActor();
        // 观察模块要求识别转存先确认有效物种；时间、地点等由用户在观察表单填写。
        return "SUCCESS".equals(task.getStatus()) && task.isHasResult() && task.isHasSpecies();
    }
    public boolean canAskExpert(SoundTaskView task) {
        Long actor = requireActor();
        // 未鉴定录音同样可以交给专家，提问模块还会再次验证来源和附件归属。
        return "SUCCESS".equals(task.getStatus()) && task.isHasResult() && roles.hasFunc(actor, "ASK");
    }
}
