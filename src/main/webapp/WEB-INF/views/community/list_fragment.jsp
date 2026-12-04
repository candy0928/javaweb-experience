<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<section class="sz-panel community-feed" data-master-fragment data-master-category-value="<c:out value='${activeCategory}'/>">
    <header class="community-feed-header">
        <h1>社区帖子</h1>
        <jsp:include page="community_navigation.jsp"/>
    </header>

    <c:url var="listUrl" value="${listBasePath}"/>
    <form method="get" action="<c:out value='${listUrl}'/>" class="sz-list-filter community-search" role="search">
        <input type="hidden" name="pageSize" value="<c:out value='${page.pageSize}'/>">
        <c:if test="${not empty listFilters.category}">
            <input type="hidden" name="category" value="<c:out value='${listFilters.category}'/>">
        </c:if>
        <label class="community-search-field">标题关键词
            <input class="sz-field" type="search" name="keyword" maxlength="200" value="<c:out value='${listFilters.keyword}'/>">
        </label>
        <button class="sz-button" type="submit">筛选</button>
    </form>
    <c:if test="${empty page.list}"><p class="sz-state sz-state-empty">暂无已发布帖子</p></c:if>
    <ul class="community-posts">
        <c:forEach items="${page.list}" var="item">
            <c:url var="detail" value="/community/posts/${item.id}"/>
            <li class="community-post-card">
                <span class="sz-badge sz-badge-success"><c:out value="${item.categoryLabel}"/></span>
                <h2><a data-md-open href="<c:out value='${detail}'/>"><c:out value="${item.title}"/></a></h2>
                <p class="community-meta">
                    <span><c:out value="${item.authorName}" default="社区用户"/></span>
                    <span><fmt:formatDate value="${item.publishTime}" pattern="yyyy-MM-dd HH:mm"/></span>
                    <span>评论 <c:out value="${item.commentCount}"/></span>
                    <span>点赞 <c:out value="${item.likeCount}"/></span>
                </p>
            </li>
        </c:forEach>
    </ul>
    <jsp:include page="/WEB-INF/views/common/list-toolbar.jsp"><jsp:param name="part" value="pager"/></jsp:include>
</section>
