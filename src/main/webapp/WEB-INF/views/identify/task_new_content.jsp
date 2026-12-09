<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<section class="m2-page m2-visual" id="m2-new" data-guest-lock="${guestMode}" data-context="${ctx}">
<jsp:include page="/WEB-INF/views/identify/_navigation.jsp"/><c:if test="${param.recover == '1'}"><p class="m2-note" role="status">登录状态已恢复，请重新确认任务。原表单不会自动重放；已上传文件仍可从“我的文件”继续使用。</p></c:if>


<div class="m2-types" role="group" aria-label="任务类型">
<label><input form="m2TaskCreate" type="radio" name="taskType" value="ANIMAL_ID" <c:if test="${selectedType == 'ANIMAL_ID'}">checked</c:if>><span><strong>动物识别</strong></span></label>
<label><input form="m2TaskCreate" type="radio" name="taskType" value="PLANT_ID" <c:if test="${selectedType == 'PLANT_ID'}">checked</c:if>><span><strong>植物识别</strong></span></label>
<label><input form="m2TaskCreate" type="radio" name="taskType" value="INDIVIDUAL_MATCH" <c:if test="${selectedType == 'INDIVIDUAL_MATCH'}">checked</c:if>><span><strong>个体比对</strong></span></label>
<label><input form="m2TaskCreate" type="radio" name="taskType" value="UAV_COUNT" <c:if test="${selectedType == 'UAV_COUNT'}">checked</c:if>><span><strong>无人机计数</strong></span></label>
</div>
<div class="m2-create-grid">
<section class="sz-panel m2-upload-panel" data-guest-lock="${guestMode}"><h2>选择图片</h2><p class="m2-muted">JPG / JPEG / PNG · 单文件不超过20MB</p>
<form id="m2TaskUpload" action="${ctx}/api/file/upload" method="post" enctype="multipart/form-data" data-csrf="<c:out value='${uploadCsrf}'/>">
<label class="m2-drop" for="m2TaskImage"><span class="m2-upload-mark" aria-hidden="true"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round"><path d="M12 19V5M5 12l7-7 7 7"/></svg></span><span class="m2-file-button">选择文件</span><span class="m2-file-name" id="m2TaskFileName">未选择文件</span><input id="m2TaskImage" type="file" name="file" accept=".jpg,.jpeg,.png,image/jpeg,image/png"></label>
<div class="m2-preview" id="m2Preview" <c:if test="${empty uploadedFile}">hidden</c:if>><img id="m2PreviewImage" alt="待识别图片预览" <c:if test="${not empty uploadedFile}">src="${ctx}<c:out value='${uploadedFile.url}'/>"</c:if>><p id="m2PreviewName"><c:out value="${uploadedFile.originalName}"/></p></div>
<button class="sz-button" id="m2UploadButton" type="submit">上传图片</button><progress id="m2TaskProgress" max="100" value="0" hidden aria-label="图片上传进度"></progress>
<p id="m2TaskFeedback" class="m2-feedback" role="status" aria-live="polite"></p>
</form></section>
<aside class="sz-panel m2-start-panel" data-guest-lock="${guestMode}"><h2>提交识别</h2><p id="m2TypeHeading" class="m2-mode-title">动物识别</p><p id="m2TypeDescription" class="m2-muted">动物与植物采用可重复的模拟流程，不是真实AI推理。</p>

<form id="m2TaskCreate" action="${ctx}/identify/task" method="post">
<input type="hidden" name="fileId" id="m2TaskFileId" value="<c:out value='${uploadedFile.fileId}'/>">
<input type="hidden" name="csrfToken" value="<c:out value='${uploadCsrf}'/>"><input type="hidden" name="submissionToken" value="<c:out value='${submissionToken}'/>">
<fieldset id="m2-reference" hidden><label>物种<select class="sz-field" id="m2-individual-species"><option value="">请选择物种</option><c:forEach items="${individualSpecies}" var="s"><option value="${s.id}"><c:out value="${s.nameCn}"/></option></c:forEach></select></label><label>选择已有个体档案<select class="sz-field" name="individualId" id="m2-individual-options"><option value="">先选择物种</option></select></label><label>选择我的参考图片<select class="sz-field" name="referenceFileId"><option value="">请选择参考素材</option><c:forEach items="${referenceFiles}" var="f"><c:if test="${f.mediaType == 'IMAGE'}"><option value="${f.fileId}">#${f.fileId} <c:out value="${f.originalName}"/></option></c:if></c:forEach></select></label></fieldset><button class="sz-button sz-button-primary m2-start" type="submit" id="m2CreateButton" <c:if test="${empty uploadedFile}">disabled</c:if>>开始模拟识别 →</button>
</form>
<a class="m2-text-link" href="${ctx}/identify/file/list">使用已有文件 ↗</a>
</aside></div><noscript><p class="sz-alert sz-alert-error">本地图片上传需要JavaScript；已上传图片可从“我的文件”进入创建任务。</p></noscript>
</section><script src="${ctx}/static/js/identify/task-create.js?v=20261209m" defer></script>
