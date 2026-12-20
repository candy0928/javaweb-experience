<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:url var="mobileHomeUrl" value="${empty mobileHomePath ? '/frontend/preview/mobile' : mobileHomePath}"/>
<c:url var="mobileAtlasUrl" value="${empty mobileAtlasPath ? '/frontend/preview/mobile?section=atlas' : mobileAtlasPath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1, viewport-fit=cover">
    <meta name="theme-color" content="#5fb3a1">
    <title><c:out value="${mobileTitle}"/> · 森知移动端</title>
    <link rel="stylesheet" href="${ctx}/static/css/base.css?v=20261220b">
    <link rel="stylesheet" href="${ctx}/static/css/web68.css?v=20261220a">
    <script src="${ctx}/static/js/list-ui.js?v=20261220b" defer></script>
    <script src="${ctx}/static/js/atlas-ui.js?v=20261213d" defer></script>
    <script src="${ctx}/static/js/mobile-ui.js" defer></script>
    <script src="${ctx}/static/js/auth-dialog.js?v=20261220a" defer></script>
</head>
<body class="sz-mobile-body" data-logged-in="${not empty loginUser}" data-ctx="${ctx}">
<div class="sz-mobile-shell" data-mobile-shell data-atlas-ui
     data-mobile-section="<c:out value='${mobileSection}'/>"
     data-mobile-atlas-url="<c:out value='${mobileAtlasUrl}'/>"
     data-auto-drawer="<c:out value='${mobileAutoDrawer}'/>">
    <a class="sz-skip-link" href="#main-content">跳到主要内容</a>
    <jsp:include page="/WEB-INF/views/common/web68-strip.jsp"/>
    <header class="sz-mobile-header" data-mobile-background>
        <c:choose>
            <c:when test="${mobileSection == 'home'}"><a class="sz-mobile-brand" href="<c:out value='${mobileHomeUrl}'/>"><img class="sz-web68-logo" src="${ctx}/static/img/senzhi-wordmark.svg?v=20261208c" alt="森知" width="88" height="44"></a><c:if test="${empty loginUser}"><a class="sz-button sz-mobile-header-login" href="${ctx}/login" data-auth-open="login">登录</a></c:if></c:when>
            <c:otherwise><a class="sz-mobile-back" href="<c:out value='${mobileHomeUrl}'/>" aria-label="返回移动首页">‹</a><h1><c:out value="${mobileTitle}"/></h1></c:otherwise>
        </c:choose>
        <button type="button" class="sz-button sz-mobile-menu-button" data-drawer-open="menu" aria-controls="mobile-drawer" aria-expanded="false" aria-label="打开功能菜单">菜单 <span aria-hidden="true">☰</span></button>
    </header>
    <main id="main-content" class="sz-mobile-main" data-mobile-background tabindex="-1">
        <c:if test="${not mobileProduction}"><div class="sz-mobile-preview"><span class="sz-badge sz-badge-success">M1 移动布局预览</span><p>示例页面，业务数据与接口待接入。</p></div></c:if>
        <div class="sz-state sz-state-loading" role="status" hidden>正在加载页面内容…</div>
        <div class="sz-state sz-state-error" role="alert" hidden>页面内容加载失败，请刷新重试。</div>
        <c:choose>
            <c:when test="${not empty mobileContent}"><jsp:include page="${mobileContent}"/></c:when>
            <c:otherwise><div class="sz-state sz-state-empty">暂无内容</div></c:otherwise>
        </c:choose>
    </main>
    <nav class="sz-mobile-tabs" aria-label="移动端底部导航" data-mobile-background>
        <c:forEach items="${mobileTabs}" var="tab" varStatus="status">
            <c:if test="${tab.allowed}">
                <c:url var="tabUrl" value="${tab.path}"/>
                <a href="<c:out value='${tabUrl}'/>" class="${tab.key == mobileActive ? 'is-active' : ''}"
                   <c:if test="${tab.key == mobileActive}">aria-current="page"</c:if>>
                    <span class="sz-mobile-tab-symbol" aria-hidden="true"><c:choose><c:when test="${status.index == 0}">⌂</c:when><c:when test="${status.index == 1}">◎</c:when><c:when test="${status.index == 2}">☷</c:when><c:otherwise>○</c:otherwise></c:choose></span>
                    <span><c:out value="${tab.label}"/></span>
                </a>
            </c:if>
        </c:forEach>
    </nav>
    <jsp:include page="/WEB-INF/views/common/mobile/layout-drawer.jsp"/>
  <jsp:include page="/WEB-INF/views/common/auth-dialog.jsp"/>
</div>
</body>
</html>
