package com.bjfu.senzhi.service.audio;

import com.bjfu.senzhi.dto.PageQuery;
import com.bjfu.senzhi.entity.Species;
import com.bjfu.senzhi.entity.identify.FileInfo;
import com.bjfu.senzhi.service.SpeciesService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/** 按已知录音的文件指纹复现模拟结果，不分析声音内容，不依赖文件名或固定物种ID。 */
@Service
public class SoundDemoSpecies {
    private final SpeciesService species;
    private final JsonNode samples;
    @Autowired public SoundDemoSpecies(SpeciesService species) throws IOException {
        this.species = species;
        try (InputStream input = getClass().getResourceAsStream("/audio/demo-samples.json")) {
            if (input == null) throw new IOException("Missing sound demo manifest");
            samples = new ObjectMapper().readTree(input);
        }
    }
    public Species match(FileInfo file) {
        if (file == null || !"AUDIO".equals(file.getMediaType()) || file.getSha256() == null) return null;
        for (JsonNode row : samples) {
            if (!row.path("sha256").asText().equalsIgnoreCase(file.getSha256())) continue;
            String latin = row.path("scientific_name").asText();
            if (latin.isEmpty()) return null;
            try {
                Species found = null;
                // 只通过正式物种 Service 查当前环境ID，关键词命中后再核对完整学名。
                for (Species candidate : species.page(latin, "ANIMAL", null, new PageQuery(1, 100)).getList()) {
                    if (!latin.equals(candidate.getNameLatin())) continue;
                    if (found != null) return null;
                    found = candidate;
                }
                Species current = found == null ? null : valid(found.getId());
                return current != null && latin.equals(current.getNameLatin()) ? current : null;
            } catch (RuntimeException unavailable) { return null; }
        }
        return null;
    }
    public boolean isFailureSample(FileInfo file) {
        if (file == null || !"AUDIO".equals(file.getMediaType()) || file.getSha256() == null) return false;
        // 只有清单内专用合成测试音会触发失败，不按文件名判断，也不接受前端指定状态。
        for (JsonNode row : samples) {
            if ("FAILED".equals(row.path("outcome").asText()) && row.path("sha256").asText().equalsIgnoreCase(file.getSha256())) return true;
        }
        return false;
    }
    public Species valid(Long id) {
        if (id == null) return null;
        try {
            Species current = species.detail(id);
            return current != null && id.equals(current.getId()) && "ANIMAL".equals(current.getCategory())
                    && "APPROVED".equals(current.getAuditStatus())
                    && (current.getDeleted() == null || current.getDeleted() == 0) ? current : null;
        } catch (RuntimeException unavailable) { return null; }
    }
}
