package com.bjfu.senzhi.support;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/** 守卫自身的回归：确保真的会拦住演示库，也放行测试库。 */
public class TestDatabaseGuardTest {

    private static final String Q = "?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai";

    @Test
    public void demoDatabaseIsRejected() {
        assertRejects("jdbc:mysql://localhost:3306/senzhi" + Q);
        assertRejects("jdbc:mysql://127.0.0.1:3306/senzhi");
    }

    @Test
    public void testDatabaseIsAllowed() {
        TestDatabaseGuard.requireIsolatedUrl("jdbc:mysql://localhost:3306/senzhi_m5" + Q);
        TestDatabaseGuard.requireIsolatedUrl("jdbc:mysql://localhost:3306/senzhi_m5_attach_20261206");
        TestDatabaseGuard.requireIsolatedUrl("jdbc:mysql://127.0.0.1:13366/senzhi_m5_transfer_prefill_20261203");
    }

    @Test
    public void otherDatabasesAreRejected() {
        assertRejects("jdbc:mysql://localhost:3306/mysql");
        assertRejects("jdbc:mysql://localhost:3306/senzhi_probe2");
    }

    @Test
    public void parsesDatabaseName() {
        assertEquals("senzhi", TestDatabaseGuard.databaseOf("jdbc:mysql://localhost:3306/senzhi" + Q));
        assertEquals("senzhi_m5_x", TestDatabaseGuard.databaseOf("jdbc:mysql://127.0.0.1:13366/senzhi_m5_x"));
        assertNull(TestDatabaseGuard.databaseOf("jdbc:unexpected:test"));
        assertNull(TestDatabaseGuard.databaseOf(null));
    }

    private void assertRejects(String url) {
        try {
            TestDatabaseGuard.requireIsolatedUrl(url);
        } catch (IllegalStateException expected) {
            return;
        }
        throw new AssertionError("应当拒绝连接的地址：" + url);
    }
}
