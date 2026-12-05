<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<section class="sz-public-section">
    <p class="sz-eyebrow">森知公告</p>
    <h1 class="sz-serif" style="font-size:clamp(30px,3vw,44px);margin:12px 0 10px">平台公告</h1>
    <p class="sz-hint">这里发布平台维护、数据更新与活动通知。</p>

    <c:choose>
        <c:when test="${empty announcements}">
            <p class="sz-state sz-state-empty" style="margin-top:24px">暂无公告</p>
        </c:when>
        <c:otherwise>
            <div class="sz-announcement-list">
                <c:forEach items="${announcements}" var="a">
                    <article class="sz-announcement">
                        <p class="sz-announcement-date"><c:out value="${a.publishDate}"/></p>
                        <h2><c:out value="${a.title}"/></h2>
                        <p class="sz-announcement-body"><c:out value="${a.content}"/></p>
                    </article>
                </c:forEach>
            </div>
        </c:otherwise>
    </c:choose>
</section>
