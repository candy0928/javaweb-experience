<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<fmt:setTimeZone value="Asia/Shanghai"/>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>

<link rel="stylesheet" href="${ctx}/static/css/field.css?v=20261208c">
<script src="${ctx}/static/js/field.js" defer></script>
<div class="container m8-workbench-content sz-module-content sz-panel" data-context="${ctx}" data-user="${loginUser.id}"><p id="feedback" role="status" aria-live="polite"></p>
<h2>操作未完成</h2><div class="alert-error"><c:out value="${code}"/>：<c:out value="${message}"/></div><p>请返回上一页检查输入，或刷新任务查看最新状态。</p><button type="button" onclick="history.back()">返回并保留输入</button> <a href="${ctx}/field/tasks">任务列表</a></div>
