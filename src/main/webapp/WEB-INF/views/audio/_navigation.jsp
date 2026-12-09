<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<nav class="sz-audio-nav" aria-label="知音功能导航">
    <a class="sz-audio-card ${empty requestScope.audioSection ? 'is-active' : ''}" href="${ctx}/audio/task/new" <c:if test="${empty requestScope.audioSection}">aria-current="page"</c:if>><span><strong>声音识别</strong></span><img src="${ctx}/static/img/audio/bird-song.png" alt="" width="112" height="92"></a>
    <a class="sz-audio-card ${requestScope.audioSection eq 'history' ? 'is-active' : ''}" href="${ctx}/identify/task/list?module=audio" data-guest-lock="${guestMode}" <c:if test="${requestScope.audioSection eq 'history'}">aria-current="page"</c:if>><span><strong>识别历史</strong></span><img src="${ctx}/static/img/audio/bird-history.png" alt="" width="112" height="92"></a>
    <a class="sz-audio-card ${requestScope.audioSection eq 'files' ? 'is-active' : ''}" href="${ctx}/identify/file/list?module=audio&amp;mediaType=AUDIO" data-guest-lock="${guestMode}" <c:if test="${requestScope.audioSection eq 'files'}">aria-current="page"</c:if>><span><strong>我的文件</strong></span><img src="${ctx}/static/img/audio/tree-files.png" alt="" width="112" height="92"></a>
</nav>
