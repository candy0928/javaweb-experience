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
<h1>操作未完成</h1><div class="alert-error"><c:out value="${code}"/>：<c:out value="${message}"/></div><p>请返回上一页检查输入，或刷新任务查看最新状态。</p><button type="button" onclick="history.back()">返回并保留输入</button> <a href="${ctx}/field/tasks">任务列表</a></main></body></html>