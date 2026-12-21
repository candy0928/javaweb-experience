<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<section class="sz-mobile-qa-head">
    <p class="sz-eyebrow">一起观察，一起求知</p>
    <h2>已公开问答</h2>
    <p class="sz-mobile-footnote">专家已答复、且提问人同意公开的问题。页面不含附件与提问人的个人会话内容。</p>
</section>
<c:choose>
    <c:when test="${empty publicQuestions}">
        <p class="sz-state sz-state-empty">暂无公开问答</p>
    </c:when>
    <c:otherwise>
        <nav aria-label="已公开问答列表">
            <c:forEach items="${publicQuestions}" var="q">
                <c:if test="${not empty q.firstReply}">
                <c:url var="qaDetailUrl" value="/mobile/qa/${q.id}"/>
                <a class="sz-mobile-qa-card" href="<c:out value='${qaDetailUrl}'/>">
                    <h3><c:out value="${q.title}"/></h3>
                    <p class="sz-mobile-qa-meta">
                        <c:if test="${not empty q.expertName}">答复专家：<c:out value="${q.expertName}"/></c:if>
                        <c:if test="${not empty q.answeredDate}"> · <c:out value="${q.answeredDate}"/></c:if>
                    </p>
                    <p class="sz-mobile-qa-excerpt">
                        <c:choose>
                            <c:when test="${not empty q.firstReply}"><c:out value="${q.firstReply}"/></c:when>
                            <c:otherwise>暂无答复内容</c:otherwise>
                        </c:choose>
                    </p>
                </a>
                </c:if>
            </c:forEach>
        </nav>
    </c:otherwise>
</c:choose>
