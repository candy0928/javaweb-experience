<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%-- 我的收藏（成员4 交付；登录可见；URL：/my/favorites，片段：?fragment=1） --%>
<link rel="stylesheet" href="${pageContext.request.contextPath}/static/css/species.css?v=20261209a">
<%-- 左侧固定宽度工作台导航（与识图工作台一致），收藏内容整体向右压缩 --%>
<div class="sz-favorites-shell">
<jsp:include page="/WEB-INF/views/common/workbench-nav.jsp"/>
<section class="sz-panel">
    <header class="sz-species-heading">
        <div>
            <p class="sz-eyebrow">个人空间</p>
            <h1>我的收藏</h1>
        </div>
        <span class="sz-badge sz-badge-success">共 <c:out value="${page.total}"/> 条</span>
    </header>

    <c:choose>
        <c:when test="${empty page.list}">
            <p class="sz-state sz-state-empty">还没有收藏，去<a href="${pageContext.request.contextPath}/species/list">物种图鉴</a>逛逛吧。</p>
        </c:when>
        <c:otherwise>
            <ul class="sz-species-result-list">
                <c:forEach items="${page.list}" var="fav">
                    <li>
                        <a class="sz-species-result" href="${pageContext.request.contextPath}/species/${fav.speciesId}"
                           data-fragment-url="${pageContext.request.contextPath}/species/${fav.speciesId}?fragment=1">
                            <span>
                                <strong><c:out value="${fav.nameCn}"/></strong>
                                <em><c:out value="${fav.nameLatin}" default=""/></em>
                                <small><c:out value="${fav.classPath}" default=""/></small>
                            </span>
                            <span class="sz-species-result-meta">
                                <c:out value="${fav.categoryLabel}"/>
                                <c:if test="${not empty fav.protectionLevel}">
                                    <span class="sz-badge sz-badge-success"><c:out value="${fav.protectionLevelLabel}"/></span>
                                </c:if>
                                <small>收藏于 <fmt:formatDate value="${fav.favoriteTime}" pattern="yyyy-MM-dd"/></small>
                            </span>
                        </a>
                        <c:url var="cancelUrl" value="/species/${fav.speciesId}/favorite"/>
                        <form method="post" action="<c:out value='${cancelUrl}'/>" class="sz-favorite-cancel">
                            <input type="hidden" name="csrfToken" value="${requestScope.csrfToken}">
                            <button class="sz-button" type="submit">取消收藏</button>
                        </form>
                    </li>
                </c:forEach>
            </ul>
        </c:otherwise>
    </c:choose>

    <jsp:include page="/WEB-INF/views/common/list-toolbar.jsp"><jsp:param name="part" value="pager"/></jsp:include>
</section>
</div>
