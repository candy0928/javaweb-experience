<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="navModule" value="audio" scope="request"/>
<jsp:include page="/WEB-INF/views/identify/_navigation.jsp"/>
<%-- 2026-12-06 与识图页统一布局：标题行 + 步骤条 + 左上传 / 右引导卡与开始按钮 --%>
<section class="m2-page" data-sound-page data-guest-lock="${guestMode}" data-context="${ctx}" data-csrf-page="${ctx}/identify/file/list">
    <div class="m2-title-row">
        <div><p class="sz-eyebrow">留下一段自然的声音</p><h2>从倾听开始，记录发现。</h2></div>
        <span class="m2-label">模拟辨识</span>
    </div>

    <ol class="sz-flow-steps" aria-label="声音辨识步骤"><li><span>01</span>上传音频</li><li><span>02</span>创建任务</li><li><span>03</span>查看结果</li></ol>

    <div class="m2-create-grid">
        <section class="sz-panel">
            <h2>01 选择音频</h2>
            <p class="m2-muted">MP3 / WAV · 单文件不超过 10MB</p>
            <form class="sz-sound-upload" data-sound-upload action="${ctx}/api/file/upload" method="post" enctype="multipart/form-data">
                <label class="sz-sound-file-label" for="sound-file"><strong>选择一段音频</strong><span>上传后可先试听，再创建辨识任务</span></label>
                <input id="sound-file" name="file" type="file" accept=".mp3,.wav,audio/mpeg,audio/wav,audio/x-wav" data-sound-file>
                <p class="sz-sound-support">MP3 当前支持带 ID3 头的文件；是否可以播放以试听结果为准。</p>
                <button type="submit" class="sz-button" data-sound-upload-button>上传音频</button>
                <progress max="100" value="0" data-sound-progress aria-label="音频上传进度" hidden></progress>
            </form>
            <div class="sz-sound-feedback" data-sound-feedback role="status" aria-live="polite"><c:choose><c:when test="${not empty uploadedFile}">已载入本人上传的音频，可以试听并创建新任务。</c:when><c:otherwise>请选择文件，上传成功后再开始辨识。</c:otherwise></c:choose></div>
            <section class="sz-sound-player" data-sound-player <c:if test="${empty uploadedFile}">hidden</c:if> aria-label="音频试听">
                <div><span class="sz-eyebrow">当前音频</span><strong data-sound-filename><c:out value="${uploadedFile.originalName}"/></strong></div>
                <audio controls preload="metadata" data-sound-audio <c:if test="${not empty uploadedFile}">src="${ctx}<c:out value='${uploadedFile.url}'/>"</c:if>>浏览器不支持音频播放。</audio>
                <p class="sz-count" data-sound-playback-hint>可先试听；浏览器不能播放的文件建议转换为标准 PCM WAV 后重新上传。</p>
            </section>
            <noscript><p class="sz-alert sz-alert-error">上传交互需要启用 JavaScript。也可先在“我的文件”上传音频，再通过文件编号进入本任务页。</p></noscript>
        </section>

        <aside class="sz-panel m2-start-panel">
            <p class="sz-eyebrow">关于本次辨识</p>
            <h2>先记录，再求证。</h2>
            <p class="m2-muted">文件上传与识别任务会真实保存，当前采用可重复的模拟结果。</p>
            <div class="m2-note"><strong>待鉴定是正常结果</strong><p>物种库尚未接入时保持“待鉴定”，不编造物种或参考来源；识别出物种后才可转存为观察。</p></div>
            <form method="post" action="${ctx}/audio/task" data-sound-create>
                <input type="hidden" name="csrfToken" value="<c:out value='${audioCsrf}'/>">
                <input type="hidden" name="submissionToken" value="<c:out value='${submissionToken}'/>">
                <input type="hidden" name="fileId" value="<c:out value='${uploadedFile.fileId}'/>" data-sound-file-id>
                <button type="submit" class="sz-button sz-button-primary m2-start" data-sound-create-button <c:if test="${empty uploadedFile}">disabled</c:if>>开始模拟辨识 <span aria-hidden="true">→</span></button>
            </form>
            <p class="m2-muted m2-small">上传与辨识会写入数据库，可在“我的文件”和识别历史中回看。</p>
            <a class="sz-text-link" href="${ctx}/identify/file/list">查看我的文件 <span aria-hidden="true">↗</span></a>
        </aside>
    </div>
</section>
<script src="${ctx}/static/js/audio/sound-task.js" defer></script>
