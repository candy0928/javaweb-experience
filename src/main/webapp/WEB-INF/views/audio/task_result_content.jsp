<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="navModule" value="audio" scope="request"/>
<jsp:include page="/WEB-INF/views/identify/_navigation.jsp"/>
<section class="sz-panel sz-sound-result">
    <header class="sz-panel-heading"><div><p class="sz-eyebrow">本次声音辨识</p><h2><c:out value="${sound.statusLabel}"/></h2></div><c:if test="${sound.simulated}"><span class="sz-badge sz-badge-success">模拟结果</span></c:if></header>
    <p class="sz-sound-task-number">任务编号 <c:out value="${sound.taskNo}"/></p>
    <c:choose>
        <c:when test="${sound.status == 'SUCCESS' and sound.hasResult}">
            <div class="sz-sound-conclusion"><p class="sz-eyebrow"><c:out value="${sound.sourceLabel}"/></p><h1>待鉴定</h1><p>音频与本次任务已保存。当前模拟接口未关联可验证的物种，不据此作出物种判断。</p></div>
            <dl class="sz-profile-fields"><div><dt>结果编号</dt><dd><c:out value="${sound.resultId}"/></dd></div><div><dt>候选物种</dt><dd>尚未关联</dd></div><div><dt>置信度</dt><dd>未提供物种判断；保存占位值0，不代表真实模型置信度。</dd></div></dl>
        </c:when>
        <c:when test="${sound.status == 'FAILED'}"><div class="sz-alert sz-alert-error" role="alert"><c:out value="${sound.errorReason}"/>。可以使用下方入口重新创建任务。</div></c:when>
        <c:otherwise><div class="sz-state sz-state-loading" role="status">任务尚未完成，请刷新页面核对状态；不要重复提交原表单。</div></c:otherwise>
    </c:choose>
    <section class="sz-sound-player"><strong><c:out value="${sound.file.originalName}"/></strong><audio controls preload="metadata" src="${ctx}<c:out value='${sound.file.url}'/>">浏览器不支持音频播放。</audio></section>
    <dl class="sz-sound-times"><div><dt>任务类型</dt><dd><c:out value="${sound.taskTypeLabel}"/> / <c:out value="${sound.mediaTypeLabel}"/></dd></div><div><dt>开始时间</dt><dd><fmt:formatDate value="${sound.requestTime}" pattern="yyyy-MM-dd HH:mm:ss" timeZone="Asia/Shanghai"/></dd></div><div><dt>完成时间</dt><dd><fmt:formatDate value="${sound.finishTime}" pattern="yyyy-MM-dd HH:mm:ss" timeZone="Asia/Shanghai"/></dd></div></dl>
    <div class="sz-sound-result-actions"><a class="sz-button sz-button-primary" href="${ctx}/audio/task/new">辨识新的音频</a><a class="sz-button" href="${ctx}/audio/task/new?fileId=${sound.file.fileId}">用此音频新建任务</a></div>
</section>
