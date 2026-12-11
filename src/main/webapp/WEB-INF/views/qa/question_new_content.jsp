<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<link rel="stylesheet" href="${ctx}/static/css/m5-question.css?v=20261211f">
<section class="sz-public-section m5-ask-wrap">
<h1 class="m5-qa-title">向专家提问</h1>
<section class="sz-panel m5-question m5-ask">
<c:if test="${not empty prefill.sourceId and prefill.sourceType == 'IDENTIFY'}"><p class="m5-ask-hint">已从识别结果预填，可修改；机器结果不代表专家结论。</p></c:if>
<c:if test="${not empty prefill.sourceId and prefill.sourceType == 'CHAT_MESSAGE'}"><p class="m5-ask-hint">已从问答记录预填，可修改；模拟回答不代表专家结论。</p></c:if>
<c:if test="${not empty prefill.speciesName}"><aside class="m5-ask-species" aria-label="物种引用" data-species-id="<c:out value='${prefill.speciesId}'/>"><h3><c:out value="${prefill.speciesName}"/></h3><p>档案建设中</p></aside></c:if>

<c:url var="submit" value="/expert/question/create-from-source"/>
<form method="post" action="${submit}" data-question-submit>
<input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
<input type="hidden" name="formToken" value="<c:out value='${formToken}'/>">
<input type="hidden" name="sourceType" value="<c:out value='${prefill.sourceType}'/>">
<input type="hidden" name="sourceId" value="<c:out value='${prefill.sourceId}'/>">
<input type="hidden" name="speciesId" value="<c:out value='${prefill.speciesId}'/>">
<input type="hidden" name="fileId" value="<c:out value='${prefill.fileId}'/>">

<label class="m5-ask-field">标题 <em class="m5-req" aria-hidden="true">*</em>
    <input class="sz-field" name="title" required maxlength="200" value="<c:out value='${prefill.title}'/>">
</label>
<label class="m5-ask-field">专业方向 <em class="m5-req" aria-hidden="true">*</em>
    <select class="sz-field" name="direction">
        <option value="PLANT">植物方向</option>
        <option value="ANIMAL">动物方向</option>
        <option value="OTHER">其他/通用</option>
    </select>
</label>
<label class="m5-ask-field">背景说明 <em class="m5-req" aria-hidden="true">*</em>
    <textarea class="sz-field" name="background" maxlength="4000" rows="7"><c:out value="${prefill.background}"/></textarea>
</label>

<div class="m5-attachment-upload" data-m5-upload data-upload-url="${ctx}/api/file/upload" data-upload-csrf="<c:out value='${uploadCsrf}'/>">
    <h3>补充附件</h3>
    <div class="m5-attach-actions">
        <label class="m5-file-pick">选择文件<input type="file" accept="image/jpeg,image/png,audio/mpeg,audio/wav" data-m5-upload-input hidden></label>
        <button type="button" class="sz-button" data-m5-upload-button>上传附件</button>
        <button type="button" class="sz-button" data-m5-upload-clear>移除已选</button>
    </div>
    <p class="m5-attachment-status" data-m5-upload-status role="status"></p>
    <ul class="m5-attachment-list" data-m5-upload-list></ul>
    <input type="hidden" name="fileIds" data-m5-upload-ids value="">
</div>

<button class="sz-button sz-button-primary m5-ask-submit" type="submit">提交问题</button><span role="status" data-question-loading hidden>正在提交…</span>
</form>
<c:url var="list" value="/expert/question/list"/><a class="m5-ask-back" href="${list}">返回我的专家问题</a>
<script src="${ctx}/static/js/m5-question.js?v=20261206b" defer></script>
</section>
</section>
