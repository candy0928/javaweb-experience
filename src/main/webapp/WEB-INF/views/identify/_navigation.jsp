<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<link rel="stylesheet" href="${ctx}/static/css/identify/identify-pages.css">
<nav class="m2-subnav" aria-label="识别模块导航">
<c:if test="${workbenchPermissions['IDENTIFY']}"><a href="${ctx}/identify/task/new">图片识别</a><a href="${ctx}/identify/task/list">识别历史</a></c:if>
<a href="${ctx}/identify/file/list">我的文件</a>
<c:if test="${workbenchPermissions['IDENTIFY']}"><a href="${ctx}/audio/task/new">声音辨识 ↗</a></c:if>
</nav>
