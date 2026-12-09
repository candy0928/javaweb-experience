<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<section class="sz-public-section">
    <a class="sz-text-link" href="${ctx}/qa/public">← 返回公开问答</a>
    <c:choose>
        <c:when test="${empty question}">
            <p class="sz-state sz-state-empty" style="margin-top:24px">该问答不存在或未公开</p>
        </c:when>
        <c:otherwise>
            <p class="sz-eyebrow" style="margin-top:18px">公开问答</p>
            <h1 class="sz-serif" style="font-size:clamp(28px,2.6vw,38px);margin:10px 0 12px"><c:out value="${question.title}"/></h1>
            <p class="sz-qa-meta">
                <c:if test="${not empty question.askerName}">提问人：<c:out value="${question.askerName}"/></c:if>
                <c:if test="${not empty question.expertName}"> · 答复专家：<c:out value="${question.expertName}"/></c:if>
                <c:if test="${not empty question.answeredDate}"> · <c:out value="${question.answeredDate}"/></c:if>
            </p>
            <c:if test="${not empty question.background}">
                <div class="sz-qa-block">
                    <h2>问题背景</h2>
                    <p><c:out value="${question.background}"/></p>
                </div>
            </c:if>
            <div class="sz-qa-block">
                <h2>专家答复</h2>
                <p><c:choose><c:when test="${not empty question.firstReply}"><c:out value="${question.firstReply}"/></c:when><c:otherwise>暂无答复内容</c:otherwise></c:choose></p>
            </div>
            <p class="sz-hint">本页不含附件与提问人个人会话内容。</p>
        </c:otherwise>
    </c:choose>
</section>
