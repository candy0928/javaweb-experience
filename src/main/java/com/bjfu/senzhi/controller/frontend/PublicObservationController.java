package com.bjfu.senzhi.controller.frontend;

import com.bjfu.senzhi.mapper.PublicObservationMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;

import java.util.List;
import java.util.Map;

/**
 * 公开观察列表（任务书 3(3)）：游客可看经审核且选择公开的观察记录。
 *
 * <p>隐私边界：只返回 status=APPROVED 且 public_scope=PUBLIC 的记录；
 * 精确经纬度不下发，只展示生境、日期与记录人姓名。</p>
 */
@Controller
public class PublicObservationController {

    @Autowired
    private PublicObservationMapper publicObservationMapper;

    @Autowired
    private com.bjfu.senzhi.service.identify.LocalImageStorage storage;

    @GetMapping("/observations")
    public String observations(@RequestParam(value = "speciesId", required = false) Long speciesId,
                               Model model) {
        List<Map<String, Object>> rows = publicObservationMapper.selectPublic(speciesId, 60);
        model.addAttribute("publicTitle", speciesId == null ? "观察记录" : "物种观察记录");
        model.addAttribute("publicActive", "observations");
        model.addAttribute("observations", rows);
        model.addAttribute("speciesId", speciesId);
        if (speciesId != null) {
            Map<String, Object> focus = publicObservationMapper.selectSpeciesBrief(speciesId);
            model.addAttribute("focusSpecies", focus);
        }
        // 每条观察绑定到的样本媒体（图片/音频），没有绑定则为空
        for (Map<String, Object> row : rows) {
            Object id = row.get("id");
            if (id instanceof Number) {
                row.put("media", publicObservationMapper.selectMedia(((Number) id).longValue()));
            }
        }
        return "frontend/observation_page";
    }

    /** 公开观察的样本媒体：只允许读取已绑定到该公开观察的文件 */
    @GetMapping("/observations/{observationId}/media/{sampleId}")
    public void media(@PathVariable("observationId") Long observationId,
                      @PathVariable("sampleId") Long sampleId,
                      HttpServletResponse response) throws IOException {
        Map<String, Object> file = publicObservationMapper.selectPublicMediaFile(observationId, sampleId);
        if (file == null) {
            throw new com.bjfu.senzhi.exception.BizException(404, "附件不存在或不可访问");
        }
        Object fileIdObj = file.get("fileId");
        com.bjfu.senzhi.entity.identify.FileInfo info = publicObservationMapper.selectFile(((Number) fileIdObj).longValue());
        if (info == null) {
            throw new com.bjfu.senzhi.exception.BizException(404, "附件不存在或不可访问");
        }
        String type = info.getFileType();
        if (!Arrays.asList("image/jpeg", "image/png", "audio/mpeg", "audio/wav").contains(type)) {
            throw new com.bjfu.senzhi.exception.BizException(415, "附件格式不受支持");
        }
        try (InputStream in = new java.io.FileInputStream(storage.ownedPath(info).toFile())) {
            response.setContentType(type);
            response.setHeader("Cache-Control", "no-store");
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) >= 0) {
                response.getOutputStream().write(buffer, 0, read);
            }
        } catch (java.io.IOException | java.nio.file.InvalidPathException ex) {
            throw new com.bjfu.senzhi.exception.BizException(404, "附件暂不可读取");
        }
    }
}
