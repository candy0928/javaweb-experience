<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<fmt:setTimeZone value="Asia/Shanghai"/>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>

<link rel="stylesheet" href="${ctx}/static/css/field.css?v=m8frontend7">
<script src="${ctx}/static/js/field.js?v=m8frontend2" defer></script>
<div class="container m8-workbench-content" data-context="${ctx}" data-user="${loginUser.id}">
<p id="feedback" role="status" aria-live="polite"></p>
<div class="m8-action-grid m8-observation-actions">
    <button type="button" id="m8FilterToggle" class="m8-action-card" aria-expanded="${not empty keyword}" aria-controls="m8FilterPanel">
        <span>查询观察</span><img src="${ctx}/static/img/field-shortcuts/search-observation.webp" alt="" width="225" height="150">
    </button>
    <a href="${ctx}/field/observation/edit" class="m8-action-card">
        <span>新建观察</span><img src="${ctx}/static/img/field-shortcuts/new-observation.jpg" alt="" width="225" height="150">
    </a>
</div>
<div id="m8FilterPanel" ${empty keyword ? 'hidden' : ''}>
    <form method="get" action="${ctx}/field/observations" class="m8-filter-form m8-observation-filter">
        <label>关键词<input name="keyword" maxlength="120" placeholder="请输入关键词" value="<c:out value='${keyword}'/>"></label>
        <div class="m8-filter-actions"><button type="submit" class="sz-button sz-button-primary">筛选</button></div>
    </form>
</div>
<section id="m8observationList" data-list-ui data-can-delete="true" data-object-label="观察" data-delete-url="${ctx}/api/field/observation/batchDelete?csrf=${csrf}" data-batch-type="观察" data-csrf="${csrf}"><div class="m8-table-scroll">
<table class="table m8-data-table" aria-label="我的观察列表">
    <thead><tr><th><input type="checkbox" data-list-all aria-label="全选本页观察"></th><th>观察</th><th>状态</th><th>数量</th><th>生境</th><th>操作</th></tr></thead>
    <tbody>
        <c:forEach items="${page.list}" var="o"><tr>
            <td><input type="checkbox" data-list-row aria-label="选择观察" name="ids[]" value="${o.id}"></td>
            <td><c:out value="${o.tentativeName}"/></td>
            <td><c:out value="${o.statusLabel}"/></td><td><c:out value="${o.quantity}"/></td><td><c:out value="${o.habitat}"/></td>
            <td><a class="sz-button" href="${ctx}/field/observation/edit?id=${o.id}">查看</a><c:if test="${not empty o.taskId}"> <a href="${ctx}/field/task?id=${o.taskId}">关联任务</a></c:if></td>
        </tr></c:forEach>
        <c:if test="${empty page.list}"><tr><td colspan="6" class="empty">暂无观察</td></tr></c:if>
    </tbody>
</table>
</div>
<div class="m8-list-bottom"><div class="m8-bulk"><span>已选 <span data-list-count>0</span> 项</span> <button type="button" data-list-delete disabled>批量删除</button></div><%@ include file="pager.jspf" %></div>
<p data-list-feedback role="status" hidden></p></section></div>
