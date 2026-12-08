<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<link rel="stylesheet" href="${ctx}/static/css/identify/identify-pages.css?v=20261208c">
<%-- 识别模块子导航：图片识别与音频识别共用一个壳，当前模块由 navModule 指定 --%>
<c:if test="${requestScope.shellPublic}">
<nav class="m2-subnav" aria-label="识别模块导航">
<c:choose>
    <c:when test="${requestScope.navModule eq 'audio'}">
        <a class="is-current" href="${ctx}/audio/task/new">音频识别</a>
        <a href="${ctx}/identify/task/list" data-guest-lock="${guestMode}">识别历史</a>
        <a href="${ctx}/identify/file/list" data-guest-lock="${guestMode}">我的文件</a>
        <a href="${ctx}/identify/task/new">图片辨识 ↗</a>
    </c:when>
    <c:otherwise>
        <a class="is-current" href="${ctx}/identify/task/new">图片识别</a>
        <a href="${ctx}/identify/task/list" data-guest-lock="${guestMode}">识别历史</a>
        <a href="${ctx}/identify/file/list" data-guest-lock="${guestMode}">我的文件</a>
        <a href="${ctx}/audio/task/new">声音辨识 ↗</a>
    </c:otherwise>
</c:choose>
</nav>
</c:if>
