<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <title>课程知识点示例 · Servlet + JDBC</title>
    <link rel="stylesheet" href="${ctx}/static/css/app.css?v=20261208c">
    <link rel="stylesheet" href="${ctx}/static/css/senzhi.css?v=20261223a">
</head>
<body>
<jsp:include page="/WEB-INF/views/common/senzhi-strip.jsp"/>
<header class="topbar">
    <strong>森知平台</strong>
    <span class="badge">Servlet + JDBC 示例</span>
    <span class="spacer"></span>
    <a href="${ctx}/hello">返回自检页</a>
</header>

<main class="container">
    <h1>注册（纯 Servlet + 纯 JDBC，不经过 Spring）</h1>
    <p class="hint">
        这一页是给课程知识点用的：<code>RegisterServlet</code> 直接继承 <code>HttpServlet</code>，
        用 <code>DriverManager</code> 取连接、<code>PreparedStatement</code> 防注入、
        <code>try-with-resources</code> 释放资源。正式注册由成员1 用 SSM 实现，两者不要混用。
    </p>

    <c:if test="${not empty message}">
        <div class="${empty account and not empty message and message.startsWith('注册成功') ? 'alert-info' : 'alert-error'}">
            <c:out value="${message}"/>
        </div>
    </c:if>

    <form method="post" action="${ctx}/legacy/register" autocomplete="off" class="form-card">
        <label for="account">账号（4~50 位）</label>
        <input id="account" name="account" type="text" maxlength="50"
               value="<c:out value='${account}'/>" required>

        <label for="realName">姓名</label>
        <input id="realName" name="realName" type="text" maxlength="50"
               value="<c:out value='${realName}'/>" required>

        <label for="password">密码（≥6 位）</label>
        <input id="password" name="password" type="password" maxlength="64" required>

        <button type="submit">用 JDBC 写入</button>
    </form>

    <p class="demo-tip">
        提交后数据直接进 <code>sys_user</code>，可回到
        <a href="${ctx}/admin/user/list">账号列表</a> 查看（需要先登录）。
    </p>
</main>
</body>
</html>
