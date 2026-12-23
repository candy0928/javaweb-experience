<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<link rel="stylesheet" href="${ctx}/static/css/m5-question.css?v=20261223b">
<section class="sz-public-section m5-hub">
    <h1 class="sz-serif" style="font-size:clamp(32px,3.2vw,46px);margin:14px 0 12px">专家问答</h1>
    <p style="color:var(--color-muted);font-size:18px;line-height:2;max-width:760px">
        草木虫鱼，若有未明，且请专家共鉴。
    </p>

    <ul class="sz-preview-points" style="margin-top:20px">
        <li>提交问题</li><li>管理员分派</li><li>专家答复</li><li>补充材料</li>
    </ul>

    <div class="sz-preview-actions" style="margin:8px 0 10px">
        <c:choose>
            <c:when test="${empty loginUser}">
                <button class="sz-button sz-button-primary" type="button" data-auth-open="login">登录后提问</button>
            </c:when>
            <c:when test="${canAsk}">
                <a class="sz-button sz-button-primary" href="${ctx}/expert/question/new">提出我的问题</a>
            </c:when>
            <c:otherwise>
                <span class="sz-hint">当前账号没有提问权限</span>
            </c:otherwise>
        </c:choose>
        <a class="sz-text-link" href="${ctx}/species/list">先逛逛物种图鉴 →</a>
    </div>

    <section class="sz-preview-qa" aria-label="已公开问答" style="margin-top:26px">
        <h2>已公开问答</h2>
        <c:choose>
            <c:when test="${empty publicQuestions}">
                <p class="sz-state sz-state-empty" style="margin-top:16px">暂无公开问答</p>
            </c:when>
            <c:otherwise>
                <div class="sz-qa-list">
                    <c:forEach items="${publicQuestions}" var="q">
                        <article class="sz-qa-item">
                            <h3><c:out value="${q.title}"/></h3>
                            <p class="sz-qa-meta">
                                <c:if test="${not empty q.expertName}">答复专家：<c:out value="${q.expertName}"/></c:if>
                                <c:if test="${not empty q.answeredDate}"> · <c:out value="${q.answeredDate}"/></c:if>
                            </p>
                            <p class="sz-qa-excerpt">
    <c:choose>
        <c:when test="${not empty q.firstReply}"><c:out value="${q.firstReply}"/></c:when>
        <c:otherwise>暂无答复内容</c:otherwise>
    </c:choose>
</p>
                        </article>
                    </c:forEach>
                </div>
            </c:otherwise>
        </c:choose>
    </section>
</section>
