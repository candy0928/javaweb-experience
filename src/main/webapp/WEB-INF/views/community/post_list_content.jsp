<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="listBasePath" value="/community/post/list" scope="request"/>
<c:url var="newUrl" value="/community/post/new"/>
<section class="sz-panel">
<header class="sz-panel-heading"><h2>帖子记录</h2><a class="sz-button sz-button-primary" href="${ctx}/community/post/new">新建帖子</a></header>
<jsp:include page="/WEB-INF/views/common/list-toolbar.jsp"><jsp:param name="part" value="filters"/></jsp:include>

    <c:if test="${not empty error}">
        <p class="sz-alert sz-alert-error" role="alert"><c:out value="${error}"/></p>
    </c:if>
    <c:if test="${not empty notice}">
        <p class="sz-alert sz-alert-info" role="status"><c:out value="${notice}"/></p>
    </c:if>
    <div class="sz-table-scroll" role="region" aria-label="列表，可横向滚动" tabindex="0"><table class="sz-table">
        <thead>
        <tr>
            <th scope="col">标题</th>
            <th scope="col">分类</th>
            <th scope="col">状态</th>
            <th scope="col">创建时间</th>
            <th scope="col">操作</th>
        </tr>
        </thead>
        <tbody>
        <c:forEach items="${page.list}" var="post">
            <tr>
                <td><c:out value="${post.title}"/></td>
                <td><c:out value="${post.categoryLabel}"/></td>
                <td><c:out value="${post.statusLabel}"/></td>
                <td><fmt:formatDate value="${post.createTime}" pattern="yyyy-MM-dd HH:mm:ss"/></td>
                <td>
                    <c:if test="${post.status eq 'DRAFT'}">
                        <c:url var="submitUrl" value="/community/post/${post.id}/submit"/>
                        <form class="sz-inline-form" method="post" action="<c:out value="${submitUrl}"/>">
                            <c:if test="${not empty csrfToken}"><input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>"></c:if><input type="hidden" name="pageNum" value="<c:out value="${page.pageNum}"/>">
                            <input type="hidden" name="pageSize" value="<c:out value="${page.pageSize}"/>">
                            <button type="submit" class="sz-button">提交审核</button>
                        </form>
                    </c:if>
                </td>
            </tr>
        </c:forEach>
        <c:if test="${empty page.list}">
            <tr><td colspan="5" class="sz-state sz-state-empty">暂无帖子</td></tr>
        </c:if>
        </tbody>
    </table></div>
    <jsp:include page="/WEB-INF/views/common/list-toolbar.jsp"><jsp:param name="part" value="pager"/></jsp:include>
<div class="sz-state sz-state-loading" role="status" hidden>正在加载列表…</div><div class="sz-state sz-state-error" role="alert" hidden>列表加载失败，请刷新重试。</div>
</section>
