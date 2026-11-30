package com.bjfu.senzhi.servlet;

import com.bjfu.senzhi.util.PasswordUtil;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.Properties;

/**
 * 【课程知识点示例】独立 Servlet + 纯 JDBC（不经过 Spring、不用 MyBatis）。
 *
 * <p>为什么要保留它：任务书 5 节明确要求「编写可运行的 Servlet 示例处理表单」
 * 与「完成独立的基础练习，如个人观察记录查询与新增，使用 PreparedStatement 并正确释放资源」。
 * 这两条是单独计分的知识点，不能只靠 SSM 覆盖，所以留一个不依赖框架的示例：
 * <ul>
 *   <li>Servlet：直接继承 HttpServlet，在 web.xml 里注册（不是 @Controller）；</li>
 *   <li>JDBC：DriverManager 取连接、PreparedStatement 防注入、try-with-resources 释放资源；</li>
 *   <li>表单：GET 显示页面、POST 提交写库（GET 只读、POST 写入）。</li>
 * </ul>
 * 访问：GET /senzhi/legacy/register</p>
 *
 * <p><b>注意</b>：这是教学示例，正式注册功能由成员1 用 SSM 实现，两者不要混用。</p>
 */
public class RegisterServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private String driver;
    private String url;
    private String username;
    private String password;

    @Override
    public void init() throws ServletException {
        Properties props = loadJdbcProperties();
        this.driver = props.getProperty("jdbc.driver");
        this.url = props.getProperty("jdbc.url");
        this.username = props.getProperty("jdbc.username");
        this.password = props.getProperty("jdbc.password");
        try {
            Class.forName(this.driver);
        } catch (ClassNotFoundException e) {
            throw new ServletException("找不到 JDBC 驱动：" + this.driver, e);
        }
    }

    /**
     * 读取 classpath 下的 jdbc.properties，再用 jdbc.properties.local 覆盖。
     * 与 Spring 的 property-placeholder 保持同一套覆盖规则（本机口令不进仓库）。
     */
    private Properties loadJdbcProperties() throws ServletException {
        Properties props = new Properties();
        load(props, "jdbc.properties");
        load(props, "jdbc.properties.local");
        return props;
    }

    private void load(Properties props, String name) throws ServletException {
        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        try (InputStream in = cl.getResourceAsStream(name)) {
            if (in != null) {
                props.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            }
        } catch (IOException e) {
            throw new ServletException("读取配置失败：" + name, e);
        }
    }

    /** 显示表单 */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.getRequestDispatcher("/WEB-INF/views/legacy/register.jsp").forward(request, response);
    }

    /** 提交表单：纯 JDBC 写入，演示 PreparedStatement + 资源释放 */
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String account = trim(request.getParameter("account"));
        String realName = trim(request.getParameter("realName"));
        String rawPassword = request.getParameter("password");

        // 1. 服务端参数校验（不能只靠前端 required）
        if (account == null || account.length() < 4 || account.length() > 50) {
            forwardWithMessage(request, response, "账号长度必须 4~50 位", account, realName);
            return;
        }
        if (rawPassword == null || rawPassword.length() < 6) {
            forwardWithMessage(request, response, "密码至少 6 位", account, realName);
            return;
        }
        if (realName == null || realName.isEmpty()) {
            forwardWithMessage(request, response, "请填写姓名", account, realName);
            return;
        }

        String sql = "INSERT INTO sys_user (account, password_hash, real_name, status) "
                + "VALUES (?, ?, ?, 'ENABLED')";

        // 2. try-with-resources：Connection / PreparedStatement 一定会关闭（任务书要求的“正确释放资源”）
        try (Connection conn = DriverManager.getConnection(url, username, password);
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, account);
            ps.setString(2, PasswordUtil.encode(rawPassword));
            ps.setString(3, realName);
            int rows = ps.executeUpdate();
            if (rows == 1) {
                forwardWithMessage(request, response,
                        "注册成功（纯 JDBC 写入）：" + account + "，请到 /login 登录", null, null);
            } else {
                forwardWithMessage(request, response, "写入失败，未影响任何数据", account, realName);
            }

        } catch (SQLIntegrityConstraintViolationException e) {
            // 账号唯一索引冲突：给出可读提示，不吐堆栈
            forwardWithMessage(request, response, "账号「" + account + "」已存在，请换一个", account, realName);
        } catch (SQLException e) {
            log("JDBC 写入失败", e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            forwardWithMessage(request, response, "数据库写入失败：" + e.getMessage(), account, realName);
        }
    }

    private void forwardWithMessage(HttpServletRequest request, HttpServletResponse response,
                                    String message, String account, String realName)
            throws ServletException, IOException {
        request.setAttribute("message", message);
        request.setAttribute("account", account);
        request.setAttribute("realName", realName);
        request.getRequestDispatcher("/WEB-INF/views/legacy/register.jsp").forward(request, response);
    }

    private String trim(String s) {
        return (s == null) ? null : s.trim();
    }

    /** 供自检页显示：当前连接信息（不含口令） */
    public String describe() {
        return url + " / " + username;
    }

    /** 保留一个查询示例：统计用户数（演示 ResultSet 也要关闭） */
    public int countUsers() throws SQLException {
        String sql = "SELECT COUNT(*) FROM sys_user WHERE deleted = 0";
        try (Connection conn = DriverManager.getConnection(url, username, password);
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    @SuppressWarnings("unused")
    private void unused(PrintWriter ignored) {
        // 占位，避免 IDE 提示 import 未使用
    }
}
