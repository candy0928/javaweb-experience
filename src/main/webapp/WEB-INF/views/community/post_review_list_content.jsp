<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<link rel="stylesheet" href="${pageContext.request.contextPath}/static/css/m7-glance.css?v=20261210a">
<section class="sz-list-page sz-list-ui" id="community-review" data-list-ui data-can-delete="false"
         data-total="${page.total}" data-page-num="${page.pageNum}" data-page-size="${page.pageSize}">
    <c:url var="reports" value="/admin/community/report/list"/>
    <p><a href="<c:out value='${reports}'/>">举报管理</a></p>
    <c:if test="${not empty notice}"><p role="status"><c:out value="${notice}"/></p></c:if>

    <c:url var="listUrl" value="${listBasePath}"/>
    <form method="get" action="<c:out value='${listUrl}'/>" class="sz-list-filter sz-config-filter" data-list-filter>
        <input type="hidden" name="pageSize" value="<c:out value='${page.pageSize}'/>">
        <label>状态
            <select name="status">
                <c:forEach items="${statusOptions}" var="option">
                    <option value="<c:out value='${option.key}'/>"<c:if test="${option.key eq listFilters.status}"> selected</c:if>><c:out value="${option.value}"/></option>
                </c:forEach>
            </select>
        </label>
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
    <c:if test="${empty page.list}"><p class="sz-state sz-state-empty">没有符合条件的帖子</p></c:if>
    <c:if test="${not empty page.list}">
        <div class="sz-table-wrap"><table class="sz-table sz-wide-table sz-post-table">
            <thead><tr><th scope="col">标题</th><th scope="col">分类</th>
                <th scope="col">作者 ID</th><th scope="col">状态</th><th scope="col">操作</th></tr></thead>
            <tbody>
            <c:forEach items="${page.list}" var="item">
                <c:url var="detail" value="/admin/community/post/${item.id}"/>
                <tr><td><c:out value="${item.title}"/></td><td><c:out value="${item.categoryLabel}"/></td>
                    <td><c:out value="${item.authorId}"/></td><td><c:out value="${item.statusLabel}"/></td>
                    <td><a href="<c:out value='${detail}'/>">查看详情</a></td></tr>
            </c:forEach>
            </tbody>
        </table></div>
    </c:if>
    <jsp:include page="/WEB-INF/views/common/list-toolbar.jsp"><jsp:param name="part" value="pager"/></jsp:include>
</section>
