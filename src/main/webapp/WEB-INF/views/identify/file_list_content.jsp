<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<section class="m2-page m2-visual m2-gallery"><c:if test="${not requestScope.shellPublic and not audioMode}">
</c:if>
<c:choose><c:when test="${audioMode}">
<link rel="stylesheet" href="${ctx}/static/css/identify/identify-pages.css?v=20261208c">
<link rel="stylesheet" href="${ctx}/static/css/audio/sound-page.css?v=20261223b">
<jsp:include page="/WEB-INF/views/audio/_navigation.jsp"/>
</c:when><c:otherwise><link rel="stylesheet" href="${ctx}/static/css/identify/identify-pages.css?v=20261210a"><jsp:include page="/WEB-INF/views/identify/_card_nav.jsp"/></c:otherwise></c:choose>
<input type="hidden" id="m2Csrf" value="<c:out value='${uploadCsrf}'/>">
<c:if test="${not empty error}"><div class="sz-alert sz-alert-error" role="alert"><c:out value="${error}"/></div></c:if>

<link rel="stylesheet" href="${ctx}/static/css/identify/gallery.css?v=gallery6">
<c:if test="${empty error}">
<section class="sz-panel" id="gallery" data-api="${ctx}/api/file">
  <div class="gallery-head">
    <div class="gallery-title">
      <h2>${galleryScope eq 'all' ? '全部图片' : '我的图库'} <small>${page.total} 项</small></h2>
      <button type="button" class="sz-button sz-button-primary" id="toggleUpload" aria-controls="galleryUpload"
              aria-expanded="${param.view eq 'upload'}">
        <span>＋ ${param.shell eq 'workbench' ? '上传文件' : '上传图片'}</span><span>收起上传</span>
      </button>
      <c:if test="${galleryAdmin}">
        <nav class="gallery-scope" aria-label="图库范围">
          <c:url var="mineScopeUrl" value="/identify/file/list"><c:if test="${param.shell eq 'workbench'}"><c:param name="shell" value="workbench"/></c:if></c:url>
          <c:url var="allScopeUrl" value="/identify/file/list"><c:param name="scope" value="all"/><c:if test="${param.shell eq 'workbench'}"><c:param name="shell" value="workbench"/></c:if></c:url>
          <a href="<c:out value='${mineScopeUrl}'/>" class="${galleryScope eq 'all' ? '' : 'is-active'}">我的图库</a>
          <a href="<c:out value='${allScopeUrl}'/>" class="${galleryScope eq 'all' ? 'is-active' : ''}">全部图片</a>
        </nav>
      </c:if>
      <c:if test="${galleryScope eq 'all'}"><small class="gallery-scope-note">管理员视图：显示所有用户上传的图片；重命名/删除仅对本人的图片可用。</small></c:if>
    </div>
    <form method="get" action="${ctx}/identify/file/list" class="gallery-filters">
      <c:if test="${param.shell eq 'workbench'}"><input type="hidden" name="shell" value="workbench"></c:if>
      <c:if test="${galleryScope eq 'all'}"><input type="hidden" name="scope" value="all"></c:if>
      <input type="hidden" name="pageSize" value="${page.pageSize}">
      <input class="sz-field" name="keyword" aria-label="文件名" maxlength="80" value="<c:out value='${listFilters.keyword}'/>" placeholder="搜索文件名">
      <select class="sz-field" name="fileType" aria-label="格式">
        <option value="">全部格式</option>
        <option value="image/jpeg" ${fileType eq 'image/jpeg' ? 'selected' : ''}>JPG / JPEG</option>
        <option value="image/png" ${fileType eq 'image/png' ? 'selected' : ''}>PNG</option>
        <c:if test="${param.shell eq 'workbench'}">
          <option value="audio/mpeg" ${fileType eq 'audio/mpeg' ? 'selected' : ''}>MP3</option>
          <option value="audio/wav" ${fileType eq 'audio/wav' ? 'selected' : ''}>WAV</option>
        </c:if>
      </select>
      <select class="sz-field" name="sort" aria-label="排序">
        <option value="newest">最新上传</option>
        <option value="oldest" ${listFilters.sort eq 'oldest' ? 'selected' : ''}>最早上传</option>
        <option value="name" ${listFilters.sort eq 'name' ? 'selected' : ''}>按名称</option>
        <option value="size" ${listFilters.sort eq 'size' ? 'selected' : ''}>从大到小</option>
      </select>
      <button class="sz-button sz-button-primary">查询</button>
      <c:url var="galleryResetUrl" value="/identify/file/list"><c:if test="${param.shell eq 'workbench'}"><c:param name="shell" value="workbench"/></c:if><c:if test="${galleryScope eq 'all'}"><c:param name="scope" value="all"/></c:if></c:url>
      <a class="sz-button" href="<c:out value='${galleryResetUrl}'/>">重置</a>
    </form>
  </div>
  <div id="galleryUpload" ${param.view eq 'upload' ? '' : 'hidden'}>
    <section class="sz-panel m2-file-upload">
