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
    <link rel="stylesheet" href="${ctx}/static/css/base.css?v=20261221b">
    <link rel="stylesheet" href="${ctx}/static/css/web68.css?v=20261210d">
    <link rel="stylesheet" href="${ctx}/static/css/shell-split.css?v=20261208h">
    <script src="${ctx}/static/js/list-ui.js?v=20261220b" defer></script>
    <script src="${ctx}/static/js/master-detail.js?v=20261213d" defer></script>
    <script src="${ctx}/static/js/auth-dialog.js?v=20261213c" defer></script>
    <script src="${ctx}/static/js/header-menu.js?v=20261220c" defer></script>
    <c:if test="${requestScope.publicActive == 'atlas'}"><link rel="stylesheet" href="${ctx}/static/css/species.css?v=20261213d"></c:if>
    <c:if test="${requestScope.publicCommunity}"><script src="${ctx}/static/js/community-interactions.js" defer></script></c:if>
</head>
<body class="sz-public <c:out value='${requestScope.publicPageClass}'/>" data-logged-in="${not empty loginUser}" data-ctx="${ctx}">
<a class="sz-skip-link" href="#main-content">跳到主要内容</a>
<header class="sz-public-header">
    <jsp:include page="/WEB-INF/views/common/web68-strip.jsp"/>
    <div class="sz-public-header-inner">
        <a class="sz-brand" href="<c:out value='${publicHomeUrl}'/>">
            <img class="sz-web68-logo" src="${ctx}/static/img/senzhi-wordmark.svg?v=20261208c" alt="森知" width="88" height="44">
        </a>
        <%-- 顶部中间同样改为平台名称，与工作台顶栏保持一致；物种检索在图鉴页筛选栏里 --%>
        <p class="sz-header-title"><c:out value="森知野生动植物识别与知识服务平台"/></p>
        <c:choose>
            <c:when test="${not empty loginUser}"><div class="sz-public-auth"><button type="button" class="sz-header-menu-toggle" data-header-menu-toggle aria-controls="public-header-menu" aria-expanded="false">菜单 <span aria-hidden="true">☰</span></button><a class="sz-button" href="${ctx}/home">我的工作台</a><a class="sz-public-user" href="${ctx}/profile?shell=workbench" title="查看并编辑我的资料"><c:out value="${loginUser.realName}"/></a><a class="sz-button sz-button-quiet" href="${ctx}/logout">退出登录</a></div></c:when>
            <c:otherwise><div class="sz-public-auth"><button type="button" class="sz-header-menu-toggle" data-header-menu-toggle aria-controls="public-header-menu" aria-expanded="false">菜单 <span aria-hidden="true">☰</span></button><a class="sz-button sz-button-primary sz-auth-login" href="${ctx}/login" data-auth-open="login">登录</a></div></c:otherwise>
        </c:choose>
    </div>
    <div class="sz-web68-nav-row"><div class="sz-web68-frame">
        <nav class="sz-public-nav" aria-label="公开前台导航">
            <c:forEach items="${requestScope.publicMenus}" var="menu">
                <%-- 需要登录的模块：游客先看预览页，登录用户仍是真实页面 --%>
                <c:set var="gatedModule" value="${menu.key eq 'identify' or menu.key eq 'audio' or menu.key eq 'qa' or menu.key eq 'expertQ' or menu.key eq 'field'}"/>
                <c:choose>
                    <c:when test="${empty loginUser and gatedModule and menu.key ne 'identify' and menu.key ne 'audio' and menu.key ne 'expertQ'}">
                        <c:url var="publicMenuUrl" value="/preview/${menu.key}"/>
                    </c:when>
                    <c:otherwise>
                        <c:url var="publicMenuUrl" value="${menu.path}"/>
                    </c:otherwise>
                </c:choose>
                <a href="<c:out value='${publicMenuUrl}'/>"
                   <c:if test="${menu.key == requestScope.publicActive}">aria-current="page"</c:if>><c:out value="${menu.label}"/></a>
            </c:forEach>
        </nav>
    </div></div>
    <nav id="public-header-menu" class="sz-header-menu-panel" data-header-menu-panel aria-label="手机端功能菜单" hidden>
        <c:forEach items="${requestScope.publicMenus}" var="menu">
            <c:set var="gatedModule" value="${menu.key eq 'identify' or menu.key eq 'audio' or menu.key eq 'qa' or menu.key eq 'expertQ' or menu.key eq 'field'}"/>
            <c:choose>
                <c:when test="${empty loginUser and gatedModule and menu.key ne 'identify' and menu.key ne 'audio' and menu.key ne 'expertQ'}">
                    <c:url var="panelUrl" value="/preview/${menu.key}"/>
                </c:when>
                <c:otherwise>
                    <c:url var="panelUrl" value="${menu.path}"/>
                </c:otherwise>
            </c:choose>
            <a href="<c:out value='${panelUrl}'/>"><c:out value="${menu.label}"/><span aria-hidden="true">›</span></a>
        </c:forEach>
        <c:if test="${not empty loginUser}"><a href="${ctx}/home">我的工作台<span aria-hidden="true">›</span></a></c:if>
        <a href="${ctx}/mobile">移动端首页<span aria-hidden="true">›</span></a>
        <a href="${ctx}/mobile/mine">我的<span aria-hidden="true">›</span></a>
    </nav>
