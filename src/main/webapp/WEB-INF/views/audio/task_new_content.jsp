<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<link rel="stylesheet" href="${ctx}/static/css/audio/sound-page.css?v=20261209d">
<div class="sz-audio">
    <jsp:include page="/WEB-INF/views/audio/_navigation.jsp"/>
    <section data-sound-page data-guest-lock="${guestMode}" data-context="${ctx}" data-csrf-page="${ctx}/identify/file/list">
        <section class="sz-audio-upload" aria-labelledby="sound-upload-title">
            <div class="sz-audio-heading"><div><h2 id="sound-upload-title">上传音频</h2><p>MP3 / WAV · 单文件不超过 10MB</p></div><div class="sz-audio-wave" aria-hidden="true"><i></i><i></i><i></i><i></i><i></i><i></i><i></i><i></i><i></i><i></i><i></i><i></i><i></i><i></i><i></i><i></i><i></i></div></div>
            <ol class="sz-audio-flow" aria-label="识别步骤"><li><span>01</span>上传音频</li><li><span>02</span>试听确认</li><li><span>03</span>开始识别</li></ol>
            <%-- 文件通过公共上传接口保存，返回的 fileId 会由 JS 写入下方创建表单。 --%>
            <form class="sz-audio-upload-form" data-sound-upload action="${ctx}/api/file/upload" method="post" enctype="multipart/form-data">
                <div class="sz-audio-file-row"><label for="sound-file">选择音频</label><input id="sound-file" name="file" type="file" accept=".mp3,.wav,audio/mpeg,audio/wav,audio/x-wav" data-sound-file><button type="submit" class="sz-button sz-audio-primary" data-sound-upload-button>上传音频</button></div>
                <progress max="100" value="0" data-sound-progress aria-label="音频上传进度" hidden></progress>
            </form>
            <p class="sz-sound-feedback" data-sound-feedback role="status" aria-live="polite"><c:choose><c:when test="${not empty uploadedFile}">已载入你的音频，可直接试听并开始辨识。</c:when><c:otherwise>上传成功后，点击下方按钮开始辨识。</c:otherwise></c:choose></p>
        </section>
        <section class="sz-audio-preview" data-sound-player <c:if test="${empty uploadedFile}">hidden</c:if> aria-labelledby="sound-preview-title">
            <div class="sz-audio-preview-title"><h2 id="sound-preview-title">音频试听</h2><span>先听一听，再开始</span></div>
            <strong class="sz-audio-filename" data-sound-filename><c:out value="${uploadedFile.originalName}"/></strong>
            <audio controls preload="metadata" data-sound-audio <c:if test="${not empty uploadedFile}">src="${ctx}<c:out value='${uploadedFile.url}'/>"</c:if>>浏览器不支持音频播放。</audio>
            <p class="sz-audio-hint" data-sound-playback-hint>如果无法播放，可以转换为标准 PCM WAV 后重新上传。</p>
        </section>
        <section class="sz-audio-start" aria-label="开始识别">
            <%-- 提交文件编号和令牌到 SoundController.create，处理后跳到 /audio/task/{id} 结果页。 --%>
            <form method="post" action="${ctx}/audio/task" data-sound-create>
                <input type="hidden" name="csrfToken" value="<c:out value='${audioCsrf}'/>">
                <input type="hidden" name="submissionToken" value="<c:out value='${submissionToken}'/>">
                <input type="hidden" name="fileId" value="<c:out value='${uploadedFile.fileId}'/>" data-sound-file-id>
                <button type="submit" class="sz-button sz-audio-primary" data-sound-create-button <c:if test="${empty uploadedFile}">disabled</c:if>>开始识别</button>
            </form>
        </section>
        <noscript><p class="sz-alert sz-alert-error">请启用 JavaScript 后上传音频，或从“我的文件”选择已上传音频继续。</p></noscript>
    </section>
</div>
<script src="${ctx}/static/js/audio/sound-task.js?v=20261209e" defer></script>
