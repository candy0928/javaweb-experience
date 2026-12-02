<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<link rel="stylesheet" href="${ctx}/static/css/m5-question.css">
<div class="m5-question"><section class="sz-panel">
<c:url var="sessions" value="/qa/session/list"/><a href="${sessions}">返回问答会话</a>
<c:if test="${canAudit}"><c:url var="review" value="/expert/cert/review"/><a href="${review}">认证审核列表</a></c:if>
<c:if test="${not empty successMessage}"><p role="status"><c:out value="${successMessage}"/></p></c:if>
<p>本轮提供文本申请与审核；证明附件接口尚未接入。审核后可在站内通知查看结果，当前结果以本页状态为准。</p>
<c:if test="${not empty profile}"><section data-profile-id="${profile.id}"><h2>当前状态：<c:out value="${profile.statusLabel}"/></h2>
<p>方向：<c:out value="${profile.direction}"/></p><p class="m5-prose">简介：<c:out value="${profile.intro}"/></p>
<p>最近审核意见：<c:out value="${profile.auditOpinion}"/></p><p>最近审核时间：<fmt:formatDate value="${profile.auditTime}" pattern="yyyy-MM-dd HH:mm:ss"/></p>
</section></c:if>
<c:choose><c:when test="${empty profile or profile.certStatus == 'REJECTED'}">
<c:url var="apply" value="/expert/cert/apply"/><form id="apply-form" method="post" action="${apply}">
<input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
<label for="direction">专业方向</label><input class="sz-field" id="direction" name="direction" required maxlength="50" value="<c:out value='${profile.direction}'/>">
<label for="intro">简介（最多4000字符）</label><textarea class="sz-field" id="intro" name="intro" maxlength="4000" rows="5"><c:out value="${profile.intro}"/></textarea>
<button class="sz-button" type="submit">${empty profile ? '提交申请' : '修改后重新提交'}</button></form>
</c:when><c:otherwise><p>当前状态不允许自行修改或重新提交；已认证档案保留，撤销后不能自行重提。</p></c:otherwise></c:choose>
<p class="sz-state sz-state-error" role="alert" hidden>请求失败，请刷新后核对状态。</p>
<p class="sz-state sz-state-loading" role="status" hidden>正在加载…</p>
</section></div>
