<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.text.SimpleDateFormat,java.util.Date" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="listBasePath" value="/area/list" scope="request"/>
<c:set var="listFilterEnabled" value="true" scope="request"/>
<c:set var="listKeywordLabel" value="名称/编码" scope="request"/>
<c:set var="listFilters" value="${{'keyword': filterKeyword, 'status': filterStatus}}" scope="request"/>
<link rel="stylesheet" href="${ctx}/static/css/m7-glance.css?v=20261209e">
<script src="${ctx}/static/js/m7-list.js?v=20261209a" defer></script>
<section class="sz-panel sz-list-ui sz-list-page" id="area-list"
         data-list-ui
         data-object-label="作业区"
         data-can-delete="${canManage}"
         data-delete-reason="${canManage ? '删除前服务端会逐条检查是否还有分区、是否已被野外任务引用。' : '当前账号没有作业区管理权限（AREA），只能查看。'}"
         data-delete-url="${canManage ? ctx.concat('/area/api/batchDelete') : ''}"
         data-delete-impact="按《批量删除规范》：有分区或已被野外任务引用的作业区不能删除，只能停用；边界版本记录会保留。"
         data-total="${page.total}" data-page-num="${page.pageNum}" data-page-size="${page.pageSize}">

<div class="sz-entry-cards">
    <c:if test="${canManage}">
        <a class="sz-entry-card" href="${ctx}/area/map">
            <span class="sz-entry-card-text">新建区域</span>
            <img class="sz-entry-card-img" src="${ctx}/static/img/m7/card-area.jpg" alt="" loading="lazy" width="118" height="70">
        </a>
    </c:if>
    <a class="sz-entry-card" href="${ctx}/area/overview">
        <span class="sz-entry-card-text">区域地图</span>
        <img class="sz-entry-card-img" src="${ctx}/static/img/m7/card-site.jpg" alt="" loading="lazy" width="118" height="70">
    </a>
    <button type="button" class="sz-entry-card" data-filter-toggle
            aria-expanded="${(empty filterKeyword and empty filterStatus) ? 'false' : 'true'}">
        <span class="sz-entry-card-text">筛选查询</span>
        <img class="sz-entry-card-img" src="${ctx}/static/img/m7/card-search.jpg" alt="" loading="lazy" width="118" height="70">
    </button>
</div>

<p class="sz-list-stats">
    当前筛选结果：共 <strong>${page.total}</strong> 条 ｜ 第 <strong>${page.total == 0 ? 0 : page.pageNum}</strong> / <strong>${page.totalPages}</strong> 页
    <span class="sz-list-stats-time">统计时间：<%= new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()) %></span>
</p>

<%-- 筛选：直接 GET 提交，服务端渲染，不依赖 JS；默认收起，点「筛选查询」展开 --%>
<form class="sz-list-filters" method="get" action="${ctx}/area/list" role="search" aria-label="作业区筛选"
      data-filter-panel ${(empty filterKeyword and empty filterStatus) ? 'hidden' : ''}>
    <div class="sz-filter-field">
        <label class="sz-search-label">名称/编码
            <input class="sz-field" type="search" name="keyword" maxlength="50"
                   value="<c:out value='${filterKeyword}'/>" placeholder="WA-… 或区域名称">
        </label>
    </div>
    <div class="sz-filter-field">
        <label class="sz-search-label">状态
            <select class="sz-field" name="status">
                <option value="">全部状态</option>
                <option value="ACTIVE" ${filterStatus == 'ACTIVE' ? 'selected' : ''}>启用</option>
                <option value="DISABLED" ${filterStatus == 'DISABLED' ? 'selected' : ''}>停用</option>
            </select>
        </label>
    </div>
    <input type="hidden" name="pageNum" value="1">
    <input type="hidden" name="pageSize" value="${page.pageSize}">
    <div class="sz-filter-actions">
        <button type="submit" class="sz-button sz-button-primary">查询</button>
        <a class="sz-button" href="${ctx}/area/list" data-list-reset>重置</a>
    </div>
</form>

<div class="sz-table-scroll" role="region" aria-label="列表，可横向滚动" tabindex="0"><table class="sz-table sz-wide-table">
    <thead>
    <tr>
        <th class="sz-check-column"><input type="checkbox" data-list-all aria-label="全选本页"></th>
        <th>名称</th>
        <th>编码</th>
        <th>层级</th>
        <th>所属项目</th>
        <th>面积</th>
        <th>状态</th>
        <th class="sz-actions-column">操作</th>
    </tr>
    </thead>
    <tbody>
    <c:forEach items="${page.list}" var="a">
        <tr>
            <td><input type="checkbox" data-list-row value="${a.id}" aria-label="选择作业区编号${a.id}"></td>
            <td>
                <%-- 分区向右缩进，一眼能看出层级关系 --%>
                <c:if test="${a.nodeType == 'ZONE'}">&nbsp;&nbsp;&nbsp;&nbsp;└ </c:if>
                <c:out value="${a.areaName}"/>
            </td>
            <td><code><c:out value="${a.areaCode}"/></code></td>
            <td><c:out value="${a.nodeTypeLabel}"/></td>
            <td>
                <c:choose>
                    <c:when test="${empty a.projectName}">-</c:when>
                    <c:otherwise><c:out value="${a.projectName}"/></c:otherwise>
                </c:choose>
            </td>
            <td><c:out value="${a.areaSizeText}"/></td>
            <td><c:out value="${a.statusLabel}"/></td>
            <td class="sz-actions-column">
                <c:choose>
                    <c:when test="${canManage}">
                        <a class="sz-button" href="${ctx}/area/edit?id=${a.id}" title="改名称、重画边界，版本号加一">编辑</a>
                        <c:if test="${a.nodeType == 'AREA'}">
                            <a class="sz-button" href="${ctx}/area/zone/new?parentId=${a.id}"
                               title="在这个区域里画一个分区；边界必须落在区域内，编码自动生成 ${a.areaCode}-Zn">建分区</a>
                        </c:if>
                        <button type="button" class="sz-button" data-area-status="${a.id}"
                                data-area-target="${a.status == 'ACTIVE' ? 'INACTIVE' : 'ACTIVE'}"
                                title="${a.status == 'ACTIVE' ? '停用后不能再建新任务，历史任务保留' : '重新启用该作业区'}">
                            ${a.status == 'ACTIVE' ? '停用' : '启用'}
                        </button>
                        <button type="button" class="sz-button sz-button-danger" data-list-delete-one="${a.id}"
                                title="逻辑删除；有分区或已被任务引用时会拒绝">删除</button>
                    </c:when>
                    <c:otherwise>
                        <span class="sz-count">只读</span>
                    </c:otherwise>
                </c:choose>
            </td>
        </tr>
    </c:forEach>
    <c:if test="${empty page.list}">
        <tr><td colspan="8" class="sz-state sz-state-empty">暂无作业区<c:if test="${canManage}"><a class="sz-button sz-button-primary" href="${ctx}/area/map">新建区域</a></c:if></td></tr>
    </c:if>
    </tbody>
</table></div>

<div id="list-selection">
    <jsp:include page="/WEB-INF/views/common/list-toolbar.jsp"><jsp:param name="part" value="selection"/></jsp:include>
</div>

<jsp:include page="/WEB-INF/views/common/list-toolbar.jsp"><jsp:param name="part" value="pager"/></jsp:include>
<div class="sz-state sz-state-loading" role="status" hidden>正在加载列表…</div><div class="sz-state sz-state-error" role="alert" hidden>列表加载失败，请刷新重试。</div>
</section>
