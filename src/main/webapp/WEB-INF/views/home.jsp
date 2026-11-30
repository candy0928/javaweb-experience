<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <title>我的首页 · 森知平台</title>
    <link rel="stylesheet" href="${ctx}/static/css/app.css">
</head>
<body>
<header class="topbar">
    <strong>森知平台</strong>
    <span class="spacer"></span>
    <!-- 任务书要求：登录成功后页面右上方显示用户姓名，点击可进个人中心 -->
    <a href="${ctx}/home" class="user-name"><c:out value="${user.realName}"/></a>
    <a href="${ctx}/logout" class="logout">退出系统</a>
</header>

<main class="container">
    <h1>欢迎，<c:out value="${user.realName}"/></h1>

    <table class="table">
        <tr><th style="width:200px">项目</th><th>值</th></tr>
        <tr><td>账号</td><td><c:out value="${user.account}"/></td></tr>
        <tr><td>角色</td><td><c:out value="${roleNames}"/></td></tr>
        <tr><td>邮箱</td><td><c:out value="${user.email}"/></td></tr>
        <tr><td>状态</td><td><c:out value="${user.status}"/></td></tr>
    </table>

    <h2>骨架已具备的能力</h2>
    <ul>
        <li>Session 登录态、退出销毁会话、拦截器按 URL 白名单鉴权</li>
        <li>Service 层四重校验中的 L1（登录态）已落地，L2~L4 由各模块按需扩展</li>
        <li><a href="${ctx}/admin/user/list">账号列表（需管理员权限，骨架阶段仅验证拦截）</a></li>
    </ul>
</main>
</body>
</html>
