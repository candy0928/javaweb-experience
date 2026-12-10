<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="listBasePath" value="/notice/list" scope="request"/>
<h2 id="notices-heading" class="sz-visually-hidden">站内通知</h2>
<section class="sz-panel sz-list-ui" id="notice-list" aria-labelledby="notices-heading"
         data-list-ui data-can-delete="true"
         data-delete-url="${ctx}/notice/batchDelete"
         data-object-label="通知"
         data-delete-impact="删除后从默认视图移除，审计日志仍保留。"
         data-total="${page.total}" data-page-num="${page.pageNum}" data-page-size="${page.pageSize}">
    <header class="sz-panel-heading">
        <span class="sz-count">未读 <c:out value="${unreadCount}"/> 条 · 共 <c:out value="${page.total}"/> 条</span>
    </header>

    <jsp:include page="/WEB-INF/views/common/list-toolbar.jsp"><jsp:param name="part" value="selection"/></jsp:include>

    <c:set var="listFilterEnabled" value="${true}" scope="request"/>
    <c:set var="listKeywordLabel" value="标题或内容" scope="request"/>
    <c:set var="listStatusOptions" value="${statusOptions}" scope="request"/>
    <jsp:include page="/WEB-INF/views/common/list-toolbar.jsp"><jsp:param name="part" value="filters"/></jsp:include>

    <div class="sz-table-scroll">
        <table class="sz-table">
            <thead><tr>
                <th class="sz-check-column">选择</th>
                <th>类型</th><th>标题</th><th>内容</th><th>时间</th><th>状态</th>
            </tr></thead>
            <tbody>
            <c:forEach items="${page.list}" var="n">
                <tr>
                    <td><input type="checkbox" data-list-row value="${n.id}" aria-label="选择通知 ${n.id}"></td>
                    <td><c:out value="${n.bizTypeLabel}"/></td>
                    <td>
                        <details class="sz-notice-detail">
                            <summary><c:out value="${n.title}"/></summary>
                            <p class="sz-notice-body"><c:out value="${n.content}"/></p>
                        </details>
                    </td>
                    <td class="sz-notice-preview"><c:out value="${n.content}"/></td>
                    <td class="sz-no-wrap"><fmt:formatDate value="${n.createTime}" pattern="yyyy-MM-dd HH:mm"/></td>
                    <td>
                        <c:choose>
                            <c:when test="${n.readFlag == 1}"><span class="sz-badge">已读</span></c:when>
                            <c:otherwise><span class="sz-badge sz-badge-danger">未读</span></c:otherwise>
                        </c:choose>
                    </td>
                </tr>
            </c:forEach>
            <c:if test="${empty page.list}">
                <tr><td colspan="6"><div class="sz-state sz-state-empty">暂无通知</div></td></tr>
            </c:if>
            </tbody>
        </table>
    </div>

    <jsp:include page="/WEB-INF/views/common/list-toolbar.jsp">
        <jsp:param name="part" value="pager"/>
    </jsp:include>
</section>
