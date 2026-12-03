<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<!DOCTYPE html><html lang="zh-CN"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>会话详情 · 森知</title><c:url var="cssUrl" value="/static/css/app.css"/><link rel="stylesheet" href="${cssUrl}"></head>
<body><header class="topbar"><h1><c:out value="${detail.session.title}"/></h1></header><main class="container">
<c:url var="listUrl" value="/qa/session/list"/><a href="${listUrl}">返回我的会话</a>
<p role="note">当前回答来源：<c:out value="${detail.resultSourceLabel}"/>（<c:out value="${detail.resultSource}"/>）。仅模板/关键词模拟，未接入真实大模型；无知识来源时不生成引用。</p>
<c:if test="${not empty errorMessage}"><p role="alert"><c:out value="${errorMessage}"/></p></c:if>
<section aria-label="问答历史">
<c:if test="${empty detail.messages}"><p>暂无消息，发送第一个问题。</p></c:if>
<c:forEach items="${detail.messages}" var="message"><article data-message-id="${message.id}">
<h2><c:out value="${message.typeLabel}"/> <c:out value="${message.modeLabel}"/></h2>
<p style="white-space:pre-wrap"><c:out value="${message.content}"/></p><time><fmt:formatDate value="${message.createTime}" pattern="yyyy-MM-dd HH:mm:ss"/></time>
<c:if test="${message.msgType == 'BOT'}"><ul>
<c:forEach items="${message.references}" var="ref"><li><c:out value="${ref.refTypeLabel}"/> #<c:out value="${ref.refId}"/>：<c:out value="${ref.refDesc}"/></li></c:forEach>
<c:if test="${empty message.references}"><li>暂无可用引用</li></c:if></ul>
<c:if test="${canAsk}"><c:url var="transfer" value="/expert/question/new"><c:param name="sourceType" value="CHAT_MESSAGE"/><c:param name="sourceId" value="${message.id}"/></c:url><a href="<c:out value='${transfer}'/>">转专家</a></c:if>
</c:if>
</article></c:forEach></section>
<c:url var="sendUrl" value="/qa/session/${detail.session.id}/message"/>
<form id="question-form" method="post" action="${sendUrl}">
<input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
<label for="question">问题（最多2000个字符）</label><textarea id="question" name="question" maxlength="2000" required rows="4"></textarea>
<button id="send-button" type="submit">发送问题</button></form>
</main><script>document.getElementById('question-form').addEventListener('submit',function(){document.getElementById('send-button').disabled=true;});</script></body></html>
