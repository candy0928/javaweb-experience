<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.text.SimpleDateFormat,java.util.Date" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="listBasePath" value="/admin/project/list" scope="request"/>
<c:set var="listFilterEnabled" value="true" scope="request"/>
<c:set var="listKeywordLabel" value="编号/名称" scope="request"/>
<c:set var="listStatusOptions" value="${statusOptions}" scope="request"/>
<c:set var="listFilters" value="${{'keyword': filterKeyword, 'orgId': filterOrgId, 'status': filterStatus}}" scope="request"/>

<link rel="stylesheet" href="${ctx}/static/css/m7-glance.css?v=20261209a">
<script src="${ctx}/static/js/m7-list.js?v=20261209a" defer></script>
<%-- 本页专用小样式：只画状态标签，不动成员3 的 base.css --%>
<style>
    .sz-badge { display: inline-block; padding: 2px 8px; border-radius: 8px; font-size: 12px; line-height: 18px; }
    .sz-badge-ok { background: #e8f5f1; color: #102d27; }
    .sz-badge-muted { background: #f2f5f4; color: #6b7a75; }
</style>

<section class="sz-panel sz-list-ui sz-list-page" id="project-list"
         data-list-ui
         data-object-label="项目"
         data-can-delete="${canManage}"
         data-delete-url="${canManage ? ctx.concat('/api/project/batchDelete') : ''}"
         data-delete-reason="${canManage ? '逐条校验：有野外任务的项目会被拒绝删除，可改用停用。' : '当前账号没有项目管理权限，只能查看。'}"
         data-delete-impact="按《批量删除规范》：有野外任务的项目不能删除，失败记录会逐条列出原因。"
         data-total="${page.total}" data-page-num="${page.pageNum}" data-page-size="${page.pageSize}"
         data-ctx="${ctx}"
         data-status-url="${ctx}/api/project/status"
         data-single-delete-url="${ctx}/api/project/delete">

<div class="sz-entry-cards">
    <c:if test="${canManage}">
        <a class="sz-entry-card" href="${ctx}/admin/project/new">
            <span class="sz-entry-card-text">新建项目</span>
            <img class="sz-entry-card-img" src="${ctx}/static/img/m7/card-project.jpg" alt="" loading="lazy" width="118" height="70">
        </a>
    </c:if>
    <a class="sz-entry-card" href="${ctx}/field/tasks">
        <span class="sz-entry-card-text">野外任务</span>
        <img class="sz-entry-card-img" src="${ctx}/static/img/m7/card-site.jpg" alt="" loading="lazy" width="118" height="70">
    </a>
    <button type="button" class="sz-entry-card" data-filter-toggle
            aria-expanded="${(empty filterKeyword and empty filterStatus and empty filterOrgId) ? 'false' : 'true'}">
        <span class="sz-entry-card-text">筛选查询</span>
        <img class="sz-entry-card-img" src="${ctx}/static/img/m7/card-search.jpg" alt="" loading="lazy" width="118" height="70">
    </button>
</div>

<p class="sz-list-stats">
    当前筛选结果：共 <strong>${page.total}</strong> 条 ｜ 第 <strong>${page.total == 0 ? 0 : page.pageNum}</strong> / <strong>${page.totalPages}</strong> 页
    <c:if test="${not empty scopeOrgId}">
        <details class="sz-tip">
            <summary aria-label="说明">i</summary>
            <div class="sz-tip-body">
                <p>当前账号是单位管理员，列表只显示本单位的项目，新建项目只能挂在本单位下。</p>
            </div>
        </details>
    </c:if>
    <span class="sz-list-stats-time">统计时间：<%= new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()) %></span>
</p>

<%-- 承担单位筛选：GET 直提，服务端渲染；默认收起，点「筛选查询」展开 --%>
<form class="sz-list-filters" method="get" action="${ctx}/admin/project/list" role="search" aria-label="项目筛选"
      data-filter-panel<c:if test="${empty filterKeyword and empty filterStatus and empty filterOrgId}"> hidden</c:if>>
    <div class="sz-filter-field">
        <label class="sz-search-label">承担单位
            <select class="sz-field" name="orgId">
                <%-- 单位管理者只有自己一个单位，不再给「全部单位」选项 --%>
                <c:if test="${empty scopeOrgId}">
                    <option value="">全部单位</option>
                </c:if>
                <c:forEach items="${orgs}" var="o">
                    <option value="${o.id}" ${o.id == filterOrgId ? 'selected' : ''}>
                        <c:out value="${o.name}"/>
                    </option>
                </c:forEach>
            </select>
        </label>
    </div>
    <div class="sz-filter-field">
        <label class="sz-search-label">状态
            <select class="sz-field" name="status">
                <option value="">全部状态</option>
                <c:forEach items="${statusOptions}" var="s">
                    <option value="${s.key}" ${s.key == filterStatus ? 'selected' : ''}>
                        <c:out value="${s.value}"/>
                    </option>
                </c:forEach>
            </select>
        </label>
    </div>
    <div class="sz-filter-field">
        <label class="sz-search-label">编号/名称
            <input class="sz-field" type="search" name="keyword" maxlength="50"
                   value="<c:out value='${filterKeyword}'/>" placeholder="PRJ-2026-… 或 项目名">
        </label>
    </div>
    <input type="hidden" name="pageNum" value="1">
    <input type="hidden" name="pageSize" value="${page.pageSize}">
    <div class="sz-filter-actions">
        <button type="submit" class="sz-button sz-button-primary">查询</button>
        <a class="sz-button" href="${ctx}/admin/project/list" data-list-reset>重置</a>
    </div>
</form>

<div class="sz-table-scroll" role="region" aria-label="项目列表，可横向滚动" tabindex="0">
    <table class="sz-table sz-wide-table">
        <thead>
        <tr>
            <th class="sz-check-column"><input type="checkbox" data-list-all aria-label="全选本页"></th>
            <th>项目编号</th>
            <th>项目名称</th>
            <th>承担单位</th>
            <th>负责人</th>
            <th>起止日期</th>
            <th>作业区</th>
            <th>野外任务</th>
            <th>状态</th>
            <th>创建时间</th>
            <th class="sz-actions-column">操作</th>
        </tr>
        </thead>
        <tbody>
        <c:forEach items="${page.list}" var="p">
            <tr>
                <td><input type="checkbox" data-list-row value="${p.id}" aria-label="选择项目${p.id}"></td>
                <td><code><c:out value="${p.projectCode}"/></code></td>
                <td><c:out value="${p.projectName}"/></td>
                <td><c:out value="${p.orgName}"/></td>
                <td>
                    <c:choose>
                        <c:when test="${empty p.leaderName}"><span class="sz-count">未指定</span></c:when>
                        <c:otherwise><c:out value="${p.leaderName}"/></c:otherwise>
                    </c:choose>
                </td>
                <td>
                    <c:choose>
                        <c:when test="${empty p.startDate and empty p.endDate}">-</c:when>
                        <c:otherwise>
                            <fmt:formatDate value="${p.startDate}" pattern="yyyy-MM-dd"/>
                            ~
                            <fmt:formatDate value="${p.endDate}" pattern="yyyy-MM-dd"/>
                        </c:otherwise>
                    </c:choose>
                </td>
                <td><c:out value="${p.areaCount}"/> 个</td>
                <td>
                    <c:choose>
                        <c:when test="${p.taskCount > 0}">
                            <c:out value="${p.taskCount}"/> 个
                        </c:when>
                        <c:otherwise><span class="sz-count">0</span></c:otherwise>
                    </c:choose>
                </td>
                <td>
                    <span class="sz-badge ${p.status == 'ACTIVE' ? 'sz-badge-ok' : 'sz-badge-muted'}">
                        <c:out value="${p.statusLabel}"/>
                    </span>
                </td>
                <td><fmt:formatDate value="${p.createTime}" pattern="yyyy-MM-dd HH:mm" timeZone="Asia/Shanghai"/></td>
                <td class="sz-actions-column">
                    <c:choose>
                        <c:when test="${canManage}">
                            <a class="sz-button" href="${ctx}/admin/project/edit?id=${p.id}">编辑</a>
                            <c:choose>
                                <c:when test="${p.status == 'ACTIVE'}">
                                    <button type="button" class="sz-button" data-project-status="${p.id}"
                                            data-target-status="INACTIVE"
                                            title="有野外任务时会被拒绝">停用</button>
                                </c:when>
                                <c:otherwise>
                                    <button type="button" class="sz-button" data-project-status="${p.id}"
                                            data-target-status="ACTIVE">启用</button>
                                </c:otherwise>
                            </c:choose>
                            <button type="button" class="sz-button" data-project-delete="${p.id}"
                                    title="有野外任务时会被拒绝，改用停用">删除</button>
                        </c:when>
                        <c:otherwise><span class="sz-count">只读</span></c:otherwise>
                    </c:choose>
                </td>
            </tr>
        </c:forEach>
        <c:if test="${empty page.list}">
            <tr><td colspan="11" class="sz-state sz-state-empty">
                <c:choose>
                    <c:when test="${not empty filterKeyword or not empty filterStatus or not empty filterOrgId}">没有符合条件的项目</c:when>
                    <c:otherwise>暂无项目<c:if test="${canManage}"><a class="sz-button sz-button-primary" href="${ctx}/admin/project/new">新建项目</a></c:if></c:otherwise>
                </c:choose>
            </td></tr>
        </c:if>
        </tbody>
    </table>
</div>

<jsp:include page="/WEB-INF/views/common/list-toolbar.jsp"><jsp:param name="part" value="selection"/></jsp:include>
<jsp:include page="/WEB-INF/views/common/list-toolbar.jsp"><jsp:param name="part" value="pager"/></jsp:include>
<div class="sz-state sz-state-error" id="projectError" role="alert" hidden></div>
</section>
