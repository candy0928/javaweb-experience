<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<section class="sz-public-section">
    <p class="sz-eyebrow">公众观察</p>
    <h1 class="sz-serif" style="font-size:clamp(30px,3vw,44px);margin:12px 0 10px">观察记录</h1>
    <p class="sz-hint">只展示经审核、且记录人选择公开的观察；精确位置不公开。</p>

    <c:choose>
        <c:when test="${empty observations}">
            <p class="sz-state sz-state-empty" style="margin-top:24px">暂无公开的观察记录</p>
        </c:when>
        <c:otherwise>
            <div class="sz-observation-list">
                <c:forEach items="${observations}" var="o">
                    <article class="sz-observation">
                        <div class="sz-observation-head">
                            <h2>
                                <c:choose>
                                    <c:when test="${not empty o.speciesName}"><c:out value="${o.speciesName}"/></c:when>
                                    <c:otherwise>待鉴定</c:otherwise>
                                </c:choose>
                            </h2>
                            <p class="sz-observation-date"><c:out value="${o.observedDate}"/></p>
                        </div>
                        <c:if test="${not empty o.speciesLatin}"><p class="sz-observation-latin"><c:out value="${o.speciesLatin}"/></p></c:if>
                        <ul class="sz-observation-meta">
                            <c:if test="${not empty o.habitat}"><li>生境：<c:out value="${o.habitat}"/></li></c:if>
                            <c:if test="${not empty o.quantity}"><li>数量：<c:out value="${o.quantity}"/></li></c:if>
                            <c:if test="${not empty o.observerName}"><li>记录人：<c:out value="${o.observerName}"/></li></c:if>
                            <c:if test="${not empty o.speciesId}">
                                <li><a href="${ctx}/species/${o.speciesId}">查看物种档案 →</a></li>
                            </c:if>
                        </ul>
                        <c:if test="${not empty o.description}">
                            <p class="sz-observation-desc"><c:out value="${o.description}"/></p>
                        </c:if>
                    </article>
                </c:forEach>
            </div>
        </c:otherwise>
    </c:choose>
</section>
