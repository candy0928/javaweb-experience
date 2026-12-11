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
    <link rel="stylesheet" href="${ctx}/static/css/base.css?v=20261210e">
    <link rel="stylesheet" href="${ctx}/static/css/web68.css?v=20261210d">
    <link rel="stylesheet" href="${ctx}/static/css/shell-split.css?v=20261208h">
    <script src="${ctx}/static/js/list-ui.js?v=20261204c" defer></script>
    <script src="${ctx}/static/js/master-detail.js?v=20261204c" defer></script>
    <script src="${ctx}/static/js/auth-dialog.js?v=20261206h" defer></script>
    <c:if test="${requestScope.publicActive == 'atlas'}"><link rel="stylesheet" href="${ctx}/static/css/species.css?v=20261208c"></c:if>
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
            <c:when test="${not empty loginUser}"><div class="sz-public-auth"><a class="sz-button" href="${ctx}/home">我的工作台</a><a class="sz-public-user" href="${ctx}/profile?shell=workbench" title="查看并编辑我的资料"><c:out value="${loginUser.realName}"/></a><a class="sz-button sz-button-quiet" href="${ctx}/logout">退出登录</a></div></c:when>
            <c:otherwise><div class="sz-public-auth"><a class="sz-button sz-button-primary sz-auth-login" href="${ctx}/login" data-auth-open="login">登录</a></div></c:otherwise>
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
<footer class="sz-public-footer">
    <div class="sz-public-footer-inner">
        <div class="sz-footer-brand">
            <div class="sz-footer-logo"><img class="sz-web68-logo" src="${ctx}/static/img/senzhi-wordmark.svg?v=20261208c" alt="森知" width="88" height="44"></div>
            <p>野生动植物识别与知识服务平台。<br>让每一次发现，都成为认识自然的开始。</p>
        </div>
        <c:choose>
            <c:when test="${empty loginUser}">
                <c:set var="fSpecies" value="/species/list"/>
                <c:set var="fIdentify" value="/identify/task/new?shell=public"/>
                <c:set var="fAudio" value="/preview/audio"/>
                <c:set var="fQa" value="/preview/qa"/>
                <c:set var="fExpert" value="/expert/question/hub"/>
                <c:set var="fField" value="/preview/field"/>
            </c:when>
            <c:otherwise>
                <c:set var="fSpecies" value="/species/list"/>
                <c:set var="fIdentify" value="/identify/file/list"/>
                <c:set var="fAudio" value="/audio/task/new"/>
                <c:set var="fQa" value="/qa/session/list"/>
                <c:set var="fExpert" value="/expert/question/list"/>
                <c:set var="fField" value="/field/task"/>
            </c:otherwise>
        </c:choose>
        <nav class="sz-footer-col" aria-label="探索">
            <h4>探索</h4>
            <a href="${ctx}${fSpecies}">物种图鉴</a>
            <a href="${ctx}${fIdentify}">识图</a>
            <a href="${ctx}${fAudio}">知音</a>
            <a href="${ctx}${fQa}">知道</a>
        </nav>
        <nav class="sz-footer-col" aria-label="参与">
            <h4>参与</h4>
            <a href="${ctx}/community/posts">社区交流</a>
            <a href="${ctx}${fExpert}">专家问答</a>
            <a href="${ctx}${fField}">野外作业</a>
        </nav>
        <nav class="sz-footer-col" aria-label="关于">
            <h4>关于</h4>
            <a href="${ctx}/#explore">平台简介</a>
            <a href="${ctx}/science">科普内容</a>
            <a href="${ctx}/announcements">平台公告</a>
            <a href="${ctx}/hello">系统状态</a>
        </nav>
    </div>
    <div class="sz-public-footer-bottom">
        <p>© 2026 森知 · 北京林业大学 JavaWeb 课程设计</p>
    </div>
</footer>
<jsp:include page="/WEB-INF/views/common/auth-dialog.jsp"/>
</body>
</html>