<p class="m2-muted">${audioMode ? "MP3 / WAV · 单文件不超过 10MB" : (param.shell eq 'workbench' ? "JPG / JPEG / PNG · 单文件不超过 20MB；MP3 / WAV · 单文件不超过 10MB。" : "JPG / JPEG / PNG · 单文件不超过 20MB。")}</p>
<form id="m2Upload" method="post" enctype="multipart/form-data" action="${ctx}/api/file/upload" data-list-url="${ctx}/identify/file/list${param.shell eq 'workbench' ? '?shell=workbench' : ''}" data-limit="${maxImageBytes}" data-audio-only="${audioMode}">
<label for="m2Image" class="m2-upload-label">选择文件（可多选）</label><input id="m2Image" name="file" type="file" multiple accept="${audioMode ? '.mp3,.wav,audio/mpeg,audio/wav,audio/x-wav' : (param.shell eq 'workbench' ? '.jpg,.jpeg,.png,.mp3,.wav,image/jpeg,image/png,audio/mpeg,audio/wav' : '.jpg,.jpeg,.png,image/jpeg,image/png')}" required><button type="submit" id="m2Submit" class="sz-button sz-button-primary">上传文件</button><progress id="m2Progress" value="0" max="100" hidden></progress><p id="m2Message" class="m2-feedback" role="status" aria-live="polite"></p><noscript>请启用JavaScript后上传。</noscript></form>
    </section>
  </div>
  <div class="gallery-tools">
    <label><input type="checkbox" id="galleryAll"> 全选本页可删图片</label>
    <button type="button" class="sz-button" id="galleryDelete" disabled>批量删除</button>
    <small>只有标为“未使用”的图片可以删除。</small>
  </div>
  <p id="galleryStatus" role="status"></p>
  <div class="gallery-grid">
    <c:forEach items="${page.list}" var="f">
      <c:set var="imageFile" value="${f.mediaType eq 'IMAGE'}"/>
      <c:set var="busy" value="${usedImages.contains(f.fileId)}"/>
      <c:set var="mine" value="${galleryScope ne 'all' or (not empty loginUser and f.uploaderId eq loginUser.id)}"/>
      <article class="gallery-card" data-id="${f.fileId}">
        <c:choose><c:when test="${imageFile}">
          <button type="button" class="gallery-photo" data-action="preview" aria-label="预览图片">
            <img loading="lazy" src="${ctx}/api/file/${f.fileId}/thumbnail" alt="<c:out value='${f.originalName}'/>">
          </button>
          <span class="gallery-badge ${busy ? 'in-use' : ''}">${busy ? '已使用' : '未使用'}</span>
          <c:if test="${not busy and mine}"><input type="checkbox" aria-label="选择图片 ${f.fileId}" class="gallery-pick" value="${f.fileId}"></c:if>
        </c:when><c:otherwise>
          <audio controls preload="none" src="${ctx}${f.url}"></audio>
        </c:otherwise></c:choose>
        <div class="gallery-body">
          <strong><c:out value="${f.originalName}"/></strong>
          <small class="gallery-meta">#${f.fileId} · <c:out value="${f.fileType}"/> · <fmt:formatNumber value="${f.fileSize / 1024}" maxFractionDigits="1"/> KB
            <c:if test="${not empty f.imageWidth}"> · ${f.imageWidth} × ${f.imageHeight}</c:if>
            <c:if test="${galleryScope eq 'all'}"><br>上传者 #<c:out value="${f.uploaderId}"/></c:if>
            <br><fmt:formatDate value="${f.createTime}" pattern="yyyy-MM-dd HH:mm" timeZone="Asia/Shanghai"/>
          </small>
          <div class="gallery-actions">
            <a href="${ctx}${f.url}" target="_blank" rel="noopener">查看原件</a>
            <c:if test="${workbenchPermissions['IDENTIFY'] and mine}"><a href="${ctx}/${imageFile ? 'identify' : 'audio'}/task/new?fileId=${f.fileId}">${imageFile ? '识别' : '声音辨识'}</a></c:if>
            <c:if test="${imageFile and mine}">
              <button type="button" data-action="rename">重命名</button>
              <button type="button" data-action="delete" ${busy ? 'disabled' : ''}>删除</button>
            </c:if>
          </div>
        </div>
      </article>
    </c:forEach>
  </div>
  <c:if test="${empty page.list}"><p class="sz-state sz-state-empty">暂无匹配文件，请上传文件或调整筛选条件。</p></c:if>
  <c:set var="listBasePath" value="/identify/file/list" scope="request"/>
  <jsp:include page="/WEB-INF/views/common/list-toolbar.jsp"><jsp:param name="part" value="pager"/></jsp:include>
  <dialog id="galleryRename" aria-labelledby="renameTitle">
    <form id="renameForm">
      <h3 id="renameTitle">重命名图片</h3>
      <label for="renameBase">图片名称</label>
      <div class="rename-field">
        <input class="sz-field" id="renameBase" required autocomplete="off">
        <span id="renameExt"></span>
      </div>
      <p role="alert" id="renameError"></p>
      <div class="rename-buttons">
        <button class="sz-button" type="button" id="renameCancel">取消</button>
        <button class="sz-button sz-button-primary" type="submit">保存</button>
      </div>
    </form>
  </dialog>
  <dialog id="galleryPreview" aria-labelledby="galleryCaption">
    <form method="dialog"><button class="sz-button">关闭</button></form>
    <img alt=""><p id="galleryCaption"></p>
  </dialog>
</section>
</c:if>
</section>
<script src="${ctx}/static/js/identify/file_upload.js?v=gallery1" defer></script>
<script src="${ctx}/static/js/identify/gallery.js?v=gallery5" defer></script>
