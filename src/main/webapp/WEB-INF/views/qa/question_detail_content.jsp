<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:if test="${not empty successMessage}"><p class="sz-alert sz-alert-info" role="status"><c:out value="${successMessage}"/></p></c:if>
<section class="sz-panel" data-question-id="${question.id}" data-question-state="${question.status}"><p><c:out value="${question.questionNo}"/></p><h2><c:out value="${question.title}"/></h2><p>当前状态：<strong><c:out value="${question.statusLabel}"/></strong></p><p>提问者：<c:out value="${question.askerName}"/>；受理专家：<c:out value="${question.expertName}" default="待分派"/></p><p>方向：<c:out value="${question.direction}"/></p><p><c:out value="${question.background}"/></p></section>
<c:if test="${canDispatch and question.status == 'UNASSIGNED'}"><section class="sz-panel"><h2>分派专家</h2><c:choose><c:when test="${empty experts}"><p class="sz-state sz-state-empty">暂无有效认证专家，请先完成专家认证。</p></c:when><c:otherwise>
<form action="${ctx}/expert/question/${question.id}/assign" method="post" data-question-submit><input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>"><label>专家<select name="expertId" required><c:forEach items="${experts}" var="expert"><option value="${expert.id}"><c:out value="${expert.realName}"/></option></c:forEach></select></label><button class="sz-button sz-button-primary" type="submit">分派</button><span role="status" data-question-loading hidden>正在提交…</span></form>
</c:otherwise></c:choose></section></c:if>
<c:if test="${isExpert and actorId == question.expertId and question.status == 'ASSIGNED'}"><section class="sz-panel"><h2>接收或拒收</h2>
<form action="${ctx}/expert/question/${question.id}/accept" method="post" data-question-submit><input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>"><button class="sz-button sz-button-primary" type="submit">接收问题</button><span data-question-loading hidden role="status">正在提交…</span></form>
<form action="${ctx}/expert/question/${question.id}/reject" method="post" data-question-submit><input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>"><label>拒收原因<textarea name="reason" required maxlength="400"></textarea></label><button class="sz-button" type="submit">拒收</button><span data-question-loading hidden role="status">正在提交…</span></form>
</section></c:if>
<section class="sz-panel"><c:url var="list" value="/expert/question/list"/><a class="sz-button" href="${list}">返回问题列表</a><p class="sz-state sz-state-error" role="alert" hidden>请求失败，请刷新核实问题状态。</p><p class="sz-state sz-state-loading" role="status" hidden>正在加载…</p></section>
<script src="${ctx}/static/js/m5-question.js" defer></script>
