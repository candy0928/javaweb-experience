<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<section class="m2-page" id="m2-new" data-guest-lock="${guestMode}" data-context="${ctx}">
<jsp:include page="/WEB-INF/views/identify/_navigation.jsp"/><c:if test="${param.recover == '1'}"><p class="m2-note" role="status">登录状态已恢复，请重新确认任务。原表单不会自动重放；已上传文件仍可从“我的文件”继续使用。</p></c:if>
<div class="m2-title-row"><div><p class="sz-eyebrow">一张照片，一条自然线索</p><h2>你想识别什么？</h2></div><span class="m2-label">SIMULATED · 模拟接口</span></div>

<ol class="sz-flow-steps" aria-label="识图步骤"><li><span>01</span>选择图片</li><li><span>02</span>选择类型</li><li><span>03</span>查看结果</li></ol>
<div class="m2-types" role="group" aria-label="任务类型">
<label><input form="m2TaskCreate" type="radio" name="taskType" value="ANIMAL_ID" <c:if test="${selectedType == 'ANIMAL_ID'}">checked</c:if>><span><strong>动物识别</strong><small>记录形态，保留原图</small></span></label>
<label><input form="m2TaskCreate" type="radio" name="taskType" value="PLANT_ID" <c:if test="${selectedType == 'PLANT_ID'}">checked</c:if>><span><strong>植物识别</strong><small>从叶、花与树形出发</small></span></label>
<label><input form="m2TaskCreate" type="radio" name="taskType" value="INDIVIDUAL_MATCH" <c:if test="${selectedType == 'INDIVIDUAL_MATCH'}">checked</c:if>><span><strong>个体比对</strong><small>可验证的演示流程</small></span></label>
<label><input form="m2TaskCreate" type="radio" name="taskType" value="UAV_COUNT" <c:if test="${selectedType == 'UAV_COUNT'}">checked</c:if>><span><strong>无人机计数</strong><small>可验证的演示流程</small></span></label>
</div>
<div class="m2-create-grid">
<section class="sz-panel m2-upload-panel" data-guest-lock="${guestMode}"><h2>01 选择图片</h2><p class="m2-muted">JPG / JPEG / PNG · 单文件不超过20MB</p>
<form id="m2TaskUpload" action="${ctx}/api/file/upload" method="post" enctype="multipart/form-data" data-csrf="<c:out value='${uploadCsrf}'/>">
<label class="m2-drop" for="m2TaskImage"><span class="m2-upload-mark" aria-hidden="true">↑</span><strong>选择一张图片</strong><span>照片原件会通过正式上传服务保存</span><input id="m2TaskImage" type="file" name="file" accept=".jpg,.jpeg,.png,image/jpeg,image/png"></label>
<div class="m2-preview" id="m2Preview" <c:if test="${empty uploadedFile}">hidden</c:if>><img id="m2PreviewImage" alt="待识别图片预览" <c:if test="${not empty uploadedFile}">src="${ctx}<c:out value='${uploadedFile.url}'/>"</c:if>><p id="m2PreviewName"><c:out value="${uploadedFile.originalName}"/></p></div>
<button class="sz-button" id="m2UploadButton" type="submit">上传图片</button><progress id="m2TaskProgress" max="100" value="0" hidden aria-label="图片上传进度"></progress>
<p id="m2TaskFeedback" class="m2-feedback" role="status" aria-live="polite"><c:choose><c:when test="${not empty uploadedFile}">已载入本人上传的图片，可以创建任务。</c:when><c:otherwise>请选择图片并上传，再创建识别任务。</c:otherwise></c:choose></p>
</form></section>
<aside class="sz-panel m2-start-panel" data-guest-lock="${guestMode}"><p class="sz-eyebrow">关于本次识别</p><h2 id="m2TypeHeading">创建识别任务</h2><p id="m2TypeDescription" class="m2-muted">动物与植物采用可重复的模拟流程，不是真实AI推理。</p>
<div class="m2-note"><strong>先记录，再求证</strong><p>已知演示素材按SHA-256匹配学名，再由物种服务核验。未命中或物种不可用时待鉴定；不提供真实模型置信度。</p></div>
<form id="m2TaskCreate" action="${ctx}/identify/task" method="post">
<input type="hidden" name="fileId" id="m2TaskFileId" value="<c:out value='${uploadedFile.fileId}'/>">
<input type="hidden" name="csrfToken" value="<c:out value='${uploadCsrf}'/>"><input type="hidden" name="submissionToken" value="<c:out value='${submissionToken}'/>">
<fieldset id="m2-reference" hidden><legend>参考个体（不凭同物种认定同一个体）</legend><label>物种<select class="sz-field" id="m2-individual-species"><option value="">请选择物种</option><c:forEach items="${individualSpecies}" var="s"><option value="${s.id}"><c:out value="${s.nameCn}"/></option></c:forEach></select></label><label>本单位有效个体<select class="sz-field" name="individualId" id="m2-individual-options"><option value="">先选择物种</option></select></label><label>本人合法参考图片<select class="sz-field" name="referenceFileId"><option value="">请选择参考素材</option><c:forEach items="${referenceFiles}" var="f"><c:if test="${f.mediaType == 'IMAGE'}"><option value="${f.fileId}">#${f.fileId} <c:out value="${f.originalName}"/></option></c:if></c:forEach></select></label><p>请从已有个体档案和本人文件中选择。仅SHA相同副本产生“待人工确认”候选，不提供相似度。</p></fieldset><button class="sz-button sz-button-primary m2-start" type="submit" id="m2CreateButton" <c:if test="${empty uploadedFile}">disabled</c:if>>开始模拟识别 →</button>
</form><p class="m2-muted m2-small">计数仅命中已人工标注的航拍演示图时生成结果；比对仅对同图副本产生待人工确认候选。未知素材保持待处理。</p>
<a class="m2-text-link" href="${ctx}/identify/file/list">从已上传文件继续 ↗</a>
</aside></div><noscript><p class="sz-alert sz-alert-error">本地图片上传需要JavaScript；已上传图片可从“我的文件”进入创建任务。</p></noscript>
</section><script src="${ctx}/static/js/identify/task-create.js" defer></script>
