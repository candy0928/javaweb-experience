package com.bjfu.senzhi.service;

import com.bjfu.senzhi.entity.ExpertQuestion;
import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.exception.BizException;
import com.bjfu.senzhi.mapper.ExpertQuestionMapper;
import com.bjfu.senzhi.service.impl.ExpertQuestionServiceImpl;
import org.junit.*;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import javax.servlet.http.HttpServletRequest;
import java.lang.reflect.*;
import static org.junit.Assert.*;

/** P1 regression: expert read requires live EXPERT role, EXPERT_REPLY and APPROVED, plus expert_id match. */
public class ExpertQuestionExpertReadPermissionTest {
    private ExpertQuestionServiceImpl service;
    private ExpertQuestion question;
    private boolean expertRole, replyFunc, adminRole, dispatchFunc, closeFunc;
    private int approved;
    private int denials;

    private Object proxy(Class<?> type, InvocationHandler handler) {
        return Proxy.newProxyInstance(getClass().getClassLoader(), new Class[]{type}, handler);
    }
    private void field(String name, Object value) throws Exception {
        Field f = service.getClass().getDeclaredField(name); f.setAccessible(true); f.set(service, value);
    }
    private void login(long id) {
        SysUser user = new SysUser(); user.setId(id); user.setStatus("ENABLED");
        HttpServletRequest request = (HttpServletRequest) proxy(HttpServletRequest.class,
                (p, m, a) -> m.getName().equals("getAttribute") ? user : null);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }
    @Before public void setup() throws Exception {
        service = new ExpertQuestionServiceImpl();
        question = new ExpertQuestion(); question.setId(7L); question.setAskerId(3L);
        question.setExpertId(4L); question.setStatus("IN_PROGRESS"); question.setTitle("权限测试");
        field("mapper", proxy(ExpertQuestionMapper.class, (p, m, a) -> {
            switch (m.getName()) {
                case "find": return question;
                case "approved": return approved;
                case "replies": case "supplements": throw new AssertionError("must not read replies/supplements when denied");
                default: throw new AssertionError(m.getName());
            }
        }));
        field("roles", proxy(RoleService.class, (p, m, a) -> {
            switch (m.getName()) {
                case "hasRole": return "EXPERT".equals(a[1]) ? expertRole : false;
                case "hasAnyRole": return adminRole;
                case "hasFunc":
                    String code = (String) a[1];
                    if ("EXPERT_REPLY".equals(code)) return replyFunc;
                    if ("EXPERT_DISPATCH".equals(code)) return dispatchFunc;
                    if ("EXPERT_CLOSE".equals(code)) return closeFunc;
                    return false;
                default: return false;
            }
        }));
    }
    @After public void close() { RequestContextHolder.resetRequestAttributes(); }

    private void denied(int code, Runnable action) {
        try { action.run(); fail("expected BizException " + code); }
        catch (BizException e) { assertEquals(code, e.getCode()); }
    }
    private void approve() { expertRole = true; replyFunc = true; approved = 1; }
    private void revokedLike() { approve(); approved = 0; }

    @Test public void approvedExpertReadsAssignedQuestion() {
        approve(); login(4L); assertNotNull(service.detail(7L));
    }
    @Test public void revokedExpertIsDenied() {
        revokedLike(); login(4L); denied(403, () -> service.detail(7L));
    }
    @Test public void rejectedExpertIsDenied() {
        revokedLike(); login(4L); denied(403, () -> service.detail(7L));
    }
    @Test public void expertWithoutRoleIsDenied() {
        approve(); expertRole = false; login(4L); denied(403, () -> service.detail(7L));
    }
    @Test public void expertWithoutReplyFunctionIsDenied() {
        approve(); replyFunc = false; login(4L); denied(403, () -> service.detail(7L));
    }
    @Test public void revokedExpertCannotReadReplies() {
        revokedLike(); login(4L); denied(403, () -> service.replies(7L));
    }
    @Test public void revokedExpertCannotReadSupplements() {
        revokedLike(); login(4L); denied(403, () -> service.supplements(7L));
    }
    @Test public void askerStillReadsOwnQuestion() {
        revokedLike(); login(3L); assertNotNull(service.detail(7L));
    }
    @Test public void adminWithDispatchStillReads() {
        revokedLike(); adminRole = true; dispatchFunc = true; login(2L); assertNotNull(service.detail(7L));
    }
}
