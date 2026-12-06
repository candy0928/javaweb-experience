<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<link rel="stylesheet" href="${ctx}/static/css/m5-question.css">
<div class="m5-question">
<c:if test="${not empty successMessage}"><p class="sz-alert sz-alert-info" role="status"><c:out value="${successMessage}"/></p></c:if>
<section class="sz-panel" data-question-id="${question.id}" data-question-state="${question.status}" data-question-version="${question.version}"><p><c:out value="${question.questionNo}"/></p><h2><c:out value="${question.title}"/></h2><p>当前状态：<strong><c:out value="${question.statusLabel}"/></strong></p><p>提问者：<c:out value="${question.askerName}"/>；受理专家：<c:out value="${question.expertName}" default="待分派"/></p><p>方向：<c:out value="${question.direction}"/></p><p class="m5-prose"><c:out value="${question.background}"/></p></section>
<section class="sz-panel" data-question-attachments data-question-id="${question.id}">
<h2>问题附件</h2>
<c:choose>
<c:when test="${empty attachments}"><p class="sz-state sz-state-empty">暂无附件。</p></c:when>
<c:otherwise>
<div class="m5-attachments">
<c:forEach items="${attachments}" var="attachment">
<c:url var="contentUrl" value="/api/file/biz/QUESTION/${question.id}/content"><c:param name="fileId" value="${attachment.fileId}"/></c:url>
<figure data-file-id="<c:out value='${attachment.fileId}'/>" data-media-type="<c:out value='${attachment.mediaType}'/>">
<c:choose>
<c:when test="${attachment.mediaType == 'IMAGE'}"><img src="<c:out value='${contentUrl}'/>" alt="问题附件" loading="lazy"></c:when>
<c:when test="${attachment.mediaType == 'AUDIO'}"><audio controls preload="none" src="<c:out value='${contentUrl}'/>"></audio></c:when>
<c:otherwise><a href="<c:out value='${contentUrl}'/>">查看附件</a></c:otherwise>
</c:choose>
<figcaption>附件 #<c:out value="${attachment.fileId}"/></figcaption>
</figure>
</c:forEach>
</div>
</c:otherwise>
</c:choose>
</section>
<c:if test="${canDispatch and question.status == 'UNASSIGNED'}"><section class="sz-panel"><h2>分派专家</h2><c:choose><c:when test="${empty experts}"><p class="sz-state sz-state-empty">暂无有效认证专家，请先完成专家认证。</p></c:when><c:otherwise>
<form action="${ctx}/expert/question/${question.id}/assign" method="post" data-question-submit><input type="hidden" name="expectedVersion" value="${question.version}"><input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>"><label>专家<select class="sz-field" name="expertId" required><c:forEach items="${experts}" var="expert"><option value="${expert.id}"><c:out value="${expert.realName}"/></option></c:forEach></select></label><button class="sz-button sz-button-primary" type="submit">分派</button><span role="status" data-question-loading hidden>正在提交…</span></form>
</c:otherwise></c:choose></section></c:if>
<c:if test="${isExpert and actorId == question.expertId and question.status == 'ASSIGNED'}"><section class="sz-panel"><h2>接收或拒收</h2>
<form action="${ctx}/expert/question/${question.id}/accept" method="post" data-question-submit><input type="hidden" name="expectedVersion" value="${question.version}"><input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>"><button class="sz-button sz-button-primary" type="submit">接收问题</button><span data-question-loading hidden role="status">正在提交…</span></form>
<form action="${ctx}/expert/question/${question.id}/reject" method="post" data-question-submit><input type="hidden" name="expectedVersion" value="${question.version}"><input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>"><label>拒收原因<textarea class="sz-field" name="reason" required maxlength="400"></textarea></label><button class="sz-button" type="submit">拒收</button><span data-question-loading hidden role="status">正在提交…</span></form>
</section></c:if>
<section class="sz-panel"><h2>专家答复与补充要求</h2>
<c:forEach items="${replies}" var="reply"><article><h3><c:out value="${reply.typeLabel}"/></h3><p><c:out value="${reply.authorName}"/> · <fmt:formatDate value="${reply.createTime}" pattern="yyyy-MM-dd HH:mm:ss"/></p><p class="m5-prose"><c:out value="${reply.content}"/></p></article></c:forEach>
<c:if test="${empty replies}"><p class="sz-state sz-state-empty">暂无专家答复。</p></c:if>
<h2>提问者补充</h2><c:forEach items="${supplements}" var="supplement"><article><p><c:out value="${supplement.authorName}"/> · <fmt:formatDate value="${supplement.createTime}" pattern="yyyy-MM-dd HH:mm:ss"/></p><p class="m5-prose"><c:out value="${supplement.content}"/></p></article></c:forEach><c:if test="${empty supplements}"><p class="sz-state sz-state-empty">暂无补充说明。</p></c:if></section>
<c:if test="${isExpert and actorId == question.expertId and question.status == 'IN_PROGRESS'}"><section class="sz-panel"><h2>处理问题</h2>
<form action="${ctx}/expert/question/${question.id}/request-supplement" method="post" data-question-submit><input type="hidden" name="expectedVersion" value="${question.version}"><input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>"><label>需要补充的说明<textarea class="sz-field" name="content" required maxlength="4000" rows="3"></textarea></label><button class="sz-button" type="submit">请求补充</button><span role="status" data-question-loading hidden>正在提交…</span></form>
<form action="${ctx}/expert/question/${question.id}/answer" method="post" data-question-submit><input type="hidden" name="expectedVersion" value="${question.version}"><input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>"><label>正式答复<textarea class="sz-field" name="content" required maxlength="4000" rows="5"></textarea></label><button class="sz-button sz-button-primary" type="submit">提交正式答复</button><span role="status" data-question-loading hidden>正在提交…</span></form>
</section></c:if>
<c:if test="${actorId == question.askerId and question.status == 'NEED_SUPPLEMENT'}"><section class="sz-panel"><h2>补充说明</h2><form action="${ctx}/expert/question/${question.id}/supplement" method="post" data-question-submit><input type="hidden" name="expectedVersion" value="${question.version}"><input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>"><div class="m5-attachment-upload" data-m5-upload data-upload-url="${ctx}/api/file/upload" data-upload-csrf="<c:out value='${uploadCsrf}'/>"><label>补充附件（可选，最多 10 个，图片或音频）<input type="file" accept="image/jpeg,image/png,audio/mpeg,audio/wav" data-m5-upload-input></label><button type="button" class="sz-button" data-m5-upload-button>上传附件</button><button type="button" class="sz-button" data-m5-upload-clear>移除已选</button><p class="m5-attachment-status" data-m5-upload-status role="status"></p><ul class="m5-attachment-list" data-m5-upload-list></ul></div><input type="hidden" name="fileIds" data-m5-upload-ids value=""><label>说明正文<textarea class="sz-field" name="content" required maxlength="4000" rows="4"></textarea></label><button class="sz-button sz-button-primary" type="submit">提交补充</button><span role="status" data-question-loading hidden>正在提交…</span></form></section></c:if>
<c:if test="${question.status == 'ANSWERED' and (actorId == question.askerId or canClose)}"><section class="sz-panel"><h2>关闭问题</h2><form action="${ctx}/expert/question/${question.id}/close" method="post" data-question-submit><input type="hidden" name="expectedVersion" value="${question.version}"><input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>"><label>关闭原因<c:if test="${actorId != question.askerId}">（管理员代关必填）</c:if><textarea class="sz-field" name="reason" maxlength="400" ${actorId != question.askerId ? 'required' : ''}></textarea></label><button class="sz-button" type="submit">确认关闭</button><span role="status" data-question-loading hidden>正在提交…</span></form></section></c:if>
<section class="sz-panel"><c:url var="list" value="/expert/question/list"/><a class="sz-button" href="${list}">返回问题列表</a><p class="sz-state sz-state-error" role="alert" hidden>请求失败，请刷新核实问题状态。</p><p class="sz-state sz-state-loading" role="status" hidden>正在加载…</p></section>
<script src="${ctx}/static/js/m5-question.js?v=20261206b" defer></script>

</div>
