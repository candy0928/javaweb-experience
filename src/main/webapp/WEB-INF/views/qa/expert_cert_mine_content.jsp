<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<link rel="stylesheet" href="${ctx}/static/css/m5-question.css?v=20261211b">
<div class="m5-question m5-cert"><section class="sz-panel">
<c:if test="${not empty successMessage}"><p class="sz-alert sz-alert-info" role="status"><c:out value="${successMessage}"/></p></c:if>
<p class="m5-cert-lead">提交后由管理员审核，结果可在站内通知查看。</p>

<c:if test="${not empty profile}">
<section class="m5-cert-status" data-profile-id="${profile.id}">
    <h2>当前状态：<c:out value="${profile.statusLabel}"/></h2>
    <p>方向：<c:out value="${profile.direction}"/></p>
    <p class="m5-prose">简介：<c:out value="${profile.intro}"/></p>
    <p>最近审核意见：<c:out value="${profile.auditOpinion}"/></p>
    <p>最近审核时间：<fmt:formatDate value="${profile.auditTime}" pattern="yyyy-MM-dd HH:mm"/></p>
</section>
</c:if>

<c:choose>
<c:when test="${empty profile or profile.certStatus == 'REJECTED'}">
<c:url var="apply" value="/expert/cert/apply"/>
<form id="apply-form" class="m5-cert-form" method="post" action="${apply}">
    <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
    <label for="direction">专业方向</label>
    <input class="sz-field" id="direction" name="direction" required maxlength="50" placeholder="如：植物分类、鸟类识别" value="<c:out value='${profile.direction}'/>">
    <label for="intro">简介</label>
    <textarea class="sz-field" id="intro" name="intro" maxlength="4000" rows="6" placeholder="介绍你的研究方向与相关经历"><c:out value="${profile.intro}"/></textarea>
    <button class="sz-button sz-button-primary" type="submit">${empty profile ? '提交申请' : '重新提交'}</button>
    <span role="status" class="sz-state sz-state-loading" hidden>正在提交…</span>
</form>
</c:when>
<c:otherwise><p class="m5-cert-state">当前状态不允许自行修改；如需变更，请联系管理员。</p></c:otherwise>
</c:choose>

<c:if test="${canAudit}"><c:url var="review" value="/expert/cert/review"/><p class="m5-cert-audit"><a class="sz-text-link" href="${review}">前往认证审核列表 →</a></p></c:if>
<p class="sz-state sz-state-error" role="alert" hidden>请求失败，请刷新后核对状态。</p>
</section></div>
