<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>

<link rel="stylesheet" href="${ctx}/static/css/field.css?v=20261210error">
<div class="m8-operation-error sz-panel">
    <p class="m8-operation-message" role="alert"><c:out value="${code}"/>：<c:out value="${message}"/></p>
    <div class="m8-operation-actions">
        <button class="sz-button" type="button" onclick="history.back()">返回并保留输入</button>
        <a class="sz-button" href="${ctx}/field/tasks">任务列表</a>
    </div>
</div>
