<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<section class="sz-list-page sz-list-ui" id="community-reports" data-list-ui data-can-delete="false"
         data-total="${page.total}" data-page-num="${page.pageNum}" data-page-size="${page.pageSize}">
    <c:url var="posts" value="/admin/community/post/list"/>
    <c:url var="list" value="${listBasePath}"/>
    <form class="sz-list-filter sz-filter-bar sz-config-filter" method="get" action="<c:out value='${list}'/>" data-list-filter role="search">
        <input type="hidden" name="pageSize" value="<c:out value='${page.pageSize}'/>">
        <input type="hidden" name="bizType" value="<c:out value='${listFilters.bizType}'/>"><input type="hidden" name="tab" value="reports">
        <label>帖子标题或举报原因 <input type="search" placeholder="请输入关键词" name="keyword" maxlength="200" value="<c:out value='${listFilters.keyword}'/>"></label>
        <label>举报状态
            <select name="status">
                <c:forEach items="${statusOptions}" var="option">
                    <option value="<c:out value='${option.key}'/>"<c:if test="${option.key eq listFilters.status}"> selected</c:if>><c:out value="${option.value}"/></option>
                </c:forEach>
            </select>
        </label>
        <button type="submit" class="sz-button">筛选</button>
    </form>
    <c:if test="${empty page.list}"><p class="sz-state sz-state-empty">没有符合条件的举报</p></c:if>
    <c:if test="${not empty page.list}">
        <div class="sz-table-wrap"><table class="sz-table sz-wide-table sz-report-table">
            <thead><tr><th scope="col">举报编号</th><th scope="col">帖子</th><th scope="col">状态</th><th scope="col">操作</th></tr></thead>
            <tbody>
            <c:forEach items="${page.list}" var="item">
                <c:url var="detail" value="/admin/community/report/${item.id}"/>
                <tr><td><c:out value="${item.id}"/></td>
                    <td><c:out value="${item.postTitle}" default="帖子不可用"/>（<c:out value="${item.bizId}"/>）</td>
                    <td><c:out value="${item.statusLabel}"/></td>
                    <td><a class="sz-button" href="<c:out value='${detail}'/>">举报详情</a></td></tr>
            </c:forEach>
            </tbody>
        </table></div>
    </c:if>
    <jsp:include page="/WEB-INF/views/common/list-toolbar.jsp"><jsp:param name="part" value="pager"/></jsp:include>
</section>
