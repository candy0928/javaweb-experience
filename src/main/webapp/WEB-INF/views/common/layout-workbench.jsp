<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title><c:out value="${requestScope.workbenchTitle}"/> · 森知平台</title>
    <link rel="stylesheet" href="${ctx}/static/css/base.css?v=20261208e">
    <link rel="stylesheet" href="${ctx}/static/css/web68.css?v=20261208c">
    <script src="${ctx}/static/js/list-ui.js" defer></script>
</head>
<c:set var="publicShell" value="${requestScope.shellPublic}"/>
<body class="sz-workbench<c:if test="${publicShell}"> sz-no-sidebar</c:if>">
<a class="sz-skip-link" href="#main-content">跳到主要内容</a>
<jsp:include page="/WEB-INF/views/common/workbench-topbar.jsp"/>
<div class="sz-workbench-grid">
    <c:if test="${not publicShell}"><jsp:include page="/WEB-INF/views/common/workbench-nav.jsp"/></c:if>
      <c:if test="${publicShell}"><jsp:include page="/WEB-INF/views/common/web68-side.jsp"/></c:if>
    <main class="sz-main" id="main-content" tabindex="-1">
        <c:set var="hideHeadingContext" value="${requestScope.m8CompactList or requestScope.workbenchHideHeadingContext}"/>
        <c:if test="${not hideHeadingContext}">
        <nav class="sz-breadcrumb" aria-label="面包屑">
            <a href="${ctx}/">公开首页</a><span aria-hidden="true">/</span>
            <a href="${ctx}/home">工作台</a><span aria-hidden="true">/</span>
            <span aria-current="page"><c:out value="${requestScope.workbenchTitle}"/></span>
        </nav>
        </c:if>
        <div class="sz-page-heading">
            <div><c:if test="${not hideHeadingContext}"><p class="sz-eyebrow">森知工作台</p></c:if><h1><c:out value="${requestScope.workbenchTitle}"/></h1></div>
            <c:if test="${not empty requestScope.workbenchDescription}">
                <p class="sz-page-description"><c:out value="${requestScope.workbenchDescription}"/></p>
            </c:if>
        </div>
        <%-- 内容路径只能由服务端JSP/Controller设置，禁止从param读取。 --%>
        <c:choose>
            <c:when test="${not empty requestScope.workbenchContent}">
                <jsp:include page="${requestScope.workbenchContent}"/>
            </c:when>
            <c:otherwise><div class="sz-state sz-state-empty">暂无内容</div></c:otherwise>
        </c:choose>
    </main>
</div>
<c:if test="${empty loginUser}">
    <script src="${ctx}/static/js/auth-dialog.js?v=20261206h" defer></script>
    <jsp:include page="/WEB-INF/views/common/auth-dialog.jsp"/>
</c:if>
</body>
</html>
