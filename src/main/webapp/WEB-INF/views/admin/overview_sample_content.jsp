<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:url var="backUrl" value="/admin/overview">
    <c:param name="category" value="${filter.category}"/>
    <c:param name="orgId" value="${filter.orgId}"/>
    <c:param name="areaId" value="${filter.areaId}"/>
    <c:param name="from" value="${filter.from}"/>
    <c:param name="to" value="${filter.to}"/>
</c:url>
<section class="sz-list-page">
    <header class="sz-page-heading">
        <div>
            <p class="sz-eyebrow">概览下钻</p>
            <h1>样本明细</h1>
        </div>
        <div class="sz-ov-meta">
            <p class="sz-ov-time">统计时间：<c:out value="${statTime}"/></p>
            <a class="sz-button" href="${backUrl}">← 返回概览（保留筛选）</a>
        </div>
    </header>

    <p class="sz-hint">
        当前条件：物种 <c:out value="${empty filter.speciesId ? '不限' : filter.speciesId}"/>
        · 分类 <c:out value="${empty filter.category ? '不限' : filter.category}"/>
        · 单位 <c:out value="${empty filter.orgId ? '不限' : filter.orgId}"/>
        · 作业区 <c:out value="${empty filter.areaId ? '不限' : filter.areaId}"/>
        · 介质 <c:out value="${empty filter.mediaType ? '不限' : (filter.mediaType eq 'AUDIO' ? '音频' : '图像')}"/>
        · 日期 <c:out value="${empty filter.from ? '不限' : filter.from}"/> ~ <c:out value="${empty filter.to ? '不限' : filter.to}"/>
    </p>

    <div class="sz-ov-cards sz-ov-cards-3">
        <article class="sz-ov-card">
            <p class="sz-ov-card-label">样本总数</p>
            <p class="sz-ov-card-value"><c:out value="${counts.total}"/></p>
            <p class="sz-ov-card-sub">图像 <c:out value="${counts.image}"/> · 音频 <c:out value="${counts.audio}"/></p>
        </article>
        <article class="sz-ov-card">
            <p class="sz-ov-card-label">待鉴定</p>
            <p class="sz-ov-card-value"><c:out value="${counts.unidentified}"/></p>
            <p class="sz-ov-card-sub">未确定物种的样本单列</p>
        </article>
        <article class="sz-ov-card">
            <p class="sz-ov-card-label">覆盖物种</p>
            <p class="sz-ov-card-value"><c:out value="${counts.coveredSpecies}"/></p>
            <p class="sz-ov-card-sub">按物种 ID 去重</p>
        </article>
    </div>

    <div class="sz-table-scroll" role="region" aria-label="样本明细，可横向滚动" tabindex="0">
        <table class="sz-table">
            <thead><tr>
                <th>样本 ID</th><th>物种</th><th>学名</th><th>介质</th><th>状态</th><th>来源</th><th>采集时间</th><th>单位</th><th>操作</th>
            </tr></thead>
            <tbody>
            <c:forEach items="${rows}" var="r">
                <tr>
                    <td><c:out value="${r.id}"/></td>
                    <td>
                        <c:choose>
                            <c:when test="${empty r.speciesName}">待鉴定</c:when>
                            <c:otherwise><a class="sz-text-link" href="${ctx}/species/${r.speciesId}"><c:out value="${r.speciesName}"/></a></c:otherwise>
                        </c:choose>
                    </td>
                    <td><c:out value="${r.latinName}"/></td>
                    <td><c:out value="${r.mediaType eq 'AUDIO' ? '音频' : '图像'}"/></td>
                    <td><c:out value="${r.sampleStatus}"/></td>
                    <td><c:out value="${r.sourceType eq 'IDENTIFY' ? '识别任务' : r.sourceType}"/></td>
                    <td><c:out value="${r.collectTime}"/></td>
                    <td><c:out value="${empty r.orgName ? '—' : r.orgName}"/></td>
                    <td>
                        <a class="sz-text-link" href="${ctx}/identify/task/${r.id}">样本详情</a>
                        <c:if test="${not empty r.speciesId}"><a class="sz-text-link" href="${ctx}/species/${r.speciesId}">物种介绍</a></c:if>
                    </td>
                </tr>
            </c:forEach>
            <c:if test="${empty rows}">
                <tr><td colspan="9" class="sz-state sz-state-empty">当前条件下没有样本。</td></tr>
            </c:if>
            </tbody>
        </table>
    </div>

    <nav class="sz-pagination" aria-label="分页">
        <span>共 <c:out value="${total}"/> 条，第 <c:out value="${pageNum}"/> / <c:out value="${totalPages}"/> 页</span>
        <c:url var="prevUrl" value="/admin/overview/sample">
            <c:param name="speciesId" value="${filter.speciesId}"/><c:param name="category" value="${filter.category}"/>
            <c:param name="orgId" value="${filter.orgId}"/><c:param name="areaId" value="${filter.areaId}"/>
            <c:param name="mediaType" value="${filter.mediaType}"/>
            <c:param name="from" value="${filter.from}"/><c:param name="to" value="${filter.to}"/>
            <c:param name="pageNum" value="${pageNum - 1}"/>
        </c:url>
        <c:url var="nextUrl" value="/admin/overview/sample">
            <c:param name="speciesId" value="${filter.speciesId}"/><c:param name="category" value="${filter.category}"/>
            <c:param name="orgId" value="${filter.orgId}"/><c:param name="areaId" value="${filter.areaId}"/>
            <c:param name="mediaType" value="${filter.mediaType}"/>
            <c:param name="from" value="${filter.from}"/><c:param name="to" value="${filter.to}"/>
            <c:param name="pageNum" value="${pageNum + 1}"/>
        </c:url>
        <c:choose>
            <c:when test="${pageNum > 1}"><a class="sz-button" href="${prevUrl}">上一页</a></c:when>
            <c:otherwise><button class="sz-button" disabled>上一页</button></c:otherwise>
        </c:choose>
        <c:choose>
            <c:when test="${pageNum < totalPages}"><a class="sz-button" href="${nextUrl}">下一页</a></c:when>
            <c:otherwise><button class="sz-button" disabled>下一页</button></c:otherwise>
        </c:choose>
    </nav>
</section>
