<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<link rel="stylesheet" href="${ctx}/static/css/identify/identify-pages.css?v=gallery5">
<%-- 识图与知音共用同一套卡片导航样式，这里只是换了标签与配图 --%>
<nav class="sz-m2-cards gallery-nav${param.shell eq 'workbench' ? ' sz-m2-cards-2' : ''}" aria-label="识图功能导航">
    <c:if test="${param.shell ne 'workbench'}"><a class="sz-m2-card ${(empty requestScope.m2NavActive or requestScope.m2NavActive eq 'new') and empty requestScope.audioSection ? 'is-active' : ''}"
       href="${ctx}/identify/task/new${param.shell eq 'workbench' ? '?shell=workbench' : ''}" <c:if test="${(empty requestScope.m2NavActive or requestScope.m2NavActive eq 'new') and empty requestScope.audioSection}">aria-current="page"</c:if>>
        <span><strong>图像识别</strong></span>
        <img src="${ctx}/static/img/nav-identify.jpg" alt="">
    </a></c:if>
    <a class="sz-m2-card ${(requestScope.m2NavActive eq 'list' or requestScope.audioSection eq 'history') ? 'is-active' : ''}"
       href="${ctx}/identify/task/list${param.shell eq 'workbench' ? '?shell=workbench' : ''}" <c:if test="${requestScope.m2NavActive eq 'list' or requestScope.audioSection eq 'history'}">aria-current="page"</c:if>>
        <span><strong>识别历史</strong></span>
        <img src="${ctx}/static/img/nav-history.jpg" alt="">
    </a>
    <a class="sz-m2-card ${(requestScope.m2NavActive eq 'files' or requestScope.audioSection eq 'files') ? 'is-active' : ''}"
       href="${ctx}/identify/file/list${param.shell eq 'workbench' ? '?shell=workbench' : ''}" <c:if test="${requestScope.m2NavActive eq 'files' or requestScope.audioSection eq 'files'}">aria-current="page"</c:if>>
        <span><strong>我的图库</strong></span>
        <img src="${ctx}/static/img/nav-files.jpg" alt="">
    </a>
</nav>
