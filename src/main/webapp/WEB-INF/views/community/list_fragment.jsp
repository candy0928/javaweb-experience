<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:if test="${requestScope.showCommunityCategories}">
    <c:url var="interactionsJs" value="/static/js/community-interactions.js"/>
    <script src="<c:out value='${interactionsJs}'/>" defer></script>
    <jsp:include page="category_fragment.jsp"/>
</c:if>
<section class="sz-panel">
    <h1>社区帖子</h1>
    <c:if test="${not empty loginUser}">
        <c:url var="mine" value="/community/post/mine"/>
        <a href="<c:out value='${mine}'/>">我的帖子</a>
    </c:if>

    <c:url var="listUrl" value="${listBasePath}"/>
    <form method="get" action="<c:out value='${listUrl}'/>" class="sz-list-filter" role="search">
        <input type="hidden" name="pageSize" value="<c:out value='${page.pageSize}'/>">
        <c:if test="${not empty listFilters.category}">
            <input type="hidden" name="category" value="<c:out value='${listFilters.category}'/>">
        </c:if>
        <label>标题关键词 <input name="keyword" maxlength="200" value="<c:out value='${listFilters.keyword}'/>"></label>
        <button class="sz-button" type="submit">筛选</button>
    </form>
    <c:if test="${empty page.list}"><p class="sz-state sz-state-empty">暂无已发布帖子</p></c:if>
    <ul>
        <c:forEach items="${page.list}" var="item">
            <c:url var="detail" value="/community/posts/${item.id}"/>
            <li><a data-md-open href="<c:out value='${detail}'/>"><c:out value="${item.title}"/></a>
                · <c:out value="${item.categoryLabel}"/> · <c:out value="${item.authorName}" default="社区用户"/>
                · <fmt:formatDate value="${item.publishTime}" pattern="yyyy-MM-dd HH:mm"/>
                · 评论 <c:out value="${item.commentCount}"/> · 点赞 <c:out value="${item.likeCount}"/>
            </li>
        </c:forEach>
    </ul>
    <jsp:include page="/WEB-INF/views/common/list-toolbar.jsp"><jsp:param name="part" value="pager"/></jsp:include>
</section>
