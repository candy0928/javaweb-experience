<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<section class="sz-public-section">
    <p class="sz-eyebrow">知道 · 公开问答</p>
    <h1 class="sz-serif" style="font-size:clamp(30px,3vw,44px);margin:12px 0 10px">已公开问答</h1>
    <p class="sz-hint">仅展示提问人同意公开、且专家已答复的问题；个人会话不会出现在这里。</p>

    <c:choose>
        <c:when test="${empty questions}">
            <p class="sz-state sz-state-empty" style="margin-top:24px">暂无公开问答</p>
        </c:when>
        <c:otherwise>
            <div class="sz-qa-list">
                <c:forEach items="${questions}" var="q">
                    <article class="sz-qa-item">
                        <h2><a href="${ctx}/qa/public/${q.id}"><c:out value="${q.title}"/></a></h2>
                        <p class="sz-qa-meta">
                            <c:if test="${not empty q.expertName}">答复专家：<c:out value="${q.expertName}"/></c:if>
                            <c:if test="${not empty q.answeredDate}"> · <c:out value="${q.answeredDate}"/></c:if>
                        </p>
                        <p class="sz-qa-excerpt"><c:out value="${q.firstReply}"/></p>
                        <a class="sz-text-link" href="${ctx}/qa/public/${q.id}">查看完整答复 →</a>
                    </article>
                </c:forEach>
            </div>
        </c:otherwise>
    </c:choose>

    <p style="margin-top:28px">
        <a class="sz-button sz-button-primary" href="${ctx}/qa/session/list">登录后提出自己的问题</a>
    </p>
</section>
