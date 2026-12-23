<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
    <title>出错了 · 森知平台</title>
    <link rel="stylesheet" href="${ctx}/static/css/base.css?v=20261213d">
    <link rel="stylesheet" href="${ctx}/static/css/senzhi.css?v=20261223a">
</head>
<body class="sz-status-page">
<jsp:include page="/WEB-INF/views/common/senzhi-strip.jsp"/>

<main class="sz-panel sz-status-card">
    <h1>操作未完成</h1>
    <div class="sz-alert sz-alert-error">
        <p><strong>错误码：</strong><c:out value="${code}"/></p>
        <p><strong>原因：</strong><c:out value="${message}"/></p>
    </div>
    <p class="sz-count">请检查输入后重试。暂时无法完成时，可以返回首页继续浏览。</p>
    <p><a href="${ctx}/">返回首页</a> ｜ <a href="${ctx}/login">重新登录</a></p>
</main>
</body>
</html>
