<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:url var="publicHomeUrl" value="${empty requestScope.publicHomePath ? '/' : requestScope.publicHomePath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title><c:out value="${requestScope.publicTitle}"/> · 森知平台</title>
    <link rel="stylesheet" href="${ctx}/static/css/base.css">
    <script src="${ctx}/static/js/list-ui.js" defer></script>
</head>
<body class="sz-public">
<a class="sz-skip-link" href="#main-content">跳到主要内容</a>
<header class="sz-public-header">
    <div class="sz-public-header-inner">
        <a class="sz-brand" href="<c:out value='${publicHomeUrl}'/>">
            <span class="sz-brand-mark" aria-hidden="true">森</span>
            <span>森知<span class="sz-brand-caption">野生动植物知识服务平台</span></span>
        </a>
        <nav class="sz-public-nav" aria-label="公开前台导航">
            <c:forEach items="${requestScope.publicMenus}" var="menu">
                <c:url var="publicMenuUrl" value="${menu.path}"/>
                <a href="<c:out value='${publicMenuUrl}'/>"
                   <c:if test="${menu.key == requestScope.publicActive}">aria-current="page"</c:if>><c:out value="${menu.label}"/></a>
            </c:forEach>
        </nav>
        <c:choose>
            <c:when test="${not empty loginUser}"><a class="sz-button" href="${ctx}/home">我的工作台</a></c:when>
            <c:otherwise><a class="sz-button sz-button-primary" href="${ctx}/login">登录</a></c:otherwise>
        </c:choose>
    </div>
</header>
<main id="main-content" class="sz-public-main" tabindex="-1">
    <div class="sz-state sz-state-loading" role="status" hidden>正在加载公开内容…</div>
    <div class="sz-state sz-state-error" role="alert" hidden>公开内容加载失败，请刷新重试。</div>
    <c:choose>
        <c:when test="${not empty requestScope.publicContent}"><jsp:include page="${requestScope.publicContent}"/></c:when>
        <c:otherwise><div class="sz-state sz-state-empty">暂无公开内容</div></c:otherwise>
    </c:choose>
</main>
<footer class="sz-public-footer">
    <div class="sz-public-footer-inner">
        <div><strong>森知</strong><p>让每一次发现，都成为认识自然的开始。</p></div>
        <p>尊重自然 · 保护隐私 · 注明来源</p>
    </div>
</footer>
</body>
</html>
