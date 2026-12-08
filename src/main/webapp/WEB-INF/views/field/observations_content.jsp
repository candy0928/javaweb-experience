<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<fmt:setTimeZone value="Asia/Shanghai"/>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>

<link rel="stylesheet" href="${ctx}/static/css/field.css?v=20261208c">
<script src="${ctx}/static/js/field.js" defer></script>
<div class="container m8-workbench-content sz-module-content sz-panel" data-context="${ctx}" data-user="${loginUser.id}"><p id="feedback" role="status" aria-live="polite"></p>
<h2>我的观察</h2><form method="get" action="${ctx}/field/observations"><label>关键词<input name="keyword" maxlength="120" placeholder="暂定名或生境" value="<c:out value='${keyword}'/>"></label><button>筛选</button><a href="${ctx}/field/observations">重置</a></form><p><a href="${ctx}/field/observation/edit">新建手工观察</a></p><section id="m8observationList" data-list-ui data-can-delete="true" data-object-label="观察" data-delete-url="${ctx}/api/field/observation/batchDelete?csrf=${csrf}" data-batch-type="观察" data-csrf="${csrf}"><label><input type="checkbox" data-list-all>全选本页</label><span data-list-count>0</span><button type="button" data-list-delete disabled>删除无媒体的草稿</button><c:forEach items="${page.list}" var="o"><article class="mobile-card"><label><input type="checkbox" data-list-row name="ids[]" value="${o.id}">选择观察</label><h2><a href="${ctx}/field/observation/edit?id=${o.id}"><c:out value="${o.tentativeName}"/></a></h2><p><c:out value="${o.statusLabel}"/> · 数量 <c:out value="${o.quantity}"/> · <c:out value="${o.habitat}"/></p><c:if test="${not empty o.taskId}"><a href="${ctx}/field/task?id=${o.taskId}">关联任务</a></c:if></article></c:forEach><c:if test="${empty page.list}"><p class="hint">暂无观察</p></c:if><p data-list-feedback role="status" hidden></p></section><%@ include file="pager.jspf" %></div>
