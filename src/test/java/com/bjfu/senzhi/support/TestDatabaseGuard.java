package com.bjfu.senzhi.support;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 测试库守卫：阻止测试/脚本误连演示库 {@code senzhi}。
 *
 * <p>背景：2026-12-06 14:35 有人对演示库执行批量 DELETE，导致演示数据被清空。
 * 根因是测试或脚本加载了默认 {@code jdbc.properties}（指向 {@code senzhi}），
 * 又没有覆盖目标库。本类把「测试只能连 senzhi_m5 前缀库」变成代码约束。</p>
 *
 * <p>用法（任何会真实连库的测试，在拿到 DataSource 后立刻调用）：</p>
 * <pre>
 *   TestDatabaseGuard.requireIsolated(dataSource);
 * </pre>
 *
 * <p>也可以只校验 URL（还没建连接时）：</p>
 * <pre>
 *   TestDatabaseGuard.requireIsolatedUrl(jdbcUrl);
 * </pre>
 */
public final class TestDatabaseGuard {

    /** 允许的测试库前缀 */
    public static final String ALLOWED_PREFIX = "senzhi_m5";

    /** 演示库名（禁止测试连接） */
    public static final String DEMO_DATABASE = "senzhi";

    private static final Pattern URL_DB = Pattern.compile("^jdbc:mysql://[^/]+/([^?;/]+)");

    private TestDatabaseGuard() {
    }

    /** 从 JDBC URL 解析库名；解析不出返回 null */
    public static String databaseOf(String jdbcUrl) {
        if (jdbcUrl == null) {
            return null;
        }
        Matcher m = URL_DB.matcher(jdbcUrl.trim());
        return m.find() ? m.group(1) : null;
    }

    /** 只校验 URL：演示库或非 senzhi_m5 前缀一律拒绝 */
    public static void requireIsolatedUrl(String jdbcUrl) {
        String db = databaseOf(jdbcUrl);
        if (db == null) {
            throw new IllegalStateException("测试库守卫：无法从 JDBC URL 解析库名，拒绝执行：" + jdbcUrl);
        }
        requireIsolatedDatabaseName(db);
    }

    /** 校验实际连接的库（以服务器返回的 DATABASE() 为准，防止 URL 与真实目标不一致） */
    public static void requireIsolated(DataSource dataSource) {
        if (dataSource == null) {
            throw new IllegalStateException("测试库守卫：DataSource 为空");
        }
        try (Connection connection = dataSource.getConnection()) {
            String db = currentDatabase(connection);
            requireIsolatedDatabaseName(db);
        } catch (SQLException failure) {
            throw new IllegalStateException("测试库守卫：无法确认目标库，拒绝继续执行测试", failure);
        }
    }

    public static String currentDatabase(Connection connection) throws SQLException {
        try (java.sql.Statement statement = connection.createStatement();
             java.sql.ResultSet rows = statement.executeQuery("SELECT DATABASE()")) {
            return rows.next() ? rows.getString(1) : null;
        }
    }

    private static void requireIsolatedDatabaseName(String db) {
        if (db == null || db.isEmpty()) {
            throw new IllegalStateException("测试库守卫：连接未选择数据库，拒绝执行");
        }
        if (DEMO_DATABASE.equalsIgnoreCase(db)) {
            throw new IllegalStateException(
                    "测试库守卫：拒绝连接演示库 " + db + "。请建立以 " + ALLOWED_PREFIX
                            + " 开头的测试库，并用独立配置覆盖 jdbc.url。");
        }
        if (!db.toLowerCase(java.util.Locale.ROOT).startsWith(ALLOWED_PREFIX)) {
            throw new IllegalStateException(
                    "测试库守卫：测试库名必须以 " + ALLOWED_PREFIX + " 开头，当前为 " + db);
        }
    }
}
