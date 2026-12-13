package com.bjfu.senzhi.aspect;

import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.mapper.OperationLogMapper;
import com.bjfu.senzhi.service.RoleService;
import com.bjfu.senzhi.util.CurrentUser;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;

/**
 * 关键业务操作日志（任务书 5 节"AOP 记录关键业务操作"、8(2) 操作日志）。
 *
 * <p>切点为所有 Service 方法，但<b>只把写操作落库</b>：查询类方法（find/get/list/page/count…）
 * 只在控制台打一行调试日志，不写 {@code operation_log}——否则日志表会被列表查询刷满。</p>
 *
 * <p><b>安全约束</b>：绝不记录方法参数。登录/注册方法带明文口令，打印参数等于把口令写进日志
 * （任务书 8(2) 明确禁止）。日志只记"谁、调了哪个方法、成功与否、耗时、IP"。</p>
 *
 * <p><b>可靠性</b>：写日志失败不能影响业务——所有异常在此吞掉，只打 warn。</p>
 */
@Aspect
@Component
public class OperationLogAspect {

    private static final Logger log = LoggerFactory.getLogger(OperationLogAspect.class);

    /** 写操作方法名前缀：命中才落库 */
    private static final String[] WRITE_PREFIXES = {
            "save", "insert", "update", "delete", "create", "remove", "grant", "revoke",
            "audit", "submit", "approve", "reject", "assign", "accept", "close", "upload",
            "register", "batch", "action", "status", "toggle", "handle", "resubmit",
            "request", "supplement", "answer", "publish", "verify", "bind", "unbind",
            "change", "reset", "lock", "unlock", "restore", "transfer"
    };

    /** 查询方法名前缀：即使被上面命中也不落库（防御性） */
    private static final String[] READ_PREFIXES = {
            "select", "find", "get", "list", "page", "count", "query", "detail", "load",
            "has", "is", "can", "exists", "search", "lookup", "read"
    };

    @Autowired
    //把日志写进log
    private OperationLogMapper operationLogMapper;

    @Autowired
    //把日志写进log
    private RoleService roleService;

    /** 递归保护：取身份时要调 RoleService，避免自己再触发一次切面 */
    private static final ThreadLocal<Boolean> IN_ASPECT = new ThreadLocal<Boolean>();

    @Around("execution(* com.bjfu.senzhi.service..*.*(..))")
    //切点：拦截哪些方法
    public Object logAround(ProceedingJoinPoint pjp) throws Throwable {
        if (Boolean.TRUE.equals(IN_ASPECT.get())) {
            return pjp.proceed();          // 切面内部调用不再重复记录
        }
        String method = pjp.getSignature().getName();
        String target = pjp.getSignature().getDeclaringType().getSimpleName() + "." + method + "()";
        boolean persist = shouldPersist(method);
        long start = System.currentTimeMillis();
        IN_ASPECT.set(Boolean.TRUE);
        try {
            Object result = pjp.proceed();
            if (persist) {
                record(pjp, target, "SUCCESS", null, System.currentTimeMillis() - start);
            } else {
                log.debug("[AOP] {} 成功 耗时={}ms", target, System.currentTimeMillis() - start);
            }
            return result;
        } catch (Throwable e) {
            if (persist) {
                record(pjp, target, "FAIL", safeMessage(e), System.currentTimeMillis() - start);
            } else {
                log.warn("[AOP] {} 失败 原因={}:{}", target, e.getClass().getSimpleName(), e.getMessage());
            }
            throw e;
        } finally {
            IN_ASPECT.remove();
        }
    }

    private boolean shouldPersist(String method) {
        String lower = method.toLowerCase();
        for (String read : READ_PREFIXES) {
            if (lower.startsWith(read)) {
                return false;
            }
        }
        for (String write : WRITE_PREFIXES) {
            if (lower.startsWith(write)) {
                return true;
            }
        }
        return false;
    }

    /** 落库；任何异常都吞掉，保证不影响业务 */
    private void record(ProceedingJoinPoint pjp, String target, String result, String failReason, long cost) {
        try {
            SysUser user = CurrentUser.get();
            Long operatorId = user == null ? null : user.getId();
            String identity = identityOf(user);
            String bizType = pjp.getSignature().getDeclaringType().getSimpleName();
            if (bizType.endsWith("ServiceImpl")) {
                bizType = bizType.substring(0, bizType.length() - "ServiceImpl".length());
            }
            String action = pjp.getSignature().getName();
            // 目标只记方法签名，不记参数（参数可能含口令/隐私）
            String targetDesc = target + " 耗时=" + cost + "ms";
            operationLogMapper.insert(operatorId, identity, truncate(bizType, 30), truncate(action, 40),
                    truncate(targetDesc, 200), result, truncate(failReason, 200), clientIp());
        } catch (RuntimeException e) {
            log.warn("[AOP] 操作日志落库失败（已忽略）：{}", e.getMessage());
        }
    }

    /** 执行身份：优先取最高角色，便于后台按身份筛选 */
    private String identityOf(SysUser user) {
        if (user == null) {
            return "ANONYMOUS";
        }
        try {
            if (roleService != null) {
                if (roleService.hasRole(user.getId(), "SUPER_ADMIN")) return "SUPER_ADMIN";
                if (roleService.hasRole(user.getId(), "ADMIN")) return "ADMIN";
                if (roleService.hasRole(user.getId(), "EXPERT")) return "EXPERT";
                if (roleService.hasRole(user.getId(), "ORG_MANAGER")) return "ORG_MANAGER";
                if (roleService.hasRole(user.getId(), "FIELD_WORKER")) return "FIELD_WORKER";
            }
        } catch (RuntimeException ignored) {
            // 取不到角色不影响日志主流程
        }
        return "USER";
    }

    private String clientIp() {
        try {
            ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs == null) {
                return null;
            }
            HttpServletRequest request = attrs.getRequest();
            String forwarded = request.getHeader("X-Forwarded-For");
            if (forwarded != null && !forwarded.isEmpty()) {
                int comma = forwarded.indexOf(',');
                return truncate(comma > 0 ? forwarded.substring(0, comma).trim() : forwarded.trim(), 45);
            }
            return truncate(request.getRemoteAddr(), 45);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private String safeMessage(Throwable e) {
        String message = e.getMessage();
        if (message == null || message.isEmpty()) {
            return e.getClass().getSimpleName();
        }
        return message;
    }

    private String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() <= max ? value : value.substring(0, max);
    }
}
