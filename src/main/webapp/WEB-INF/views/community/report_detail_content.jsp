<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<jsp:include page="community_styles.jsp"/>
<section class="sz-panel community-moderation">
    <c:url var="list" value="/admin/community/report/list"/>
    <a class="sz-button" href="<c:out value='${list}'/>">返回举报列表</a>
    <c:if test="${not empty notice}"><p role="status"><c:out value="${notice}"/></p></c:if>
    <header class="community-moderation-header">
        <h1>举报 #<c:out value="${report.id}"/></h1>
        <p class="community-meta"><span class="sz-badge sz-badge-success"><c:out value="${report.statusLabel}"/></span>
            <span>举报人 ID <c:out value="${report.reporterId}"/></span></p>
    </header>
    <section class="community-review-section">
    <h2>目标帖子 #<c:out value="${report.bizId}"/></h2>
    <p>
        <c:choose>
            <c:when test="${not empty report.postTitle}">
                <c:url var="post" value="/admin/community/post/${report.bizId}"/>
                <a href="<c:out value='${post}'/>"><c:out value="${report.postTitle}"/></a>
                · <c:out value="${report.postStatusLabel}"/>
            </c:when>
            <c:otherwise>帖子已不可用</c:otherwise>
        </c:choose>
    </p>
    </section>
    <section class="community-review-section"><h2>举报原因</h2>
        <div class="community-prose"><c:out value="${report.reason}"/></div>
    </section>
    <c:choose>
        <c:when test="${report.status eq 'PENDING'}">
            <c:url var="handle" value="/admin/community/report/handle"/>
            <form class="form-card community-review-form" method="post" action="<c:out value='${handle}'/>">
                <input type="hidden" name="reportId" value="<c:out value='${report.id}'/>">
                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                <label for="handle-opinion">处理意见</label>
                <textarea class="sz-field" id="handle-opinion" name="opinion" rows="5" maxlength="500" required></textarea>
                <div class="community-actions">
                    <c:choose>
                        <c:when test="${report.postStatus eq 'PUBLISHED'}"><button class="sz-button sz-button-danger" name="status" value="ACCEPTED" type="submit">举报成立并下架</button></c:when>
                        <c:otherwise><span>当前帖子无法再次下架，请核对相关处理记录。</span></c:otherwise>
                    </c:choose>
                    <button class="sz-button" name="status" value="REJECTED" type="submit">举报不成立</button>
                </div>
            </form>
        </c:when>
        <c:otherwise>
            <section class="community-review-section">
                <h2>处理记录</h2>
                <p class="community-meta"><span>处理人 ID <c:out value="${report.handlerId}"/></span>
                    <span><fmt:formatDate value="${report.handleTime}" pattern="yyyy-MM-dd HH:mm"/></span></p>
                <h3>处理意见</h3><div class="community-prose"><c:out value="${report.handleOpinion}"/></div>
            </section>
        </c:otherwise>
    </c:choose>
</section>
