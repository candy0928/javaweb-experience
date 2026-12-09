<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<%-- 壳层判定统一走 shell-resolve.jsp：只有顶栏 或 只有侧栏，二者互斥 --%>
<jsp:include page="/WEB-INF/views/common/shell-resolve.jsp"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title><c:out value="${requestScope.workbenchTitle}"/> · 森知平台</title>
    <link rel="stylesheet" href="${ctx}/static/css/base.css?v=20261208e">
    <link rel="stylesheet" href="${ctx}/static/css/web68.css?v=20261208c">
    <link rel="stylesheet" href="${ctx}/static/css/shell-split.css?v=20261208g">
    <script src="${ctx}/static/js/list-ui.js" defer></script>
</head>
<body class="sz-workbench<c:if test="${consoleMode}"> sz-console</c:if><c:if test="${topbarOnly}"> sz-topbar-only</c:if>">
<a class="sz-skip-link" href="#main-content">跳到主要内容</a>
<c:if test="${not consoleMode}">
    <jsp:include page="/WEB-INF/views/common/workbench-topbar.jsp"/>
</c:if>
<div class="sz-workbench-grid">
    <%-- 一个页面只渲染一套导航：管理台走侧栏（workbench-nav），其余走顶部条，不再叠加"探索森知"侧栏 --%>
    <c:if test="${consoleMode}"><jsp:include page="/WEB-INF/views/common/workbench-nav.jsp"/></c:if>
    <main class="sz-main" id="main-content" tabindex="-1">
        <nav class="sz-breadcrumb" aria-label="面包屑">
            <a href="${ctx}/">公开首页</a><span aria-hidden="true">/</span>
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
        <%-- 顶栏单壳（无侧栏）的工作台：看完这一页要接着走别的模块时，底部给一排快捷入口，不用绕回首页 --%>
        <c:if test="${topbarOnly}">
            <nav class="sz-page-quick-jump" aria-label="模块快捷入口">
                <span class="sz-page-quick-jump-label">继续浏览</span>
                <c:forEach items="${requestScope.publicMenus}" var="qm">
                    <c:if test="${qm.key ne 'home'}">
                        <c:url var="pjUrl" value="${qm.path}"/>
                        <a href="<c:out value='${pjUrl}'/>"><c:out value="${qm.label}"/></a>
                    </c:if>
                </c:forEach>
            </nav>
        </c:if>
    </main>
</div>
<c:if test="${empty loginUser}">
    <script src="${ctx}/static/js/auth-dialog.js?v=20261206h" defer></script>
    <jsp:include page="/WEB-INF/views/common/auth-dialog.jsp"/>
</c:if>
</body>
</html>
