<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>移动端 · 森知平台</title>
    <link rel="stylesheet" href="${ctx}/static/css/app.css">
</head>
<body class="mobile-body">
<main class="mobile-page">
    <h1>森知平台 · 移动端</h1>
    <p class="hint">这是移动端入口占位页。App 容器（WebView）与底部导航由成员3 在 P5 交付。</p>
    <div class="mobile-card">
        <p>已建目录：</p>
        <ul>
            <li><code>/mobile/index.jsp</code> 本页</li>
            <li><code>/mobile/login.jsp</code> 登录（待建）</li>
            <li><code>/mobile/home.jsp</code> 首页四入口（待建）</li>
        </ul>
    </div>
    <p class="demo-tip"><a href="${ctx}/login">去桌面端登录</a></p>
</main>
</body>
</html>
