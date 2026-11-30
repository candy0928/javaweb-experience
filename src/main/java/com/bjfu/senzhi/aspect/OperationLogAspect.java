package com.bjfu.senzhi.aspect;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 【课程知识点示例】Spring AOP：统一记录 Service 方法的调用结果与耗时。
 *
 * <p>任务书 5 节要求「通过 AOP 记录关键业务操作日志」，这是单独计分项。
 * 骨架阶段先写日志（控制台 + 文件），等成员1 建好 operation_log 表后，
 * 把 log.info 换成写库即可，切点不用动。</p>
 *
 * <p><b>安全约束</b>：切面里<b>绝不打印方法参数</b>——登录方法带明文密码，
 * 打印参数等于把口令写进日志（任务书 8(2) 明确禁止）。</p>
 */
@Aspect
@Component
public class OperationLogAspect {

    private static final Logger log = LoggerFactory.getLogger(OperationLogAspect.class);

    @Around("execution(* com.bjfu.senzhi.service..*.*(..))")
    public Object logAround(ProceedingJoinPoint pjp) throws Throwable {
        String target = pjp.getSignature().getDeclaringType().getSimpleName()
                + "." + pjp.getSignature().getName() + "()";
        long start = System.currentTimeMillis();
        try {
            Object result = pjp.proceed();
            log.info("[AOP] {} 成功 耗时={}ms", target, System.currentTimeMillis() - start);
            return result;
        } catch (Throwable e) {
            // 只记录异常类型与消息，不带堆栈里的敏感参数
            log.warn("[AOP] {} 失败 耗时={}ms 原因={}:{}", target,
                    System.currentTimeMillis() - start, e.getClass().getSimpleName(), e.getMessage());
            throw e;
        }
    }
}
