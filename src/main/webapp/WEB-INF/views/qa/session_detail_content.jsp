<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<link rel="stylesheet" href="${ctx}/static/css/m5-question.css?v=20261223b">
<section class="m5-chatroom">

<header class="m5-chat-head">
    <div class="m5-chat-head-main">
        <h2 class="m5-chat-title"><c:out value="${detail.session.title}"/></h2>
        <span class="m5-chat-status ${detail.resultSource == 'MODEL' ? 'is-model' : ''}">${detail.resultSource == 'MODEL' ? '大模型回答' : '模拟问答'}</span>
    </div>
    <c:url var="listUrl" value="/qa/session/list"/>
    <a class="m5-chat-back" href="${listUrl}">返回我的会话</a>
</header>

<p class="m5-chat-hint" role="note">
    <c:choose>
        <c:when test="${detail.resultSource == 'MODEL'}">当前使用大模型回答（DeepSeek），回答可能不准确，仅供参考。</c:when>
        <c:otherwise>当前使用模拟问答，尚未接入真实大模型。</c:otherwise>
    </c:choose>
</p>
<c:if test="${not empty errorMessage}"><p class="m5-chat-error" role="alert"><c:out value="${errorMessage}"/></p></c:if>

<div class="m5-chat-body" id="chat-body">
<c:choose>
    <c:when test="${empty detail.messages}">
    <section class="m5-chat-welcome">
        <span class="m5-chat-welcome-mark" aria-hidden="true">
            <svg viewBox="0 0 24 24" width="26" height="26" fill="none" stroke="currentColor" stroke-width="1.5"
                 stroke-linecap="round" stroke-linejoin="round">
                <path d="M12 3c4.4 0 8 3.1 8 7s-3.6 7-8 7c-.9 0-1.8-.1-2.6-.4L4 18l1.2-3.6C4.4 13 4 11.6 4 10c0-3.9 3.6-7 8-7z"/>
                <path d="M9 9.5h6M9 12.5h4"/>
            </svg>
        </span>
        <h2>你好，欢迎来到森知</h2>
        <p>你可以向我询问野生动植物相关知识</p>
        <div class="m5-chat-suggest" data-suggest-list>
            <button type="button" class="m5-suggest" data-suggest="银杏为什么被称为活化石？">银杏为什么被称为活化石？</button>
            <button type="button" class="m5-suggest" data-suggest="如何区分麻雀和山麻雀？">如何区分麻雀和山麻雀？</button>
            <button type="button" class="m5-suggest" data-suggest="常见鸟类有哪些保护措施？">常见鸟类有哪些保护措施？</button>
        </div>
    </section>
    </c:when>
    <c:otherwise>
    <ol class="m5-chat-thread">
        <c:forEach items="${detail.messages}" var="message">
        <li class="m5-msg ${message.msgType == 'USER' ? 'm5-msg-user' : 'm5-msg-bot'}" data-message-id="${message.id}">
            <div class="m5-bubble">
                <p class="m5-msg-text sz-preserve-lines"><c:out value="${message.content}"/></p>
                <c:if test="${message.msgType == 'BOT'}">
                <div class="m5-refs">
                    <span class="m5-refs-title">知识引用</span>
                    <ul>
                        <c:forEach items="${message.references}" var="ref">
                            <li>
                                <c:choose>
                                    <c:when test="${ref.available}">
                                        <c:choose>
                                            <c:when test="${not empty ref.linkUrl}">
                                                <a class="sz-text-link" href="${ctx}${ref.linkUrl}"><c:out value="${ref.refDesc}"/></a>
                                            </c:when>
                                            <c:otherwise><c:out value="${ref.refDesc}"/></c:otherwise>
                                        </c:choose>
                                    </c:when>
                                    <c:otherwise>该知识来源当前不可用</c:otherwise>
                                </c:choose>
                            </li>
                        </c:forEach>
                        <c:if test="${empty message.references}"><li>暂无可用引用</li></c:if>
                    </ul>
                </div>
                <c:if test="${canAsk}">
                <c:url var="transfer" value="/expert/question/new">
                    <c:param name="sourceType" value="CHAT_MESSAGE"/>
                    <c:param name="sourceId" value="${message.id}"/>
                </c:url>
                <a class="m5-transfer" data-expert-transfer="CHAT_MESSAGE" href="<c:out value='${transfer}'/>">继续请教专家 →</a>
                </c:if>
                </c:if>
            </div>
            <time class="m5-msg-time"><fmt:formatDate value="${message.createTime}" pattern="MM-dd HH:mm"/></time>
        </li>
        </c:forEach>
    </ol>
    </c:otherwise>
</c:choose>
</div>

<c:url var="sendUrl" value="/qa/session/${detail.session.id}/message"/>
<form class="m5-composer" id="question-form" method="post" action="${sendUrl}">
    <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
    <label class="m5-visually-hidden" for="question">输入你想了解的问题</label>
    <textarea id="question" name="question" maxlength="2000" required rows="1" placeholder="输入你想了解的问题……"></textarea>
    <button id="send-button" class="m5-send" type="submit" aria-label="发送问题">
        <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.8"
             stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
            <path d="M4 12l16-8-6 8 6 8-16-8z"/>
        </svg>
    </button>
</form>
</section>
<script>
(function () {
    var form = document.getElementById('question-form');
    var box = document.getElementById('question');
    var submit = document.getElementById('send-button');
    if (form && box) {
        var grow = function () { box.style.height = 'auto'; box.style.height = Math.min(box.scrollHeight, 160) + 'px'; };
        box.addEventListener('input', grow);
        grow();
        form.addEventListener('submit', function () { if (submit) { submit.disabled = true; } });
    }
    var list = document.querySelector('[data-suggest-list]');
    if (list && form && box) {
        list.addEventListener('click', function (e) {
            var btn = e.target.closest('[data-suggest]');
            if (!btn) return;
            box.value = btn.getAttribute('data-suggest');
            if (form.requestSubmit) { form.requestSubmit(); } else { form.submit(); }
        });
    }
    if (document.querySelector('.m5-chat-thread')) { window.scrollTo(0, document.body.scrollHeight); }
})();
</script>
