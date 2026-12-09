<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.text.SimpleDateFormat,java.util.Date" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="listBasePath" value="/admin/org/list" scope="request"/>
<%-- 列表硬约定：分页 + 关键词筛选，筛选区由公共 list-toolbar.jsp 直出，不自己在页面里拼 --%>
<c:set var="listFilterEnabled" value="true" scope="request"/>
<c:set var="listKeywordLabel" value="名称/编号" scope="request"/>
<c:set var="listStatusOptions" value="${statusOptions}" scope="request"/>
<c:set var="listFilters" value="${{'keyword': filterKeyword, 'status': filterStatus}}" scope="request"/>
<link rel="stylesheet" href="${ctx}/static/css/m7-glance.css?v=20261209d">
<script src="${ctx}/static/js/m7-list.js?v=20261209a" defer></script>
<section class="sz-panel sz-list-ui sz-list-page" id="org-list"
         data-list-ui
         data-object-label="单位"
         data-can-delete="false"
         data-delete-url=""
         data-delete-reason="单位不做删除：下面挂着成员、作业区和项目，删掉会破坏引用。停用即可，停用前要求本单位没有启用中的作业区。"
         data-total="${page.total}" data-page-num="${page.pageNum}" data-page-size="${page.pageSize}"
         data-ctx="${ctx}" data-status-url="${ctx}/api/org/status">

<div class="sz-entry-cards">
    <%-- 新建单位只有超级管理员能做（单位管理者只能维护本单位） --%>
    <c:if test="${canCreate}">
        <a class="sz-entry-card" href="${ctx}/admin/org/new">
            <span class="sz-entry-card-text">新建单位</span>
            <img class="sz-entry-card-img" src="${ctx}/static/img/m7/card-org.jpg" alt="" loading="lazy" width="118" height="70">
        </a>
    </c:if>
    <a class="sz-entry-card" href="${ctx}/area/list">
        <span class="sz-entry-card-text">作业区总览</span>
        <img class="sz-entry-card-img" src="${ctx}/static/img/m7/card-area.jpg" alt="" loading="lazy" width="118" height="70">
    </a>
    <button type="button" class="sz-entry-card" data-filter-toggle aria-expanded="${(empty filterKeyword and empty filterStatus) ? 'false' : 'true'}">
        <span class="sz-entry-card-text">筛选查询</span>
        <img class="sz-entry-card-img" src="${ctx}/static/img/m7/card-search.jpg" alt="" loading="lazy" width="118" height="70">
    </button>
</div>

<p class="sz-list-stats">
    当前筛选结果：共 <strong>${page.total}</strong> 条 ｜ 第 <strong>${page.total == 0 ? 0 : page.pageNum}</strong> / <strong>${page.totalPages}</strong> 页
    <%-- 数据范围只对单位管理员有影响，收进 ⓘ，不占正文 --%>
    <c:if test="${not empty scopeOrgId}">
        <details class="sz-tip">
            <summary aria-label="说明">i</summary>
            <div class="sz-tip-body">
                <p>当前账号是单位管理员，列表只显示本单位。</p>
                <p>新建单位由超级管理员操作。</p>
            </div>
        </details>
    </c:if>
    <span class="sz-list-stats-time">统计时间：<%= new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()) %></span>
</p>

<div class="sz-list-filters" data-filter-panel<c:if test="${empty filterKeyword and empty filterStatus}"> hidden</c:if>>
    <jsp:include page="/WEB-INF/views/common/list-toolbar.jsp"><jsp:param name="part" value="filters"/></jsp:include>
</div>

<div class="sz-table-scroll" role="region" aria-label="单位列表，可横向滚动" tabindex="0">
    <table class="sz-table sz-wide-table">
        <thead>
        <tr>
            <th class="sz-check-column"><input type="checkbox" data-list-all aria-label="全选本页"></th>
            <th>ID</th>
            <th>单位编号</th>
            <th>单位名称</th>
            <th>联系方式</th>
            <th>在岗成员</th>
            <th>作业区</th>
            <th>状态</th>
            <th>创建时间</th>
            <th class="sz-actions-column">操作</th>
        </tr>
        </thead>
        <tbody>
        <c:forEach items="${page.list}" var="o">
            <tr>
                <td><input type="checkbox" data-list-row value="${o.id}" aria-label="选择单位${o.id}"></td>
                <td><c:out value="${o.id}"/></td>
                <td>
                    <c:choose>
                        <c:when test="${empty o.orgCode}">-</c:when>
                        <c:otherwise><code><c:out value="${o.orgCode}"/></code></c:otherwise>
                    </c:choose>
                </td>
                <td>
                    <c:out value="${o.orgName}"/>
                    <c:if test="${not empty o.intro}">
                        <div class="sz-count"><c:out value="${o.intro}"/></div>
                    </c:if>
                </td>
                <td>
                    <c:choose>
                        <c:when test="${empty o.contact}">-</c:when>
                        <c:otherwise><c:out value="${o.contact}"/></c:otherwise>
                    </c:choose>
                </td>
                <td><c:out value="${o.memberCount}"/> 人</td>
                <td><c:out value="${o.areaCount}"/> 个</td>
                <td><c:out value="${o.statusLabel}"/></td>
                <td><fmt:formatDate value="${o.createTime}" pattern="yyyy-MM-dd HH:mm" timeZone="Asia/Shanghai"/></td>
                <td class="sz-actions-column">
                    <a class="sz-button" href="${ctx}/admin/org/member/list?orgId=${o.id}">成员</a>
                    <a class="sz-button" href="${ctx}/admin/org/edit?id=${o.id}">编辑</a>
                    <button type="button" class="sz-button" data-org-status="${o.id}"
                            data-org-target="${o.status == 'ACTIVE' ? 'INACTIVE' : 'ACTIVE'}"
                            title="${o.status == 'ACTIVE' ? '停用前要求本单位没有启用中的作业区' : '重新启用该单位'}">
                        ${o.status == 'ACTIVE' ? '停用' : '启用'}
                    </button>
                </td>
            </tr>
        </c:forEach>
        <c:if test="${empty page.list}">
            <c:choose>
                <c:when test="${not empty filterKeyword or not empty filterStatus}">
                    <tr><td colspan="10" class="sz-state sz-state-empty">没有符合条件的单位</td></tr>
                </c:when>
                <c:otherwise>
                    <tr><td colspan="10" class="sz-state sz-state-empty">暂无单位<c:if test="${canCreate}"><a class="sz-button sz-button-primary" href="${ctx}/admin/org/new">新建单位</a></c:if></td></tr>
                </c:otherwise>
            </c:choose>
        </c:if>
        </tbody>
    </table>
</div>

<jsp:include page="/WEB-INF/views/common/list-toolbar.jsp"><jsp:param name="part" value="selection"/></jsp:include>
<jsp:include page="/WEB-INF/views/common/list-toolbar.jsp"><jsp:param name="part" value="pager"/></jsp:include>
<div class="sz-state sz-state-loading" role="status" hidden>正在加载列表…</div>
<div class="sz-state sz-state-error" role="alert" hidden>列表加载失败，请刷新重试。</div>
</section>
