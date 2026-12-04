<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>登录 · 森知平台</title>
    <link rel="stylesheet" href="${ctx}/static/css/base.css">
</head>
<body class="sz-login-page">
<div class="login-card sz-login-card">
    <a class="sz-brand" href="${ctx}/"><span class="sz-brand-mark">森</span><span>森知</span></a><h1>欢迎回来。</h1>
    <p class="sz-count">野生动植物识别与知识服务平台</p>

    <c:if test="${not empty error}">
        <div class="sz-alert sz-alert-error"><c:out value="${error}"/></div>
    </c:if>
    <c:if test="${loggedOut}">
        <div class="sz-alert sz-alert-info">已安全退出，请重新登录。</div>
    </c:if>

    <form method="post" action="${ctx}/login" autocomplete="off">
        <input type="hidden" name="redirect" value="<c:out value='${param.redirect}'/>">
        <label for="account">账号</label>
        <input id="account" name="account" type="text" maxlength="50"
               value="<c:out value='${account}'/>" placeholder="请输入账号" required>
        <label for="password">密码</label>
        <input id="password" name="password" type="password" maxlength="64"
               placeholder="请输入密码" required>
        <button type="submit">登 录</button>
    </form>

    <p class="sz-count sz-login-note">
        演示账号：<code>superadmin / 123456</code>、<code>admin01 / 123456</code>、<code>user01 / 123456</code>
    </p>
        <p class="demo-tip"><a href="${ctx}/register" data-auth-open="register">没有账号？创建账号</a></p>
    <p class="demo-tip"><a href="${ctx}/">返回公开首页</a></p>
</div>

<%-- 临时入口：/login?modal=login|register 时在页面上弹出登录/注册弹窗。
     正式接入由成员3 在 layout-public.jsp 里 include 本片段 + 脚本。 --%>
<jsp:include page="/WEB-INF/views/common/auth-dialog.jsp"/>
<script src="${ctx}/static/js/auth-dialog.js" defer></script>
</body>
</html>
