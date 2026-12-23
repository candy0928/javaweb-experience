<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<%-- 壳层判定统一走 shell-resolve.jsp：只有顶栏 或 只有侧栏，二者互斥 --%>
<jsp:include page="/WEB-INF/views/common/shell-resolve.jsp"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title><c:out value="${requestScope.workbenchTitle}"/> · 森知平台</title>
    <link rel="stylesheet" href="${ctx}/static/css/base.css?v=20261221g">
    <link rel="stylesheet" href="${ctx}/static/css/senzhi.css?v=20261223a">
    <link rel="stylesheet" href="${ctx}/static/css/shell-split.css?v=20261208g">
    <script src="${ctx}/static/js/list-ui.js?v=20261220b" defer></script>
    <script src="${ctx}/static/js/header-menu.js?v=20261220c" defer></script>
    <script src="${ctx}/static/js/atlas-ui.js?v=20261213d" defer></script>
</head>
<body class="sz-workbench<c:if test="${consoleMode}"> sz-console</c:if><c:if test="${topbarOnly}"> sz-topbar-only</c:if>">
<a class="sz-skip-link" href="#main-content">跳到主要内容</a>
<c:if test="${not consoleMode}">
    <jsp:include page="/WEB-INF/views/common/workbench-topbar.jsp"/>
</c:if>
<div class="sz-atlas-grid" data-atlas-ui>
    <c:if test="${consoleMode}"><jsp:include page="/WEB-INF/views/common/workbench-nav.jsp"/></c:if>
    <aside class="sz-taxonomy" aria-label="生物分类目录">
        <c:choose>
            <c:when test="${not empty requestScope.atlasDirectory}"><jsp:include page="${requestScope.atlasDirectory}"/></c:when>
            <c:otherwise><h2>生物分类目录</h2><div class="sz-state sz-state-empty">暂无分类数据</div></c:otherwise>
        </c:choose>
    </aside>
    <main class="sz-main sz-atlas-main" id="main-content" tabindex="-1">
        <c:choose>
            <c:when test="${not empty requestScope.workbenchContent}"><jsp:include page="${requestScope.workbenchContent}"/></c:when>
            <c:otherwise><div class="sz-state sz-state-empty">请选择分类或物种</div></c:otherwise>
        </c:choose>
    </main>
</div>
</body>
</html>
