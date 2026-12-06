<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<section class="sz-panel">
    <p class="sz-eyebrow">知识条目 · <c:out value="${entity.entityType}"/></p>
    <h1 class="sz-serif" style="margin:10px 0 14px"><c:out value="${entity.name}"/></h1>
    <p class="sz-source-note">
        <c:if test="${not empty entity.source}">来源：<c:out value="${entity.source}"/></c:if>
        <c:if test="${not empty entity.createTime}"> · 录入时间：<fmt:formatDate value="${entity.createTime}" pattern="yyyy-MM-dd" timeZone="Asia/Shanghai"/></c:if>
    </p>
    <p style="line-height:2;color:var(--color-text)"><c:out value="${entity.intro}" default="暂无条目说明。"/></p>

    <c:if test="${not empty species}">
        <h2 style="margin-top:22px">关联物种</h2>
        <p><a class="sz-text-link" href="${ctx}/species/${species.id}"><c:out value="${species.nameCn}"/> · <c:out value="${species.nameLatin}"/> →</a></p>
    </c:if>

    <c:if test="${not empty related}">
        <h2 style="margin-top:22px">同主题条目</h2>
        <ul>
            <c:forEach items="${related}" var="r">
                <li><a class="sz-text-link" href="${ctx}/knowledge/${r.id}"><c:out value="${r.name}"/></a></li>
            </c:forEach>
        </ul>
    </c:if>

    <p style="margin-top:24px"><a class="sz-text-link" href="${ctx}/species/list">← 返回物种图鉴</a></p>
</section>