</header>
<main id="main-content" class="sz-public-main" tabindex="-1">
    <%-- 公开前台只保留顶部导航：原来的"探索森知"左侧栏与顶栏条目高度重复，已移除（web68-side 不再渲染）。 --%>
    <div class="sz-web68-page"><div class="sz-web68-page-main">
    <%-- publicAside/publicContent只能由服务端指定固定JSP路径，禁止读取请求参数作为路径。 --%>
    <c:if test="${not empty requestScope.publicAside}">
        <div class="sz-master-detail" data-master-detail>
            <button class="sz-button sz-master-drawer-open" type="button" data-master-drawer-open aria-controls="public-master-aside" aria-expanded="false" hidden>浏览分类 ☰</button>
            <button class="sz-master-drawer-mask" type="button" data-master-drawer-mask aria-label="关闭分类" hidden></button>
            <aside class="sz-master-aside sz-md-side" id="public-master-aside" aria-label="分类目录"><button class="sz-button" type="button" data-master-drawer-close hidden>关闭分类 ×</button><jsp:include page="${requestScope.publicAside}"/></aside>
            <section class="sz-master-content" aria-label="浏览内容">
                <p class="sz-master-loading" data-master-loading role="status" hidden>正在加载内容…</p>
                <div class="sz-alert sz-alert-error" data-master-error role="alert" hidden><p data-master-message></p><button class="sz-button" type="button" data-master-retry>重试</button> <a data-master-fallback href="">打开完整页面</a></div>
                <div id="main-panel" class="sz-md-main" data-master-panel tabindex="-1"><c:if test="${not empty requestScope.publicContent}"><jsp:include page="${requestScope.publicContent}"/></c:if></div>
            </section>
        </div>
    </c:if>
    <c:if test="${empty requestScope.publicAside}">
    <div class="sz-state sz-state-loading" role="status" hidden>正在加载公开内容…</div>
    <div class="sz-state sz-state-error" role="alert" hidden>公开内容加载失败，请刷新重试。</div>
    <c:choose>
        <c:when test="${not empty requestScope.publicContent}"><jsp:include page="${requestScope.publicContent}"/></c:when>
        <c:otherwise><div class="sz-state sz-state-empty">暂无公开内容</div></c:otherwise>
    </c:choose>
    </c:if>
    </div></div>
</main>
<jsp:include page="/WEB-INF/views/common/public-footer.jsp"/>
<jsp:include page="/WEB-INF/views/common/auth-dialog.jsp"/>
</body>
</html>
