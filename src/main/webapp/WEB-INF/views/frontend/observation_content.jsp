<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<section class="sz-public-section">
    <p class="sz-eyebrow">公众观察</p>
    <c:choose>
        <c:when test="${not empty focusSpecies}">
            <h1 class="sz-serif" style="font-size:clamp(30px,3vw,44px);margin:12px 0 8px">
                <c:out value="${focusSpecies.nameCn}"/> · 观察记录
            </h1>
            <p class="sz-observation-latin" style="margin:0 0 6px"><c:out value="${focusSpecies.nameLatin}"/></p>
            <p class="sz-hint">
                <a class="sz-text-link" href="${ctx}/species/${focusSpecies.id}">← 返回物种档案</a>
                <span style="margin-left:14px">只显示经审核且记录人选择公开的观察；精确位置不公开。</span>
            </p>
        </c:when>
        <c:otherwise>
            <h1 class="sz-serif" style="font-size:clamp(30px,3vw,44px);margin:12px 0 10px">观察记录</h1>
            <p class="sz-hint">只展示经审核、且记录人选择公开的观察；精确位置不公开。</p>
        </c:otherwise>
    </c:choose>

    <c:choose>
        <c:when test="${empty observations}">
            <p class="sz-state sz-state-empty" style="margin-top:24px">
                <c:choose>
                    <c:when test="${not empty focusSpecies}">该物种暂无公开的观察记录</c:when>
                    <c:otherwise>暂无公开的观察记录</c:otherwise>
                </c:choose>
            </p>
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
                            <li>状态：已审核公开</li>
                        </ul>

                        <c:if test="${not empty o.description}">
                            <p class="sz-observation-desc"><c:out value="${o.description}"/></p>
                        </c:if>

                        <%-- 该条观察绑定的样本：图片放大、音频可播放 --%>
                        <c:if test="${not empty o.media}">
                            <div class="sz-observation-media">
                                <c:forEach items="${o.media}" var="m">
                                    <c:choose>
                                        <c:when test="${m.mediaType eq 'AUDIO'}">
                                            <div class="sz-observation-audio">
                                                <p class="sz-media-label">声音样本 · <c:out value="${m.originalName}"/></p>
                                                <audio controls preload="metadata"
                                                       src="${ctx}/observations/${o.id}/media/${m.sampleId}"></audio>
                                            </div>
                                        </c:when>
                                        <c:otherwise>
                                            <a class="sz-observation-photo" href="${ctx}/observations/${o.id}/media/${m.sampleId}" target="_blank" rel="noopener">
                                                <img src="${ctx}/observations/${o.id}/media/${m.sampleId}"
                                                     alt="<c:out value='${m.originalName}'/>" loading="lazy">
                                            </a>
                                        </c:otherwise>
                                    </c:choose>
                                </c:forEach>
                            </div>
                        </c:if>
                        <c:if test="${empty o.media}">
                            <p class="sz-observation-desc" style="color:var(--color-muted)">本条观察未附影像或音频。</p>
                        </c:if>

                        <c:if test="${not empty o.speciesId and empty focusSpecies}">
                            <p style="margin-top:12px"><a class="sz-text-link" href="${ctx}/species/${o.speciesId}">查看物种档案 →</a></p>
                        </c:if>
                    </article>
                </c:forEach>
            </div>
        </c:otherwise>
    </c:choose>
</section>
