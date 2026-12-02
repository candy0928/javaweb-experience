<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<section class="sz-panel">
    <c:url var="back" value="/admin/community/post/list"/>
    <a href="<c:out value='${back}'/>">返回审核列表</a>
    <h2><c:out value="${post.title}"/></h2>
    <p><c:out value="${post.categoryLabel}"/> · <c:out value="${post.statusLabel}"/> · 作者 ID <c:out value="${post.authorId}"/></p>
    <div style="white-space: pre-wrap; overflow-wrap: anywhere;"><c:out value="${post.content}"/></div>
    <c:if test="${not empty post.reviewOpinion}"><p>最近审核意见：<c:out value="${post.reviewOpinion}"/></p></c:if>
    <c:if test="${post.status eq 'REVIEW' or post.status eq 'PUBLISHED'}">
        <c:url var="review" value="/admin/community/post/review"/>
        <form method="post" action="<c:out value='${review}'/>">
            <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
            <input type="hidden" name="postId" value="<c:out value='${post.id}'/>">
            <p><label for="review-opinion">审核意见</label></p>
            <textarea id="review-opinion" name="opinion" rows="4" maxlength="500" required></textarea>
            <p><c:choose>
                <c:when test="${post.status eq 'REVIEW'}">
                    <button class="sz-button" name="result" value="PASS" type="submit">通过</button>
                    <button class="sz-button" name="result" value="REJECT" type="submit">驳回</button>
                </c:when>
                <c:otherwise><button class="sz-button" name="result" value="OFFLINE" type="submit">下架</button></c:otherwise>
            </c:choose></p>
        </form>
    </c:if>
    <c:if test="${post.status eq 'OFFLINE'}">
        <c:url var="resubmit" value="/admin/community/post/${post.id}/resubmit"/>
        <form method="post" action="<c:out value='${resubmit}'/>">
            <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
            <button class="sz-button" type="submit">送回审核队列</button>
        </form>
    </c:if>
</section>
