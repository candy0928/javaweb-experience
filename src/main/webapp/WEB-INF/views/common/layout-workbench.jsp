<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title><c:out value="${requestScope.workbenchTitle}"/> · 森知平台</title>
    <link rel="stylesheet" href="${ctx}/static/css/base.css">
    <script src="${ctx}/static/js/list-ui.js" defer></script>
</head>
<body class="sz-workbench">
<a class="sz-skip-link" href="#main-content">跳到主要内容</a>
<jsp:include page="/WEB-INF/views/common/workbench-topbar.jsp"/>
<nav class="sz-workbench-public-nav" aria-label="平台模块">
    <c:forEach items="${requestScope.publicMenus}" var="menu"><c:url var="moduleUrl" value="${menu.path}"/><a href="<c:out value='${moduleUrl}'/>" <c:if test="${menu.key == requestScope.workbenchActive}">aria-current="page"</c:if>><c:out value="${menu.label}"/></a></c:forEach>
</nav>
<div class="sz-workbench-grid">
    <jsp:include page="/WEB-INF/views/common/workbench-nav.jsp"/>
    <main class="sz-main" id="main-content" tabindex="-1">
        <nav class="sz-breadcrumb" aria-label="面包屑">
            <a href="${ctx}/home">工作台</a><span aria-hidden="true">/</span>
            <span aria-current="page"><c:out value="${requestScope.workbenchTitle}"/></span>
        </nav>
        <div class="sz-page-heading">
            <div><p class="sz-eyebrow">森知工作台</p><h1><c:out value="${requestScope.workbenchTitle}"/></h1></div>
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
</body>
</html>
