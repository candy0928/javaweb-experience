<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="listBasePath" value="/identify/file/list" scope="request"/>
<div class="sz-sound-layout sz-identify-intro">
<section class="sz-panel sz-module-content" id="m2-file-list">
    <header class="sz-panel-heading"><div><p class="sz-eyebrow">从一张影像，发现自然</p><h2>先记录，再辨识。</h2></div><span class="sz-badge sz-badge-success">影像与声音</span></header>
    <form id="m2Upload" class="sz-identify-upload" method="post" enctype="multipart/form-data" action="${ctx}/api/file/upload" data-list-url="${ctx}/identify/file/list" data-limit="${maxImageBytes}">
        <input type="hidden" id="m2Csrf" value="<c:out value='${uploadCsrf}'/>">
        <label for="m2Image"><strong>选择你的观察文件</strong><span>图片 JPG / JPEG / PNG · ≤20MB；音频 MP3 / WAV · ≤10MB</span></label>
        <input id="m2Image" name="file" type="file" accept=".jpg,.jpeg,.png,.mp3,.wav,image/jpeg,image/png,audio/mpeg,audio/wav,audio/x-wav" required>
        <button type="submit" id="m2Submit" class="sz-button sz-button-primary">上传并保存 <span aria-hidden="true">↑</span></button>
        <progress id="m2Progress" value="0" max="100" hidden aria-label="文件上传进度"></progress>
        <p id="m2Message" class="sz-count" role="status" aria-live="polite">选择文件后点击上传，完成后自动显示在下方列表。</p>
        <noscript><p class="sz-alert sz-alert-error">请启用JavaScript后上传。</p></noscript>
    </form>
</section>
<aside class="sz-sound-guide"><p class="sz-eyebrow">让每次发现，都有据可循</p><h2>留下原始线索。</h2><p>尽量选择清晰的照片，记录整体与局部特征。文件由本人保存与访问。</p><p>此处上传只保存文件，不自动产生识别结论。</p><a class="sz-text-link" href="${ctx}/audio/task/new">声音任务与试听 →</a></aside>
</div>
<section class="sz-panel sz-module-content">
<header class="sz-panel-heading"><div><p class="sz-eyebrow">你的观察资料</p><h2>已保存的文件</h2></div><span class="sz-count">共 <c:out value="${page.total}" default="0"/> 份</span></header>
<c:choose><c:when test="${not empty error}"><p class="sz-alert sz-alert-error" role="alert"><c:out value="${error}"/></p></c:when><c:otherwise>
<div class="sz-table-scroll" role="region" aria-label="文件列表" tabindex="0"><table class="sz-table"><thead><tr><th>编号</th><th>文件</th><th>格式</th><th>大小</th><th>尺寸</th><th>保存时间</th><th>操作</th></tr></thead><tbody>
<c:forEach items="${page.list}" var="f"><tr><td><c:out value="${f.fileId}"/></td><td class="sz-file-name"><strong><c:out value="${f.originalName}"/></strong><small><c:out value="${f.mediaType == 'IMAGE' ? '图片' : '音频'}"/></small></td><td><c:out value="${f.fileType}"/></td><td class="sz-nowrap"><fmt:formatNumber value="${f.fileSize / 1024}" maxFractionDigits="1"/> KB</td><td class="sz-nowrap"><c:choose><c:when test="${f.mediaType == 'IMAGE'}"><c:out value="${f.imageWidth}"/> × <c:out value="${f.imageHeight}"/></c:when><c:otherwise>—</c:otherwise></c:choose></td><td class="sz-nowrap"><fmt:formatDate value="${f.createTime}" pattern="yyyy-MM-dd HH:mm" timeZone="Asia/Shanghai"/></td><td><c:url var="preview" value="${f.url}"/><a class="sz-button" href="<c:out value='${preview}'/>" target="_blank" rel="noopener">查看文件 ↗</a></td></tr></c:forEach>
<c:if test="${empty page.list}"><tr><td colspan="7" class="sz-state sz-state-empty">还没有观察文件，从上传第一份资料开始。</td></tr></c:if></tbody></table></div>
<jsp:include page="/WEB-INF/views/common/list-toolbar.jsp"><jsp:param name="part" value="pager"/></jsp:include>
</c:otherwise></c:choose></section>
<script src="${ctx}/static/js/identify/file_upload.js" defer></script>
