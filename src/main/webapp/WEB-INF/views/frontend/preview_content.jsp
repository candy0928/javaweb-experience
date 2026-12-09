<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:if test="${previewModule eq 'qa'}"><link rel="stylesheet" href="${ctx}/static/css/m5-question.css?v=20261208c"></c:if>
<section class="sz-public-section sz-preview">
    <c:if test="${previewModule ne 'qa'}"><p class="sz-eyebrow">游客预览</p></c:if>
    <h1 class="sz-preview-title sz-serif">
        <c:out value="${previewTitle}"/>
        <c:if test="${previewModule ne 'qa'}"><span class="sz-preview-badge">需登录</span></c:if>
    </h1>
    <p class="sz-preview-lead"><c:choose><c:when test="${previewModule eq 'qa'}">心有所问，知有所源。</c:when><c:otherwise><c:out value="${previewLead}"/></c:otherwise></c:choose></p>

    <ul class="sz-preview-points">
        <c:forEach items="${previewPoints}" var="point">
            <li><c:out value="${point}"/></li>
        </c:forEach>
    </ul>

    <%-- 知道：游客可直接输入问题，点「新建对话」走现有登录路由（不建游客会话、不调问答接口） --%>
    <c:if test="${previewModule eq 'qa'}">
    <section class="m5-guest-ask">
        <label class="m5-visually-hidden" for="guest-question">输入你的问题</label>
        <input id="guest-question" class="m5-guest-ask-input" type="text" maxlength="200" autocomplete="off" placeholder="有什么想了解的？输入你的问题……">
        <a id="guest-ask-submit" class="m5-chat-btn m5-chat-btn-primary" href="${ctx}/login?redirect=%2Fqa%2Fsession%2Flist">新建对话</a>
    </section>
    <script>(function(){var i=document.getElementById('guest-question');var b=document.getElementById('guest-ask-submit');if(!i||!b)return;i.addEventListener('keydown',function(e){if(e.key==='Enter'){e.preventDefault();window.location.href=b.getAttribute('href');}});})();</script>
    </c:if>

    <%-- 示意卡片：全部为示例文案，不查询任何业务数据；「知道」不需要示例卡 --%>
    <c:if test="${previewModule ne 'qa'}">
    <div class="sz-preview-demo">
        <article class="sz-preview-card">
            <span class="sz-preview-tag">示例 · 结果</span>
            <h2>珠颈斑鸠</h2>
            <p class="sz-preview-latin">Spilopelia chinensis</p>
            <p>候选置信度 <strong>92%</strong>，来源标注「模拟识别结果」。</p>
        </article>
        <article class="sz-preview-card">
            <span class="sz-preview-tag">示例 · 任务</span>
            <h2>校园银杏观察</h2>
            <p class="sz-preview-latin">2026-12-05 · 已完成</p>
            <p>3 个计划点，2 张照片，1 段声音。</p>
        </article>
        <article class="sz-preview-card">
            <span class="sz-preview-tag">示例 · 档案</span>
            <h2>银杏</h2>
            <p class="sz-preview-latin">Ginkgo biloba</p>
            <p>图像 1 份 · 音频 0 份 · 知识关系 3 条。</p>
        </article>
    </div>
    </c:if>

    <%-- 专家问答页：下方展示已公开问答（3 条） --%>
    <c:if test="${not empty publicQuestions}">
        <section class="sz-preview-qa" aria-label="已公开问答">
            <h2>已公开问答</h2>
            <p class="sz-hint">仅展示提问人同意公开、且专家已答复的问题；个人会话不会出现在这里。</p>
            <div class="sz-qa-list">
                <c:forEach items="${publicQuestions}" var="q">
                    <article class="sz-qa-item">
                        <h3><c:out value="${q.title}"/></h3>
                        <p class="sz-qa-meta">
                            <c:if test="${not empty q.expertName}">答复专家：<c:out value="${q.expertName}"/></c:if>
                            <c:if test="${not empty q.answeredDate}"> · <c:out value="${q.answeredDate}"/></c:if>
                        </p>
                        <p class="sz-qa-excerpt"><c:out value="${q.firstReply}"/></p>
                    </article>
                </c:forEach>
            </div>
        </section>
    </c:if>

    <div class="sz-preview-actions${previewModule eq 'qa' ? ' m5-guest-actions' : ''}">
        <a class="sz-button sz-button-primary" href="${ctx}${previewTarget}" data-auth-open="login">${previewModule eq 'qa' ? '登录' : '登录后开始使用'}</a>
        <a class="sz-text-link" href="${ctx}/species/list">先逛逛物种图鉴 →</a>
    </div>
    <c:if test="${previewModule ne 'qa'}"><p class="sz-preview-note">提示：该模块的操作需要登录账号。游客可以浏览图鉴、科普与公开社区，无需登录。</p></c:if>
</section>
