package com.bjfu.senzhi.service.audio;

import com.bjfu.senzhi.dto.DeleteResult;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.identify.AudioListMapper;
import com.bjfu.senzhi.util.BatchDeleteRunner;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.function.BiFunction;

@Service
public class AudioListService {
    private static final Logger log = LoggerFactory.getLogger(AudioListService.class);
    private final SoundRecognitionService sound;
    private final AudioListMapper mapper;

    public AudioListService(SoundRecognitionService sound, AudioListMapper mapper) {
        this.sound = sound;
        this.mapper = mapper;
    }

    public DeleteResult removeTasks(List<Long> ids) {
        return remove(ids, mapper::removeTask);
    }

    public DeleteResult removeFiles(List<Long> ids) {
        return remove(ids, mapper::removeFile);
    }

    // 单条 INSERT ... SELECT 同时验证归属并写入删除标记。
    private DeleteResult remove(List<Long> ids, BiFunction<Long, Long, Integer> markRemoved) {
        Long owner = sound.requireActor();
        if (ids == null || ids.isEmpty() || ids.size() > 100 || ids.contains(null)) {
            throw new BizException(422, "请选择1至100条记录");
        }
        return BatchDeleteRunner.run(ids, id -> {
            if (id < 1) return "记录编号无效";
            try {
                if (markRemoved.apply(owner, id) > 0) return null;
                return "记录不存在、已删除或无权删除";
            } catch (RuntimeException e) {
                log.warn("知音列表删除失败，记录编号={}", id, e);
                return "删除失败，请稍后重试";
            }
        });
    }
}
