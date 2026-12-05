package com.bjfu.senzhi.service;

import com.bjfu.senzhi.entity.ExpertQuestion;
import com.bjfu.senzhi.entity.SysUser;
import com.bjfu.senzhi.mapper.ExpertQuestionMapper;
import com.bjfu.senzhi.service.impl.QuestionAccessPolicy;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * QUESTION 附件只读授权的对象级判定。
 * 只验证策略本身：不连库、不读 file_relation / file_info。
 */
public class QuestionAccessPolicyTest {

    private QuestionAccessPolicy policy;
    private ExpertQuestion question;
    private boolean userExists = true;
    private String userStatus = "ENABLED";
    private boolean validExpert;
    private boolean canDispatch;
    private boolean canClose;

    private interface Call { Object run(String name, Object[] args); }

    @SuppressWarnings("unchecked")
    private <T> T stub(Class<T> type, Call call) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class[]{type},
                (p, m, a) -> call.run(m.getName(), a));
    }

    private void set(String name, Object value) throws Exception {
        Field f = QuestionAccessPolicy.class.getDeclaredField(name);
        f.setAccessible(true);
        f.set(policy, value);
    }

    @Before
    public void setup() throws Exception {
        policy = new QuestionAccessPolicy();
        question = new ExpertQuestion();
        question.setId(1L);
        question.setAskerId(8L);
        question.setExpertId(9L);
        question.setStatus("IN_PROGRESS");
        question.setDeleted(0);
        set("questions", stub(ExpertQuestionMapper.class,
                (n, a) -> n.equals("find") ? question : 0));
        set("expertQuestions", stub(ExpertQuestionService.class, (n, a) -> {
            if (n.equals("validExpert")) return validExpert;
            if (n.equals("canDispatch")) return canDispatch;
            if (n.equals("canClose")) return canClose;
            return null;
        }));
        set("users", stub(UserService.class, (n, a) -> {
            if (!userExists) return null;
            SysUser u = new SysUser();
            u.setId((Long) a[0]);
            u.setStatus(userStatus);
            return u;
        }));
    }

    private boolean read(Long actor) {
        return policy.canRead(actor, "QUESTION", 1L);
    }

    // ---------- 提问人 ----------

    @Test
    public void askerCanReadOpenQuestion() {
        question.setStatus("IN_PROGRESS");
        assertTrue(read(8L));
    }

    @Test
    public void askerCanReadClosedQuestion() {
        question.setStatus("CLOSED");
        assertTrue(read(8L));
    }

    @Test
    public void askerWithoutAnyExpertOrAdminPermissionStillReads() {
        validExpert = false;
        canDispatch = false;
        canClose = false;
        assertTrue(read(8L));
    }

    // ---------- 当前受理专家 ----------

    @Test
    public void currentValidExpertCanRead() {
        question.setStatus("IN_PROGRESS");
        validExpert = true;
        assertTrue(read(9L));
    }

    @Test
    public void currentValidExpertCanReadClosedQuestion() {
        question.setStatus("CLOSED");
        validExpert = true;
        assertTrue(read(9L));
    }

    @Test
    public void revokedAssigneeCannotRead() {
        validExpert = false;
        assertFalse(read(9L));
    }

    @Test
    public void assigneeWhoIsNotValidExpertCannotReadEvenIfExpertRolePresent() {
        validExpert = false;
        canDispatch = false;
        canClose = false;
        assertFalse(read(9L));
    }

    // ---------- 历史受理专家 / 无关用户 ----------

    @Test
    public void formerAssigneeCannotReadAfterReassign() {
        question.setExpertId(99L); // 已改派
        validExpert = true;
        assertFalse(read(9L));
    }

    @Test
    public void formerAssigneeCannotReadAfterRejectClearedOwner() {
        question.setExpertId(null); // 拒收后置空
        validExpert = true;
        assertFalse(read(9L));
    }

    @Test
    public void unrelatedValidExpertCannotRead() {
        validExpert = true;
        assertFalse(read(10L));
    }

    @Test
    public void unrelatedPlainUserCannotRead() {
        assertFalse(read(11L));
    }

    // ---------- 管理员 ----------

    @Test
    public void dispatcherAdministratorCanRead() {
        canDispatch = true;
        assertTrue(read(20L));
    }

    @Test
    public void closerAdministratorCanRead() {
        canClose = true;
        assertTrue(read(21L));
    }

    @Test
    public void administratorWithoutEitherFunctionalPermissionCannotRead() {
        canDispatch = false;
        canClose = false;
        assertFalse(read(22L));
    }

    // ---------- 无效输入与失败即拒 ----------

    @Test
    public void disabledActorCannotRead() {
        userStatus = "DISABLED";
        assertFalse(read(8L));
    }

    @Test
    public void unknownActorCannotRead() {
        userExists = false;
        assertFalse(read(8L));
    }

    @Test
    public void missingOrDeletedQuestionIsDenied() throws Exception {
        set("questions", stub(ExpertQuestionMapper.class, (n, a) -> null));
        assertFalse(read(8L));
    }

    @Test
    public void nullOrNonPositiveArgumentsAreDenied() {
        assertFalse(policy.canRead(null, "QUESTION", 1L));
        assertFalse(policy.canRead(0L, "QUESTION", 1L));
        assertFalse(policy.canRead(-1L, "QUESTION", 1L));
        assertFalse(policy.canRead(8L, "QUESTION", null));
        assertFalse(policy.canRead(8L, "QUESTION", 0L));
        assertFalse(policy.canRead(8L, "QUESTION", -5L));
    }

    @Test
    public void onlyQuestionTypeIsSupported() {
        assertTrue(policy.supports("QUESTION"));
        assertFalse(policy.supports("EXPERT_PROOF"));
        assertFalse(policy.supports("OBSERVATION"));
        assertFalse(policy.supports(null));
        assertFalse(policy.canRead(8L, "EXPERT_PROOF", 1L));
    }
}
