<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <title>骨架自检 · 森知平台</title>
    <link rel="stylesheet" href="${ctx}/static/css/app.css?v=20261208c">
    <link rel="stylesheet" href="${ctx}/static/css/senzhi.css?v=20261223a">
</head>
<body>
<jsp:include page="/WEB-INF/views/common/senzhi-strip.jsp"/>
<header class="topbar">
    <strong>森知平台</strong>
    <span class="badge">骨架自检页</span>
    <span class="spacer"></span>
    <a href="${ctx}/login">去登录</a>
</header>

<main class="container">
    <h1>一条竖切已打通：页面 → Controller → Service → Mapper → MySQL</h1>
    <p class="hint">
        本页所有数据均来自数据库。若下面的姓名是旧值，改库里的 <code>sys_user.real_name</code>
        后刷新即可变化 —— 说明数据真的走了库，不是写死的字符串。
    </p>

    <table class="table">
        <tr><th style="width:220px">检查项</th><th>值</th></tr>
        <tr><td>数据库里的用户名（id=1）</td><td><strong><c:out value="${dbUserName}"/></strong></td></tr>
        <tr><td>对应账号</td><td><c:out value="${dbUserAccount}"/></td></tr>
        <tr><td>用户总数</td><td><c:out value="${userCount}"/></td></tr>
        <tr><td>服务器时间</td><td><c:out value="${dbTime}"/></td></tr>
        <tr><td>容器</td><td><c:out value="${serverInfo}"/></td></tr>
        <tr><td>JVM</td><td><c:out value="${javaVersion}"/></td></tr>
        <tr><td>contextPath</td><td><c:out value="${contextPath}"/></td></tr>
    </table>

    <h2>下一步可以验证</h2>
    <ol>
        <li>未登录直接访问 <code>${ctx}/admin/user/list</code> → 应跳转到登录页（拦截器生效）</li>
        <li>用 <code>superadmin / 123456</code> 登录 → 进入个人首页，右上角显示姓名</li>
        <li>登录后点「退出系统」→ 再直接访问 <code>${ctx}/admin/user/list</code> → 必须重新登录</li>
        <li>停掉 MySQL 再刷新本页 → 应看到友好错误页，而不是 500 堆栈</li>
    </ol>
</main>
</body>
</html>
