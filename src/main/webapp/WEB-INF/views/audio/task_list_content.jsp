<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<section class="m2-page ${audioMode ? 'sz-audio sz-audio-records' : ''}"><c:if test="${not requestScope.shellPublic and not audioMode}">
<nav class="m2-tabs" aria-label="我的识别">
    <a class="is-active" href="${ctx}/identify/task/list">识别历史</a>
    <a href="${ctx}/identify/file/list">我的文件</a>
</nav>
</c:if>
<c:choose><c:when test="${audioMode}">
<link rel="stylesheet" href="${ctx}/static/css/identify/identify-pages.css?v=20261209j">
<link rel="stylesheet" href="${ctx}/static/css/audio/sound-page.css?v=20261209g">
<jsp:include page="/WEB-INF/views/audio/_navigation.jsp"/>
</c:when><c:otherwise><jsp:include page="/WEB-INF/views/identify/_navigation.jsp"/></c:otherwise></c:choose>
<section class="sz-panel" id="m2-history" data-sound-list data-delete-reason="当前账号没有删除识别任务的权限。" data-can-delete="${workbenchPermissions['IDENTIFY']}" data-delete-url="${ctx}/api/identify/task/batchDelete" data-object-label="识别任务" data-csrf="<c:out value='${uploadCsrf}'/>" data-owner-id="${loginUser.id}" data-total="${page.total}" data-page-num="${page.pageNum}" data-page-size="${page.pageSize}">
<div class="m2-title-row"><c:if test="${not audioMode}"><div><p class="sz-eyebrow">属于你的识别记录</p><h2>我的识别历史</h2></div></c:if><a class="sz-button sz-button-primary" href="${ctx}${audioMode ? '/audio/task/new' : '/identify/task/new'}">${audioMode ? '新建声音任务' : '新建图片任务'}</a></div>
<c:if test="${not audioMode}"><p class="m2-muted">包含本人图片与声音任务。有识别结果的任务不能删除；删除不影响原始文件。</p></c:if>
<jsp:include page="/WEB-INF/views/common/list-toolbar.jsp"><jsp:param name="part" value="selection"/></jsp:include>
<form method="get" action="${ctx}/identify/task/list" class="m2-actions" data-list-filter><c:if test="${audioMode}"><input type="hidden" name="module" value="audio"></c:if><label>关键词<input class="sz-field" name="keyword" maxlength="80" value="<c:out value='${listFilters.keyword}'/>" placeholder="任务编号、类型或状态"></label><input type="hidden" name="pageSize" value="${page.pageSize}"><button class="sz-button" type="submit">查询</button><a class="sz-button" data-list-reset href="${ctx}/identify/task/list${audioMode ? '?module=audio' : ''}">重置</a></form><div class="m2-table-scroll"><table class="sz-table"><thead><tr><th class="sz-audio-select"><input type="checkbox" data-list-all aria-label="全选本页任务"></th><th>任务</th><th>类型</th><th>状态</th><th>接口来源</th><th>创建时间</th><th>操作</th></tr></thead><tbody>
<c:forEach items="${page.list}" var="t"><tr data-sound-row><td data-label="选择"><input type="checkbox" data-list-row value="${t.id}" aria-label="选择任务${t.id}"></td><td data-label="任务"><strong>#<c:out value="${t.id}"/></strong><small class="m2-task-number"><c:out value="${t.taskNo}"/></small></td><td data-label="类型"><c:out value="${t.typeLabel}"/></td><td data-label="状态"><span class="m2-status m2-status-${t.status}"><c:out value="${t.statusLabel}"/></span></td><td data-label="接口来源"><c:out value="${t.callMode}"/></td><td class="m2-nowrap" data-label="创建时间"><fmt:formatDate value="${t.createTime}" pattern="MM-dd HH:mm" timeZone="Asia/Shanghai"/></td><td data-label="操作"><div class="sz-audio-row-actions"><a class="sz-button" href="${ctx}${audioMode and t.taskType eq 'SOUND_ID' ? '/audio/task/' : '/identify/task/'}${t.id}">查看详情</a> <button type="button" class="sz-button" data-list-delete-one="${t.id}" data-has-result="${t.status eq 'SUCCESS'}" disabled>删除</button></div></td></tr></c:forEach>
<c:if test="${empty page.list}"><tr><td colspan="7"><div class="sz-state sz-state-empty">还没有识别任务，上传素材后即可开始。</div></td></tr></c:if>
</tbody></table></div>
<c:set var="listBasePath" value="/identify/task/list" scope="request"/><jsp:include page="/WEB-INF/views/common/list-toolbar.jsp"><jsp:param name="part" value="pager"/></jsp:include>
</section></section><script src="${ctx}/static/js/audio/sound-list.js?v=20261209a" defer></script>
