<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <title>出错了 · 森知平台</title>
    <link rel="stylesheet" href="${ctx}/static/css/app.css">
</head>
<body>
<header class="topbar">
    <strong>森知平台</strong>
    <span class="spacer"></span>
    <a href="${ctx}/hello">骨架自检页</a>
</header>
<main class="container">
    <h1>操作未完成</h1>
    <div class="alert-error">
        <p><strong>错误码：</strong><c:out value="${code}"/></p>
        <p><strong>原因：</strong><c:out value="${message}"/></p>
    </div>
    <p class="hint">
        若错误码为 500，优先检查三件事：MySQL 是否已启动、<code>jdbc.properties</code> 中的口令与端口是否正确、
        <code>senzhi</code> 库是否已按 <code>sql/01-schema.sql</code> 建好。堆栈只写日志，不展示给用户。
    </p>
    <p><a href="${ctx}/hello">返回自检页</a> ｜ <a href="${ctx}/login">重新登录</a></p>
</main>
</body>
</html>
