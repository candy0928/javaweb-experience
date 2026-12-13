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
<section class="sz-sample-page">
    <div class="sz-sample-head">
        <div class="sz-sample-chips">
            <span class="sz-sample-chip"><b>物种</b><c:out value="${empty filter.speciesId ? '不限' : filter.speciesId}"/></span>
            <span class="sz-sample-chip"><b>分类</b><c:choose><c:when test="${filter.category eq 'ANIMAL'}">动物</c:when><c:when test="${filter.category eq 'PLANT'}">植物</c:when><c:otherwise>不限</c:otherwise></c:choose></span>
            <span class="sz-sample-chip"><b>单位</b><c:out value="${empty filter.orgId ? '不限' : filter.orgId}"/></span>
            <span class="sz-sample-chip"><b>作业区</b><c:out value="${empty filter.areaId ? '不限' : filter.areaId}"/></span>
            <span class="sz-sample-chip"><b>介质</b><c:choose><c:when test="${filter.mediaType eq 'AUDIO'}">音频</c:when><c:when test="${filter.mediaType eq 'IMAGE'}">图像</c:when><c:otherwise>不限</c:otherwise></c:choose></span>
            <span class="sz-sample-chip"><b>日期</b><c:out value="${empty filter.from ? '不限' : filter.from}"/> ~ <c:out value="${empty filter.to ? '不限' : filter.to}"/></span>
        </div>
        <div class="sz-sample-head-actions">
            <span class="sz-sample-time">统计时间：<c:out value="${statTime}"/></span>
            <a class="sz-button" href="${backUrl}">← 返回概览（保留筛选）</a>
        </div>
    </div>

    <div class="sz-sample-cards">
        <article class="sz-sample-card"><p>样本总数</p><strong><c:out value="${counts.total}"/></strong><small>图像 <c:out value="${counts.image}"/> · 音频 <c:out value="${counts.audio}"/></small></article>
        <article class="sz-sample-card"><p>待鉴定</p><strong><c:out value="${counts.unidentified}"/></strong><small>未确定物种的样本单列</small></article>
        <article class="sz-sample-card"><p>覆盖物种</p><strong><c:out value="${counts.coveredSpecies}"/></strong><small>按物种 ID 去重</small></article>
    </div>

    <section class="sz-sample-panel">
        <div class="sz-sample-panel-head">
            <h2>样本清单</h2>
            <span>共 <b><c:out value="${total}"/></b> 条 · 第 <c:out value="${pageNum}"/> / <c:out value="${totalPages}"/> 页</span>
        </div>
        <div class="sz-sample-table-wrap">
            <table class="sz-sample-table">
                <thead><tr><th>样本 ID</th><th>物种</th><th>学名</th><th>介质</th><th>状态</th><th>来源</th><th>采集时间</th><th>单位</th><th>操作</th></tr></thead>
                <tbody>
                <c:forEach items="${rows}" var="r">
                    <tr>
                        <td><c:out value="${r.id}"/></td>
                        <td><c:choose><c:when test="${empty r.speciesName}"><span class="sz-sample-pending">待鉴定</span></c:when><c:otherwise><a class="sz-sample-species" href="${ctx}/species/${r.speciesId}"><c:out value="${r.speciesName}"/></a></c:otherwise></c:choose></td>
                        <td class="sz-sample-latin"><c:out value="${r.latinName}"/></td>
                        <td><span class="sz-sample-media">${r.mediaType eq 'AUDIO' ? '音频' : '图像'}</span></td>
                        <td><c:out value="${r.sampleStatus}"/></td>
                        <td><c:out value="${r.sourceType eq 'IDENTIFY' ? '识别任务' : r.sourceType}"/></td>
                        <td><c:out value="${r.collectTime}"/></td>
                        <td><c:out value="${empty r.orgName ? '—' : r.orgName}"/></td>
                        <td class="sz-sample-actions"><a href="${ctx}/identify/task/${r.id}">样本详情</a><c:if test="${not empty r.speciesId}"><a href="${ctx}/species/${r.speciesId}">物种介绍</a></c:if></td>
                    </tr>
                </c:forEach>
                <c:if test="${empty rows}"><tr><td colspan="9" class="sz-sample-empty">当前条件下没有样本。</td></tr></c:if>
                </tbody>
            </table>
        </div>
        <nav class="sz-sample-pager" aria-label="分页">
            <span>共 <c:out value="${total}"/> 条，第 <c:out value="${pageNum}"/> / <c:out value="${totalPages}"/> 页</span>
            <c:url var="prevUrl" value="/admin/overview/sample">
                <c:param name="speciesId" value="${filter.speciesId}"/><c:param name="category" value="${filter.category}"/>
                <c:param name="orgId" value="${filter.orgId}"/><c:param name="areaId" value="${filter.areaId}"/>
                <c:param name="mediaType" value="${filter.mediaType}"/><c:param name="from" value="${filter.from}"/><c:param name="to" value="${filter.to}"/>
                <c:param name="pageNum" value="${pageNum - 1}"/>
            </c:url>
            <c:url var="nextUrl" value="/admin/overview/sample">
                <c:param name="speciesId" value="${filter.speciesId}"/><c:param name="category" value="${filter.category}"/>
                <c:param name="orgId" value="${filter.orgId}"/><c:param name="areaId" value="${filter.areaId}"/>
                <c:param name="mediaType" value="${filter.mediaType}"/><c:param name="from" value="${filter.from}"/><c:param name="to" value="${filter.to}"/>
                <c:param name="pageNum" value="${pageNum + 1}"/>
            </c:url>
            <div class="sz-sample-pager-btns">
                <c:choose><c:when test="${pageNum > 1}"><a class="sz-button" href="${prevUrl}">上一页</a></c:when><c:otherwise><button class="sz-button" disabled>上一页</button></c:otherwise></c:choose>
                <c:choose><c:when test="${pageNum < totalPages}"><a class="sz-button" href="${nextUrl}">下一页</a></c:when><c:otherwise><button class="sz-button" disabled>下一页</button></c:otherwise></c:choose>
            </div>
        </nav>
    </section>
</section>
