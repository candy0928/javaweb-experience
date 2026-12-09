<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.text.SimpleDateFormat,java.util.Date" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="listBasePath" value="/admin/site/list" scope="request"/>
<c:set var="listFilterEnabled" value="true" scope="request"/>
<c:set var="listKeywordLabel" value="编号/名称" scope="request"/>
<c:set var="listFilters" value="${{'keyword': filterKeyword, 'areaId': filterAreaId, 'orgId': filterOrgId}}" scope="request"/>

<link rel="stylesheet" href="${ctx}/static/css/m7-glance.css?v=20261209e">
<script src="${ctx}/static/js/m7-list.js?v=20261209a" defer></script>
<section class="sz-panel sz-list-ui sz-list-page" id="site-list"
         data-list-ui
         data-object-label="样点"
         data-can-delete="${canManage}"
         data-delete-url="${canManage ? ctx.concat('/api/site/batchDelete') : ''}"
         data-delete-reason="${canManage ? '逐条校验：被观察记录引用过的样点会被拒绝删除。' : '当前账号没有样点管理权限（AREA），只能查看。'}"
         data-delete-impact="按《批量删除规范》：被观察记录引用过的样点不能删除，失败记录会逐条列出原因。"
         data-total="${page.total}" data-page-num="${page.pageNum}" data-page-size="${page.pageSize}"
         data-ctx="${ctx}"
         data-single-delete-url="${ctx}/api/site/delete">

<div class="sz-entry-cards">
    <c:if test="${canManage}">
        <a class="sz-entry-card" href="${ctx}/admin/site/new">
            <span class="sz-entry-card-text">新建样点</span>
            <img class="sz-entry-card-img" src="${ctx}/static/img/m7/card-site.jpg" alt="" loading="lazy" width="118" height="70">
        </a>
    </c:if>
    <a class="sz-entry-card" href="${ctx}/admin/site/overview">
        <span class="sz-entry-card-text">区域地图</span>
        <img class="sz-entry-card-img" src="${ctx}/static/img/m7/card-area.jpg" alt="" loading="lazy" width="118" height="70">
    </a>
    <button type="button" class="sz-entry-card" data-filter-toggle
            aria-expanded="${(empty filterKeyword and empty filterAreaId) ? 'false' : 'true'}">
        <span class="sz-entry-card-text">筛选查询</span>
        <img class="sz-entry-card-img" src="${ctx}/static/img/m7/card-search.jpg" alt="" loading="lazy" width="118" height="70">
    </button>
</div>

<p class="sz-list-stats">
    当前筛选结果：共 <strong>${page.total}</strong> 条 ｜ 第 <strong>${page.total == 0 ? 0 : page.pageNum}</strong> / <strong>${page.totalPages}</strong> 页
    <c:if test="${!canManage}">
        <details class="sz-tip">
            <summary aria-label="说明">i</summary>
            <div class="sz-tip-body">
                <p>当前账号没有作业区权限（AREA），只能查看样点。</p>
            </div>
        </details>
    </c:if>
    <span class="sz-list-stats-time">统计时间：<%= new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()) %></span>
</p>

<%-- 区域筛选：直接 GET 提交，服务端渲染，不依赖 JS；默认收起，点「筛选查询」展开 --%>
<form class="sz-list-filters" method="get" action="${ctx}/admin/site/list" role="search" aria-label="样点筛选"
      data-filter-panel<c:if test="${empty filterKeyword and empty filterAreaId}"> hidden</c:if>>
    <div class="sz-filter-field">
        <label class="sz-search-label">所属区域
            <select class="sz-field" name="areaId">
                <option value="">全部区域</option>
                <c:forEach items="${areas}" var="a">
                    <option value="${a.id}" ${a.id == filterAreaId ? 'selected' : ''}>
                        <c:out value="${a.areaCode}"/> · <c:out value="${a.areaName}"/>
                    </option>
                </c:forEach>
            </select>
        </label>
    </div>
    <div class="sz-filter-field">
        <label class="sz-search-label">编号/名称
            <input class="sz-field" type="search" name="keyword" maxlength="50"
                   value="<c:out value='${filterKeyword}'/>" placeholder="SS-… 或 样点名称">
        </label>
    </div>
    <input type="hidden" name="pageNum" value="1">
    <input type="hidden" name="pageSize" value="${page.pageSize}">
    <div class="sz-filter-actions">
        <button type="submit" class="sz-button sz-button-primary">查询</button>
        <a class="sz-button" href="${ctx}/admin/site/list" data-list-reset>重置</a>
    </div>
</form>

<div class="sz-table-scroll" role="region" aria-label="样点列表，可横向滚动" tabindex="0">
    <table class="sz-table sz-wide-table">
        <thead>
        <tr>
            <th class="sz-check-column"><input type="checkbox" data-list-all aria-label="全选本页"></th>
            <th>编号</th>
            <th>样点名称</th>
            <th>所属区域</th>
            <th>经纬度 (WGS84)</th>
            <th>海拔(m)</th>
            <th>生境</th>
            <th class="sz-actions-column">操作</th>
        </tr>
        </thead>
        <tbody>
        <c:forEach items="${page.list}" var="s">
            <tr>
                <td><input type="checkbox" data-list-row value="${s.id}" aria-label="选择样点${s.id}"></td>
                <td><code><c:out value="${s.siteCode}"/></code></td>
                <td><c:out value="${s.siteName}"/></td>
                <td><c:out value="${s.areaName}"/></td>
                <td class="sz-coord-cell">
                    <c:out value="${s.lng}"/><br>
                    <c:out value="${s.lat}"/>
                </td>
                <td>
                    <c:choose>
                        <c:when test="${empty s.elevation}">-</c:when>
                        <c:otherwise><c:out value="${s.elevation}"/></c:otherwise>
                    </c:choose>
                </td>
                <td>
                    <c:choose>
                        <c:when test="${empty s.habitat}">-</c:when>
                        <c:otherwise><c:out value="${s.habitat}"/></c:otherwise>
                    </c:choose>
                </td>
                <td class="sz-actions-column">
                    <c:choose>
                        <c:when test="${canManage}">
                            <a class="sz-button" href="${ctx}/admin/site/edit?id=${s.id}">编辑</a>
                            <button type="button" class="sz-button" data-site-delete="${s.id}"
                                    title="有观察记录引用时会被拒绝">删除</button>
                        </c:when>
                        <c:otherwise><span class="sz-count">只读</span></c:otherwise>
                    </c:choose>
                </td>
            </tr>
        </c:forEach>
        <c:if test="${empty page.list}">
            <tr><td colspan="8" class="sz-state sz-state-empty">
                <c:choose>
                    <c:when test="${not empty filterKeyword or not empty filterAreaId}">没有符合条件的样点</c:when>
                    <c:otherwise>暂无样点<c:if test="${canManage}"><a class="sz-button sz-button-primary" href="${ctx}/admin/site/new">新建样点</a></c:if></c:otherwise>
                </c:choose>
            </td></tr>
        </c:if>
        </tbody>
    </table>
</div>

<jsp:include page="/WEB-INF/views/common/list-toolbar.jsp"><jsp:param name="part" value="selection"/></jsp:include>
<jsp:include page="/WEB-INF/views/common/list-toolbar.jsp"><jsp:param name="part" value="pager"/></jsp:include>
<div class="sz-state sz-state-error" id="siteError" role="alert" hidden></div>
</section>
