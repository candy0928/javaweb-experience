<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<section class="m2-page"><c:if test="${not requestScope.shellPublic}">
<nav class="m2-tabs" aria-label="我的识别">
    <a href="${ctx}/identify/task/list">识别历史</a>
    <a class="is-active" href="${ctx}/identify/file/list">我的文件</a>
</nav>
</c:if>
<jsp:include page="/WEB-INF/views/identify/_navigation.jsp"/>
<section class="sz-panel m2-file-upload"><div class="m2-title-row"><div><p class="sz-eyebrow">你的原始素材库</p><h2>上传图片或音频</h2></div><span class="m2-label">仅本人可读</span></div><p class="m2-muted">JPG / JPEG / PNG 最大20MB；MP3 / WAV 最大10MB。上传文件不会自动生成识别结果。</p>
<form id="m2Upload" method="post" enctype="multipart/form-data" action="${ctx}/api/file/upload" data-list-url="${ctx}/identify/file/list" data-limit="${maxImageBytes}">
<input type="hidden" id="m2Csrf" value="<c:out value='${uploadCsrf}'/>"><label for="m2Image" class="m2-upload-label">选择文件</label><input id="m2Image" name="file" type="file" accept=".jpg,.jpeg,.png,.mp3,.wav,image/jpeg,image/png,audio/mpeg,audio/wav,audio/x-wav" required><button type="submit" id="m2Submit" class="sz-button sz-button-primary">上传文件</button><progress id="m2Progress" value="0" max="100" hidden></progress><p id="m2Message" class="m2-feedback" role="status" aria-live="polite">请选择一个图片或音频文件。</p><noscript>请启用JavaScript后上传。</noscript></form>
<c:if test="${not empty error}"><div class="sz-alert sz-alert-error" role="alert"><c:out value="${error}"/></div></c:if></section>
<c:if test="${empty error}"><section class="sz-panel m2-record" id="m2-file-list" data-can-delete="false" data-delete-url="" data-object-label="文件"><h2>我的文件</h2><p class="m2-muted">保留原件，识别结果另存于任务中。文件本体不提供删除操作。</p><form method="get" action="${ctx}/identify/file/list" class="m2-actions"><label>关键词<input class="sz-field" name="keyword" maxlength="80" value="<c:out value='${listFilters.keyword}'/>" placeholder="原始文件名"></label>
<label>类型<select class="sz-field" name="mediaType">
    <option value="">全部</option>
    <option value="IMAGE" <c:if test="${mediaType == 'IMAGE'}">selected</c:if>>图片</option>
    <option value="AUDIO" <c:if test="${mediaType == 'AUDIO'}">selected</c:if>>音频</option>
</select></label>
<label>格式<select class="sz-field" name="fileType">
    <option value="">全部格式</option>
    <option value="image/jpeg" <c:if test="${fileType == 'image/jpeg'}">selected</c:if>>JPG / JPEG</option>
    <option value="image/png" <c:if test="${fileType == 'image/png'}">selected</c:if>>PNG</option>
    <option value="audio/mpeg" <c:if test="${fileType == 'audio/mpeg'}">selected</c:if>>MP3</option>
    <option value="audio/wav" <c:if test="${fileType == 'audio/wav'}">selected</c:if>>WAV</option>
</select></label>
<input type="hidden" name="pageSize" value="${page.pageSize}"><button class="sz-button" type="submit">查询</button><a class="sz-button" href="${ctx}/identify/file/list">重置</a></form><div class="m2-table-scroll"><table class="sz-table"><thead><tr><th>编号</th><th>原始文件名</th><th>介质/格式</th><th>大小（字节）</th><th>上传时间</th><th>操作</th></tr></thead><tbody>
<c:forEach items="${page.list}" var="f"><tr><td>#<c:out value="${f.fileId}"/></td><td class="m2-name-cell"><c:out value="${f.originalName}"/></td><td><c:out value="${f.mediaType}"/><small class="m2-task-number"><c:out value="${f.fileType}"/></small></td><td><c:out value="${f.fileSize}"/></td><td class="m2-nowrap"><fmt:formatDate value="${f.createTime}" pattern="MM-dd HH:mm" timeZone="Asia/Shanghai"/></td><td><div class="m2-actions"><c:url var="preview" value="${f.url}"/><a class="sz-button" href="<c:out value='${preview}'/>" target="_blank" rel="noopener">查看原件</a><c:if test="${workbenchPermissions['IDENTIFY']}"><c:choose><c:when test="${f.mediaType == 'IMAGE'}"><a class="sz-button" href="${ctx}/identify/task/new?fileId=${f.fileId}">创建图片任务</a></c:when><c:when test="${f.mediaType == 'AUDIO'}"><a class="sz-button" href="${ctx}/audio/task/new?fileId=${f.fileId}">声音辨识</a></c:when></c:choose></c:if></div></td></tr></c:forEach>
<c:if test="${empty page.list}"><tr><td colspan="6"><div class="sz-state sz-state-empty">暂无文件，上传后会显示在这里。</div></td></tr></c:if></tbody></table></div><c:set var="listBasePath" value="/identify/file/list" scope="request"/><jsp:include page="/WEB-INF/views/common/list-toolbar.jsp"><jsp:param name="part" value="pager"/></jsp:include></section></c:if>
</section><script src="${ctx}/static/js/identify/file_upload.js" defer></script>
