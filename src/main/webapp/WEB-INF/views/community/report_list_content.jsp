<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<jsp:include page="community_styles.jsp"/>
<section class="sz-panel sz-list-ui" id="community-reports" data-list-ui data-can-delete="false"
         data-total="${page.total}" data-page-num="${page.pageNum}" data-page-size="${page.pageSize}">
    <c:url var="posts" value="/admin/community/post/list"/>
    <c:url var="list" value="${listBasePath}"/>
    <nav class="community-nav community-admin-nav" aria-label="内容审核台">
        <a class="sz-button community-admin-nav-button" href="<c:out value='${posts}'/>">帖子审核</a>
        <a class="sz-button community-admin-nav-button" href="<c:out value='${list}'/>" aria-current="page">举报管理</a>
    </nav>
    <form method="get" action="<c:out value='${list}'/>" class="sz-list-filter community-admin-filter" data-list-filter role="search">
        <input type="hidden" name="pageSize" value="<c:out value='${page.pageSize}'/>">
        <input type="hidden" name="bizType" value="<c:out value='${listFilters.bizType}'/>">
        <label class="community-admin-filter-field community-admin-filter-keyword">帖子标题或举报原因
            <input class="sz-field" type="search" name="keyword" maxlength="200" value="<c:out value='${listFilters.keyword}'/>" placeholder="请输入关键词">
        </label>
        <label class="community-admin-filter-field">举报状态
            <select class="sz-field" name="status">
                <c:forEach items="${statusOptions}" var="option">
                    <option value="<c:out value='${option.key}'/>"<c:if test="${option.key eq listFilters.status}"> selected</c:if>><c:out value="${option.value}"/></option>
                </c:forEach>
            </select>
        </label>
        <button type="submit" class="sz-button community-admin-filter-submit">筛选</button>
    </form>
    <c:if test="${empty page.list}"><p class="sz-state sz-state-empty">没有符合条件的举报</p></c:if>
    <c:if test="${not empty page.list}">
        <div class="sz-table-wrap"><table class="sz-table community-admin-table community-report-table">
            <thead><tr><th scope="col">举报编号</th><th scope="col">帖子</th><th scope="col">状态</th><th scope="col">操作</th></tr></thead>
            <tbody>
            <c:forEach items="${page.list}" var="item">
                <c:url var="detail" value="/admin/community/report/${item.id}"/>
                <tr><td><c:out value="${item.id}"/></td>
                    <td><c:out value="${item.postTitle}" default="帖子不可用"/>（<c:out value="${item.bizId}"/>）</td>
                    <td><c:out value="${item.statusLabel}"/></td>
                    <td><a class="sz-button community-admin-action" href="<c:out value='${detail}'/>">举报详情</a></td></tr>
            </c:forEach>
            </tbody>
        </table></div>
    </c:if>
    <jsp:include page="/WEB-INF/views/common/list-toolbar.jsp"><jsp:param name="part" value="pager"/></jsp:include>
</section>
