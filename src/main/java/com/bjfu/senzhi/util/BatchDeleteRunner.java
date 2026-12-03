package com.bjfu.senzhi.util;

import com.bjfu.senzhi.dto.DeleteResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collections;
import java.util.List;

/**
 * 批量删除执行器：把"逐条删除"的零散实现收敛成统一行为。
 *
 * <p>各模块只需要实现 {@link Deleter#deleteOne(Long)}：</p>
 * <ul>
 *   <li>成功：返回 null</li>
 *   <li>失败：返回中文原因（如"已发布的帖子不能删除"）</li>
 * </ul>
 *
 * <p>执行器负责：跳过空 ID、单条异常不影响其他条、汇总成功/失败数量。
 * <b>事务由调用方在 Service 方法上加 {@code @Transactional}</b>，
 * 需要"部分成功可提交"时不要抛异常，直接把失败原因返回即可。</p>
 */
public final class BatchDeleteRunner {

    private static final Logger log = LoggerFactory.getLogger(BatchDeleteRunner.class);

    /** 单条删除：返回 null 表示成功，返回字符串表示失败原因 */
    public interface Deleter {
        String deleteOne(Long id);
    }

    private BatchDeleteRunner() {
    }

    public static DeleteResult run(List<Long> ids, Deleter deleter) {
        DeleteResult result = DeleteResult.empty();
        if (ids == null || ids.isEmpty() || deleter == null) {
            return result;
        }
        for (Long id : ids) {
            if (id == null) {
                continue;
            }
            try {
                String reason = deleter.deleteOne(id);
                if (reason == null) {
                    result.ok();
                } else {
                    result.fail(id, reason);
                }
            } catch (RuntimeException e) {
                // 单条失败不能影响整批；原因写清楚便于前端展示
                log.warn("批量删除单条失败 id={} : {}", id, e.getMessage());
                result.fail(id, e.getMessage() == null ? "删除失败" : e.getMessage());
            }
        }
        return result;
    }

    public static DeleteResult run(Long[] ids, Deleter deleter) {
        if (ids == null) {
            return run(Collections.<Long>emptyList(), deleter);
        }
        return run(java.util.Arrays.asList(ids), deleter);
    }
}
