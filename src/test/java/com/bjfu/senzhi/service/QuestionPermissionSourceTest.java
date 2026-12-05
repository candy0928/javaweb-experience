package com.bjfu.senzhi.service;

import com.bjfu.senzhi.mapper.ExpertQuestionMapper;
import com.bjfu.senzhi.service.impl.ExpertQuestionServiceImpl;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 管理员与受理专家口径的“唯一来源”验证：真实 ExpertQuestionServiceImpl 的判定。
 * 附件授权策略只调用这三个方法，因此这里锁定组合条件，防止策略侧另写一份。
 */
public class QuestionPermissionSourceTest {

    private ExpertQuestionServiceImpl service;
    private Set<String> roles = Collections.emptySet();
    private Set<String> funcs = Collections.emptySet();
    private int approvedCount;

    private interface Call { Object run(String name, Object[] args); }

    @SuppressWarnings("unchecked")
    private <T> T stub(Class<T> type, Call call) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class[]{type},
                (p, m, a) -> call.run(m.getName(), a));
    }

    private void set(Object target, String name, Object value) throws Exception {
        Field f = target.getClass().getDeclaredField(name);
        f.setAccessible(true);
        f.set(target, value);
    }

    @Before
    public void setup() throws Exception {
        service = new ExpertQuestionServiceImpl();
        set(service, "roles", stub(RoleService.class, (n, a) -> {
            if (n.equals("hasRole")) return roles.contains(a[1]);
            if (n.equals("hasAnyRole")) {
                for (Object code : (Object[]) a[1]) {
                    if (roles.contains(String.valueOf(code))) return true;
                }
                return false;
            }
            if (n.equals("hasFunc") || n.equals("hasFuncForUpdate")) return funcs.contains(a[1]);
            return null;
        }));
        set(service, "mapper", stub(ExpertQuestionMapper.class,
                (n, a) -> n.equals("approved") ? approvedCount : null));
    }

    private void grant(String role, String... func) {
        roles = new HashSet<>(Collections.singletonList(role));
        funcs = new HashSet<>(Arrays.asList(func));
    }

    // ---------- canDispatch(Long) ----------

    @Test
    public void dispatchRequiresAdminRoleAndDispatchPermission() {
        grant("ADMIN", "EXPERT_DISPATCH");
        assertTrue(service.canDispatch(20L));
        grant("SUPER_ADMIN", "EXPERT_DISPATCH");
        assertTrue(service.canDispatch(20L));
    }

    @Test
    public void dispatchDeniedWithoutAdminRole() {
        grant("USER", "EXPERT_DISPATCH");
        assertFalse(service.canDispatch(20L));
        grant("EXPERT", "EXPERT_DISPATCH");
        assertFalse(service.canDispatch(20L));
    }

    @Test
    public void dispatchDeniedWithoutFunctionalPermission() {
        grant("ADMIN", "EXPERT_CLOSE");
        assertFalse(service.canDispatch(20L));
        grant("ADMIN");
        assertFalse(service.canDispatch(20L));
    }

    @Test
    public void dispatchDeniedForNullActor() {
        grant("ADMIN", "EXPERT_DISPATCH");
        assertFalse(service.canDispatch(null));
    }

    // ---------- canClose(Long) ----------

    @Test
    public void closeRequiresAdminRoleAndClosePermission() {
        grant("ADMIN", "EXPERT_CLOSE");
        assertTrue(service.canClose(21L));
        grant("SUPER_ADMIN", "EXPERT_CLOSE");
        assertTrue(service.canClose(21L));
    }

    @Test
    public void closeDeniedForDispatcherWithoutClosePermission() {
        grant("ADMIN", "EXPERT_DISPATCH");
        assertFalse(service.canClose(21L));
    }

    @Test
    public void closeDeniedWithoutAdminRoleOrForNull() {
        grant("USER", "EXPERT_CLOSE");
        assertFalse(service.canClose(21L));
        assertFalse(service.canClose(null));
    }

    // ---------- validExpert(Long) ----------

    @Test
    public void validExpertRequiresRolePermissionAndApprovedProfile() {
        grant("EXPERT", "EXPERT_REPLY");
        approvedCount = 1;
        assertTrue(service.validExpert(9L));
    }

    @Test
    public void validExpertDeniedWithoutExpertRole() {
        grant("USER", "EXPERT_REPLY");
        approvedCount = 1;
        assertFalse(service.validExpert(9L));
    }

    @Test
    public void validExpertDeniedWithoutReplyPermission() {
        grant("EXPERT");
        approvedCount = 1;
        assertFalse(service.validExpert(9L));
    }

    @Test
    public void validExpertDeniedWhenCertificationNotApproved() {
        grant("EXPERT", "EXPERT_REPLY");
        approvedCount = 0;
        assertFalse(service.validExpert(9L));
    }

    @Test
    public void validExpertDeniedForNullActor() {
        grant("EXPERT", "EXPERT_REPLY");
        approvedCount = 1;
        assertFalse(service.validExpert(null));
    }
}
