<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>

<section class="sz-panel sz-module-content sz-qa-content">
<header class="sz-panel-heading"><h2><c:out value="${detail.session.title}"/></h2><span class="sz-badge ${detail.resultSource == 'MODEL' ? 'sz-badge-success' : 'sz-badge'}">${detail.resultSource == 'MODEL' ? '大模型回答' : '模拟问答'}</span></header>
<c:url var="listUrl" value="/qa/session/list"/><a href="${listUrl}">返回我的会话</a>
<c:choose>
    <c:when test="${detail.resultSource == 'MODEL'}"><p role="note">当前回答来源：<c:out value="${detail.resultSourceLabel}"/>（DeepSeek，通过平台接口配置接入）。回答由大模型生成，可能不准确；附列知识为平台检索到的相关条目，仅作参考。无知识来源时不生成引用。</p></c:when>
    <c:otherwise><p role="note">当前回答来源：<c:out value="${detail.resultSourceLabel}"/>（<c:out value="${detail.resultSource}"/>）。仅模板/关键词模拟，未接入真实大模型；附列知识仅为相关参考，不表示模拟回答已由来源证实；无知识来源时不生成引用。</p></c:otherwise>
</c:choose>
<c:if test="${not empty errorMessage}"><p role="alert"><c:out value="${errorMessage}"/></p></c:if>
<section aria-label="问答历史">
<c:if test="${empty detail.messages}"><p>暂无消息，发送第一个问题。</p></c:if>
<c:forEach items="${detail.messages}" var="message"><article data-message-id="${message.id}">
<h2><c:out value="${message.typeLabel}"/> <c:out value="${message.modeLabel}"/></h2>
<p class="sz-preserve-lines"><c:out value="${message.content}"/></p><time><fmt:formatDate value="${message.createTime}" pattern="yyyy-MM-dd HH:mm:ss"/></time>
<c:if test="${message.msgType == 'BOT'}"><ul>
<c:forEach items="${message.references}" var="ref"><li><c:out value="${ref.refTypeLabel}"/> #<c:out value="${ref.refId}"/>：<c:choose><c:when test="${ref.available}"><c:choose><c:when test="${not empty ref.linkUrl}"><a class="sz-text-link" href="${ctx}${ref.linkUrl}"><c:out value="${ref.refDesc}"/></a></c:when><c:otherwise><c:out value="${ref.refDesc}"/></c:otherwise></c:choose></c:when><c:otherwise>该知识来源当前不可用</c:otherwise></c:choose></li></c:forEach>
<c:if test="${empty message.references}"><li>暂无可用引用</li></c:if></ul>
<c:if test="${canAsk}"><p class="qa-expert-action"><c:url var="transfer" value="/expert/question/new"><c:param name="sourceType" value="CHAT_MESSAGE"/><c:param name="sourceId" value="${message.id}"/></c:url><a class="sz-button" data-expert-transfer="CHAT_MESSAGE" aria-label="基于本条回答继续请教专家" href="<c:out value='${transfer}'/>">继续请教专家</a></p></c:if>
</c:if>
</article></c:forEach></section>
<c:url var="sendUrl" value="/qa/session/${detail.session.id}/message"/>
<form id="question-form" method="post" action="${sendUrl}">
<input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
<label for="question">问题（最多2000个字符）</label><textarea id="question" name="question" maxlength="2000" required rows="4"></textarea>
<button id="send-button" type="submit">发送问题</button></form>
</section>
<script>document.getElementById('question-form').addEventListener('submit',function(){document.getElementById('send-button').disabled=true;});</script>
