<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<section class="sz-panel">
    <h1>社区帖子</h1>
    <c:url var="mine" value="/community/post/mine"/>
    <a href="<c:out value='${mine}'/>">我的帖子</a>

    <c:url var="listUrl" value="${listBasePath}"/>
    <form method="get" action="<c:out value='${listUrl}'/>" class="sz-list-filter" data-list-filter>
        <input type="hidden" name="pageSize" value="<c:out value='${page.pageSize}'/>">
        <label>分类
            <select name="category">
                <option value="">全部分类</option>
                <c:forEach items="${categories}" var="option">
                    <option value="<c:out value='${option.key}'/>"<c:if test="${option.key eq listFilters.category}"> selected</c:if>><c:out value="${option.value}"/></option>
                </c:forEach>
            </select>
        </label>
        <label>标题关键词 <input name="keyword" maxlength="200" value="<c:out value='${listFilters.keyword}'/>"></label>
        <button class="sz-button" type="submit">筛选</button>
    </form>
    <c:if test="${empty page.list}"><p class="sz-state sz-state-empty">暂无已发布帖子</p></c:if>
    <ul>
        <c:forEach items="${page.list}" var="item">
            <c:url var="detail" value="/community/posts/${item.id}"/>
            <li><a href="<c:out value='${detail}'/>"><c:out value="${item.title}"/></a>
                · <c:out value="${item.categoryLabel}"/> · <c:out value="${item.authorName}" default="社区用户"/>
                · <fmt:formatDate value="${item.publishTime}" pattern="yyyy-MM-dd HH:mm"/>
            </li>
        </c:forEach>
    </ul>
    <jsp:include page="/WEB-INF/views/common/list-toolbar.jsp"><jsp:param name="part" value="pager"/></jsp:include>
</section>
