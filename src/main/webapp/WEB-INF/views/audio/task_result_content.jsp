<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<link rel="stylesheet" href="${ctx}/static/css/audio/sound-page.css?v=20261222g">
<link rel="stylesheet" href="${ctx}/static/css/audio/sound-result.css?v=20261222d">
<div class="sz-audio">
<section class="sz-panel sz-sound-result">
    <header class="sz-panel-heading"><h2><c:out value="${sound.statusLabel}"/></h2><c:if test="${sound.simulated}"><span class="sz-badge sz-badge-success">模拟结果</span></c:if></header>
    <p class="sz-sound-task-number">任务编号 <c:out value="${sound.taskNo}"/></p>
    <c:choose>
        <c:when test="${sound.status == 'SUCCESS' and sound.hasResult}">
            <div class="sz-sound-conclusion">
                <c:choose><c:when test="${sound.hasSpecies}"><h2><c:out value="${sound.speciesName}"/></h2><p><i><c:out value="${sound.scientificName}"/></i></p><p>已匹配到已知示例录音，并核验物种档案。这是文件指纹匹配的模拟结果，不是真实声音模型推理。</p></c:when>
                <c:otherwise><h2>待鉴定</h2><p>音频与本次任务已保存，当前录音未匹配到可核验的模拟物种。</p></c:otherwise></c:choose>
            </div>
            <dl class="sz-profile-fields">
                <div><dt>结果编号</dt><dd><c:out value="${sound.resultId}"/></dd></div>
                <div><dt>候选物种</dt><dd><c:choose><c:when test="${sound.hasSpecies}"><a href="${ctx}/species/${sound.speciesId}"><c:out value="${sound.speciesName}"/></a></c:when><c:otherwise>尚未关联</c:otherwise></c:choose></dd></div>
                <div><dt>置信度</dt><dd data-sound-confidence>
                    <%-- 读取后台保存的 score，0 到 1 转成百分比；0 也要显示，不能当成没有值。 --%>
                    <c:choose>
                        <c:when test="${sound.confidence != null}"><strong><fmt:formatNumber value="${sound.confidence}" type="percent" minFractionDigits="1" maxFractionDigits="1"/></strong><c:if test="${sound.simulated}">（模拟值）</c:if></c:when>
                        <c:otherwise>未提供</c:otherwise>
                    </c:choose>
                </dd></div>
            </dl>
            <c:if test="${sound.simulated}"><p class="m2-muted">置信度为模拟流程数据，不是真实模型输出，也不代表对某个物种的判断。历史任务的 0.0% 为当时保存的占位值。</p></c:if>
        </c:when>
        <c:when test="${sound.status == 'FAILED'}"><div class="sz-alert sz-alert-error" role="alert"><c:out value="${sound.errorReason}"/>。可以使用下方入口重新创建任务。</div></c:when>
        <c:otherwise><div class="sz-state sz-state-loading" role="status">任务尚未完成，请刷新页面核对状态；不要重复提交原表单。</div></c:otherwise>
    </c:choose>
    <section class="sz-sound-player"><strong><c:out value="${sound.file.originalName}"/></strong><audio controls preload="metadata" src="${ctx}<c:out value='${sound.file.url}'/>">浏览器不支持音频播放。</audio></section>
    <details class="sz-sound-spectrum">
        <summary>声谱示意<span>预生成示意数据</span></summary>
        <figure><img src="${ctx}/static/img/audio/spectrogram-demo.svg" alt="项目自制合成信号声谱示意，横轴为时间，纵轴为频率，不代表本次录音的真实分析。"><figcaption>来源：项目自制合成信号示意，已预生成；不代表本次上传音频的真实声谱。</figcaption></figure>
    </details>
    <dl class="sz-sound-times"><div><dt>任务类型</dt><dd><c:out value="${sound.taskTypeLabel}"/> / <c:out value="${sound.mediaTypeLabel}"/></dd></div><div><dt>开始时间</dt><dd><fmt:formatDate value="${sound.requestTime}" pattern="yyyy-MM-dd HH:mm:ss" timeZone="Asia/Shanghai"/></dd></div><div><dt>完成时间</dt><dd><fmt:formatDate value="${sound.finishTime}" pattern="yyyy-MM-dd HH:mm:ss" timeZone="Asia/Shanghai"/></dd></div></dl>
    <footer class="sz-sound-action-bar">
    <div class="sz-sound-followup" aria-label="声音结果后续操作">
        <c:choose><c:when test="${canSaveSoundObservation}">
            <%-- 只预填当前结果和原音频；实际保存由成员8的表单和Service完成，GET不写数据库。 --%>
            <c:url var="soundObservationUrl" value="/field/observation/edit"><c:param name="sourceType" value="IDENTIFY"/><c:param name="sourceId" value="${sound.resultId}"/><c:param name="speciesId" value="${sound.speciesId}"/><c:param name="fileId" value="${sound.file.fileId}"/></c:url>
            <a class="sz-button sz-button-primary" data-sound-save-observation href="<c:out value='${soundObservationUrl}'/>">保存声音观察</a>
        </c:when><c:otherwise><button class="sz-button" type="button" disabled title="任务成功并确认物种后可保存观察">保存声音观察</button></c:otherwise></c:choose>
        <c:choose><c:when test="${canAskSoundExpert}">
            <c:url var="soundExpertUrl" value="/expert/question/new"><c:param name="sourceType" value="IDENTIFY"/><c:param name="sourceId" value="${sound.resultId}"/><c:if test="${not empty sound.speciesId}"><c:param name="speciesId" value="${sound.speciesId}"/></c:if><c:param name="fileId" value="${sound.file.fileId}"/></c:url>
            <a class="sz-button" data-sound-ask-expert href="<c:out value='${soundExpertUrl}'/>">请专家复核</a>
        </c:when><c:otherwise><button class="sz-button" type="button" disabled title="需要成功的识别结果和提问权限">请专家复核</button></c:otherwise></c:choose>
    </div>
    <nav class="sz-sound-result-actions" aria-label="继续辨识"><a href="${ctx}/audio/task/new">辨识新的音频</a><a href="${ctx}/audio/task/new?fileId=${sound.file.fileId}">用此音频新建任务</a></nav>
    </footer>
</section>
</div>
