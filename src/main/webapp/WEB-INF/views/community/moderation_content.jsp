<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<link rel="stylesheet" href="${ctx}/static/css/m7-glance.css?v=20261211a">

<nav class="sz-mod-tabs" aria-label="内容审核与举报">
    <a class="sz-mod-tab ${tab eq 'posts' ? 'is-active' : ''}"
       href="${ctx}/admin/community/post/list?tab=posts"
       <c:if test="${tab eq 'posts'}">aria-current="page"</c:if>>帖子审核<span class="sz-mod-count"><c:out value="${postPending}"/></span></a>
    <a class="sz-mod-tab ${tab eq 'reports' ? 'is-active' : ''}"
       href="${ctx}/admin/community/post/list?tab=reports"
       <c:if test="${tab eq 'reports'}">aria-current="page"</c:if>>举报管理<span class="sz-mod-count"><c:out value="${reportPending}"/></span></a>
</nav>

<c:choose>
    <c:when test="${tab eq 'reports'}">
        <jsp:include page="/WEB-INF/views/community/report_list_content.jsp"/>
    </c:when>
    <c:otherwise>
        <jsp:include page="/WEB-INF/views/community/post_review_list_content.jsp"/>
    </c:otherwise>
</c:choose>
