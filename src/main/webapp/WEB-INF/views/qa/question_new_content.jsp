<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<link rel="stylesheet" href="${ctx}/static/css/m5-question.css">
<section class="sz-panel m5-question">
<h2>向专家提问</h2>
<c:if test="${not empty prefill.sourceId and prefill.sourceType == 'IDENTIFY'}"><p>已从本人的识别结果预填，可修改标题和背景；机器识别结果不代表专家结论。</p></c:if>
<c:if test="${not empty prefill.sourceId and prefill.sourceType == 'CHAT_MESSAGE'}"><p>已从本人的模拟问答预填，可修改标题和背景；模拟回答不代表专家结论。</p></c:if>
<c:if test="${not empty prefill.speciesName}"><aside aria-label="物种引用" data-species-id="<c:out value='${prefill.speciesId}'/>"><h3><c:out value="${prefill.speciesName}"/></h3><p>档案建设中</p><p>名称来自已批准的物种种子，暂不提供详情跳转。</p></aside></c:if>
<c:if test="${not empty prefill.speciesId and empty prefill.speciesName}"><p>暂无可靠的物种名称映射。</p></c:if>
<c:if test="${not empty prefill.fileId and prefill.sourceType == 'IDENTIFY'}"><p>文件编号 <c:out value="${prefill.fileId}"/> 来自本人的识别任务；提交时将作为 QUESTION 附件与问题同事务绑定。</p></c:if>
<c:if test="${not empty prefill.fileId and prefill.sourceType != 'IDENTIFY'}"><p>文件编号 <c:out value="${prefill.fileId}"/> 已验证本人访问权限；提交时将作为 QUESTION 附件与问题同事务绑定。</p></c:if>
<div class="m5-attachment-upload" data-m5-upload data-upload-url="${ctx}/api/file/upload" data-upload-csrf="<c:out value='${uploadCsrf}'/>">
<h3>补充附件（可选，最多 10 个，图片或音频）</h3>
<p class="m5-attachment-hint">附件与问题在同一事务内绑定；上传完成前不能提交。</p>
<label>选择文件<input type="file" accept="image/jpeg,image/png,audio/mpeg,audio/wav" data-m5-upload-input></label>
<button type="button" class="sz-button" data-m5-upload-button>上传附件</button><button type="button" class="sz-button" data-m5-upload-clear>移除已选</button>
<p class="m5-attachment-status" data-m5-upload-status role="status"></p>
<ul class="m5-attachment-list" data-m5-upload-list></ul>
</div>
<c:url var="submit" value="/expert/question/create-from-source"/>
<form method="post" action="${submit}" data-question-submit>
<input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
<input type="hidden" name="formToken" value="<c:out value='${formToken}'/>">
<input type="hidden" name="sourceType" value="<c:out value='${prefill.sourceType}'/>">
<input type="hidden" name="sourceId" value="<c:out value='${prefill.sourceId}'/>">
<input type="hidden" name="speciesId" value="<c:out value='${prefill.speciesId}'/>">
<input type="hidden" name="fileId" value="<c:out value='${prefill.fileId}'/>">
<input type="hidden" name="fileIds" data-m5-upload-ids value="">
<label>标题<input class="sz-field" name="title" required maxlength="200" value="<c:out value='${prefill.title}'/>"></label>
<label>专业方向<select class="sz-field" name="direction">
    <option value="PLANT">植物方向</option>
    <option value="ANIMAL">动物方向</option>
    <option value="OTHER">其他/通用</option>
</select></label>
<label>背景说明<textarea class="sz-field" name="background" maxlength="4000" rows="8"><c:out value="${prefill.background}"/></textarea></label>
<button class="sz-button sz-button-primary" type="submit">提交问题</button><span role="status" data-question-loading hidden>正在提交…</span>
</form>
<c:url var="list" value="/expert/question/list"/><a href="${list}">返回我的专家问题</a>
<script src="${ctx}/static/js/m5-question.js?v=20261206b" defer></script>
</section>
