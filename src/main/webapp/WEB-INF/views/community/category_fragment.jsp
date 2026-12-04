<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<jsp:include page="community_styles.jsp"/>
<div class="community-categories">
    <nav class="community-category-list" aria-label="按分类浏览">
        <c:url var="allPosts" value="/community/posts">
            <c:if test="${not empty listFilters.keyword}"><c:param name="keyword" value="${listFilters.keyword}"/></c:if>
            <c:if test="${listPageSize ne 10}"><c:param name="pageSize" value="${listPageSize}"/></c:if>
        </c:url>
        <a class="sz-button" href="<c:out value='${allPosts}'/>"<c:if test="${empty activeCategory}"> aria-current="true"</c:if>>全部</a>
        <c:forEach items="${categories}" var="category">
            <c:url var="categoryUrl" value="/community/posts">
                <c:param name="category" value="${category.key}"/>
                <c:if test="${not empty listFilters.keyword}"><c:param name="keyword" value="${listFilters.keyword}"/></c:if>
                <c:if test="${listPageSize ne 10}"><c:param name="pageSize" value="${listPageSize}"/></c:if>
            </c:url>
            <a class="sz-button" href="<c:out value='${categoryUrl}'/>"<c:if test="${category.key eq activeCategory}"> aria-current="true"</c:if>><c:out value="${category.value}"/></a>
        </c:forEach>
    </nav>
    <nav aria-label="标签快捷搜索">
        <p>标签快捷搜索</p>
        <c:forTokens items="银杏,鸟类,样线,叶片,松科,鸣声" delims="," var="tag">
            <c:url var="tagUrl" value="/community/posts"><c:param name="keyword" value="${tag}"/></c:url>
            <a class="sz-button" href="<c:out value='${tagUrl}'/>"><c:out value="${tag}"/></a>
        </c:forTokens>
    </nav>
</div>
