<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<fmt:setTimeZone value="Asia/Shanghai"/>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html><html lang="zh-CN"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>野外调查任务 · 森知</title><link rel="stylesheet" href="${ctx}/static/css/app.css"><link rel="stylesheet" href="${ctx}/static/css/field.css">
<script src="${ctx}/static/js/field.js" defer></script></head><body data-context="${ctx}" data-user="${loginUser.id}">
<header class="topbar"><strong>森知 · 野外调查</strong><a href="${ctx}/field/tasks">任务工作台</a><a href="${ctx}/field/mobile">现场作业</a><span class="spacer"></span><c:out value="${loginUser.realName}"/><a href="${ctx}/home">返回首页</a></header>
<main class="container"><p id="feedback" role="status" aria-live="polite"></p>
<h1>我的观察</h1><p><a href="${ctx}/field/observation/edit">新建手工观察</a></p><section data-batch-url="${ctx}/api/field/observation/batchDelete" data-batch-type="观察" data-csrf="${csrf}"><label><input type="checkbox" id="selectAll">全选本页</label><span id="selectedCount">已选 0 条</span><button type="button" id="batchDelete" disabled>删除无媒体的草稿</button><c:forEach items="${page.list}" var="o"><article class="mobile-card"><label><input type="checkbox" name="ids[]" value="${o.id}">选择观察</label><h2><a href="${ctx}/field/observation/edit?id=${o.id}"><c:out value="${o.tentativeName}"/></a></h2><p><c:out value="${o.statusLabel}"/> · 数量 <c:out value="${o.quantity}"/> · <c:out value="${o.habitat}"/></p><c:if test="${not empty o.taskId}"><a href="${ctx}/field/task?id=${o.taskId}">关联任务</a></c:if></article></c:forEach><c:if test="${empty page.list}"><p class="hint">暂无观察</p></c:if></section><%@ include file="pager.jspf" %></main></body></html>