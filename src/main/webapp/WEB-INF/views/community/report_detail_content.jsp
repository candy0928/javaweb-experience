<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<section class="sz-panel">
    <c:url var="list" value="/admin/community/report/list"/>
    <a href="<c:out value='${list}'/>">返回举报列表</a>
    <c:if test="${not empty notice}"><p role="status"><c:out value="${notice}"/></p></c:if>
    <h2>举报 #<c:out value="${report.id}"/></h2>
    <p>状态 <c:out value="${report.statusLabel}"/> · 举报人 ID <c:out value="${report.reporterId}"/></p>
    <p>目标帖子 #<c:out value="${report.bizId}"/> ·
        <c:choose>
            <c:when test="${not empty report.postTitle}">
                <c:url var="post" value="/admin/community/post/${report.bizId}"/>
                <a href="<c:out value='${post}'/>"><c:out value="${report.postTitle}"/></a>
                · <c:out value="${report.postStatusLabel}"/>
            </c:when>
            <c:otherwise>帖子已不可用</c:otherwise>
        </c:choose>
    </p>
    <p>举报原因</p><div style="white-space: pre-wrap; overflow-wrap: anywhere;"><c:out value="${report.reason}"/></div>
    <c:choose>
        <c:when test="${report.status eq 'PENDING'}">
            <c:url var="handle" value="/admin/community/report/handle"/>
            <form method="post" action="<c:out value='${handle}'/>">
                <input type="hidden" name="reportId" value="<c:out value='${report.id}'/>">
                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                <p><label for="handle-opinion">处理意见</label></p>
                <textarea id="handle-opinion" name="opinion" rows="4" maxlength="500" required></textarea>
                <p>
                    <c:choose>
                        <c:when test="${report.postStatus eq 'PUBLISHED'}"><button class="sz-button" name="status" value="ACCEPTED" type="submit">举报成立并下架</button></c:when>
                        <c:otherwise><span>当前帖子无法再次下架，请核对相关处理记录。</span></c:otherwise>
                    </c:choose>
                    <button class="sz-button" name="status" value="REJECTED" type="submit">举报不成立</button>
                </p>
            </form>
        </c:when>
        <c:otherwise>
            <p>处理人 ID <c:out value="${report.handlerId}"/> · <fmt:formatDate value="${report.handleTime}" pattern="yyyy-MM-dd HH:mm"/></p>
            <p>处理意见</p><div style="white-space: pre-wrap; overflow-wrap: anywhere;"><c:out value="${report.handleOpinion}"/></div>
        </c:otherwise>
    </c:choose>
</section>
