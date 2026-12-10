<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<section class="m2-page m2-visual sz-audio sz-audio-records"><c:if test="${not requestScope.shellPublic and not audioMode}">
</c:if>
<c:choose><c:when test="${audioMode}">
<link rel="stylesheet" href="${ctx}/static/css/identify/identify-pages.css?v=20261208c">
<link rel="stylesheet" href="${ctx}/static/css/audio/sound-page.css?v=20261209c">
<jsp:include page="/WEB-INF/views/audio/_navigation.jsp"/>
</c:when><c:otherwise><link rel="stylesheet" href="${ctx}/static/css/identify/identify-pages.css?v=20261210a"><jsp:include page="/WEB-INF/views/identify/_card_nav.jsp"/></c:otherwise></c:choose>
<section class="sz-panel m2-file-upload"><div class="m2-title-row"><div><h2>${audioMode ? "上传音频" : (param.shell eq 'workbench' ? "上传图片/音频" : "上传图片")}</h2></div></div><p class="m2-muted">${audioMode ? "MP3 / WAV · 单文件不超过 10MB" : (param.shell eq 'workbench' ? "JPG / JPEG / PNG · 单文件不超过 20MB；MP3 / WAV · 单文件不超过 10MB。上传文件不会自动生成识别结果。" : "JPG / JPEG / PNG · 单文件不超过 20MB。上传文件不会自动生成识别结果。")}</p>
<form id="m2Upload" method="post" enctype="multipart/form-data" action="${ctx}/api/file/upload" data-list-url="${ctx}/identify/file/list${audioMode ? '?module=audio&amp;mediaType=AUDIO' : ''}" data-limit="${maxImageBytes}" data-audio-only="${audioMode}">
<input type="hidden" id="m2Csrf" value="<c:out value='${uploadCsrf}'/>"><label for="m2Image" class="m2-upload-label">选择文件</label><input id="m2Image" name="file" type="file" accept="${audioMode ? '.mp3,.wav,audio/mpeg,audio/wav,audio/x-wav' : (param.shell eq 'workbench' ? '.jpg,.jpeg,.png,.mp3,.wav,image/jpeg,image/png,audio/mpeg,audio/wav' : '.jpg,.jpeg,.png,image/jpeg,image/png')}" required><button type="submit" id="m2Submit" class="sz-button sz-button-primary">上传文件</button><progress id="m2Progress" value="0" max="100" hidden></progress><p id="m2Message" class="m2-feedback" role="status" aria-live="polite"></p><noscript>请启用JavaScript后上传。</noscript></form>
<c:if test="${not empty error}"><div class="sz-alert sz-alert-error" role="alert"><c:out value="${error}"/></div></c:if></section>
<c:if test="${empty error}"><section class="sz-panel m2-record" id="m2-file-list" data-can-delete="false" data-delete-url="" data-object-label="文件"><h2>文件列表</h2><c:if test="${not audioMode}"><p class="m2-muted">保留原件，识别结果另存于任务中。文件本体不提供删除操作。</p></c:if><form method="get" action="${ctx}/identify/file/list" class="m2-actions"><c:if test="${audioMode}"><input type="hidden" name="module" value="audio"></c:if><label>关键词<input class="sz-field" name="keyword" maxlength="80" value="<c:out value='${listFilters.keyword}'/>" placeholder="原始文件名"></label>
<c:choose><c:when test="${audioMode}"><input type="hidden" name="mediaType" value="AUDIO"></c:when><c:otherwise><c:if test="${param.shell ne 'workbench'}"><input type="hidden" name="mediaType" value="IMAGE"></c:if></c:otherwise></c:choose>
<label>格式<select class="sz-field" name="fileType">
    <option value="">全部格式</option>
<c:if test="${not audioMode}">
    <option value="image/jpeg" <c:if test="${fileType == 'image/jpeg'}">selected</c:if>>JPG / JPEG</option>
    <option value="image/png" <c:if test="${fileType == 'image/png'}">selected</c:if>>PNG</option>
</c:if>
<c:if test="${audioMode or param.shell eq 'workbench'}">
    <option value="audio/mpeg" <c:if test="${fileType == 'audio/mpeg'}">selected</c:if>>MP3</option>
    <option value="audio/wav" <c:if test="${fileType == 'audio/wav'}">selected</c:if>>WAV</option>
</c:if>
</select></label>
<input type="hidden" name="pageSize" value="${page.pageSize}"><button class="sz-button sz-button-primary" type="submit">查询</button><a class="sz-button" href="${ctx}/identify/file/list${audioMode ? '?module=audio' : ''}">重置</a></form><div class="m2-table-scroll"><table class="sz-table"><thead><tr><th class="sz-audio-select"><input type="checkbox" data-list-all aria-label="全选本页文件"></th><th>编号</th><th>原始文件名</th><th>介质/格式</th><th>大小（字节）</th><th>上传时间</th><th>操作</th></tr></thead><tbody>
<c:forEach items="${page.list}" var="f"><tr data-sound-row><td data-label="选择"><input type="checkbox" data-list-row value="${f.fileId}" aria-label="选择文件${f.fileId}"></td><td data-label="编号">#<c:out value="${f.fileId}"/></td><td class="m2-name-cell" data-label="原始文件名"><c:out value="${f.originalName}"/></td><td data-label="介质/格式"><c:out value="${audioMode ? '音频' : f.mediaType}"/><small class="m2-task-number"><c:out value="${f.fileType}"/></small></td><td data-label="大小（字节）"><c:out value="${f.fileSize}"/></td><td class="m2-nowrap" data-label="上传时间"><fmt:formatDate value="${f.createTime}" pattern="MM-dd HH:mm" timeZone="Asia/Shanghai"/></td><td data-label="操作"><div class="sz-audio-row-actions"><c:url var="preview" value="${f.url}"/><a class="sz-button" href="<c:out value='${preview}'/>" target="_blank" rel="noopener">查看原件</a><c:if test="${workbenchPermissions['IDENTIFY']}"><c:choose><c:when test="${f.mediaType == 'IMAGE'}"><a class="sz-button" href="${ctx}/identify/task/new?fileId=${f.fileId}">创建图片任务</a></c:when><c:otherwise><a class="sz-button" href="${ctx}/audio/task/new?fileId=${f.fileId}">声音辨识</a></c:otherwise></c:choose></c:if></div></td></tr></c:forEach>
<c:if test="${empty page.list}"><tr><td colspan="6"><div class="sz-state sz-state-empty">暂无文件，上传后会显示在这里。</div></td></tr></c:if></tbody></table></div><c:set var="listBasePath" value="/identify/file/list" scope="request"/><jsp:include page="/WEB-INF/views/common/list-toolbar.jsp"><jsp:param name="part" value="pager"/></jsp:include></section></c:if>
</section><script src="${ctx}/static/js/identify/file_upload.js?v=20261209a" defer></script>
