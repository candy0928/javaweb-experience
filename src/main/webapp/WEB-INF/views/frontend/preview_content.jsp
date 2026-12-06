<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<section class="sz-public-section sz-preview">
    <p class="sz-eyebrow">游客预览</p>
    <h1 class="sz-preview-title sz-serif">
        <c:out value="${previewTitle}"/>
        <span class="sz-preview-badge">需登录</span>
    </h1>
    <p class="sz-preview-lead"><c:out value="${previewLead}"/></p>

    <ul class="sz-preview-points">
        <c:forEach items="${previewPoints}" var="point">
            <li><c:out value="${point}"/></li>
        </c:forEach>
    </ul>

    <%-- 示意卡片：全部为示例文案，不查询任何业务数据 --%>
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

    <div class="sz-preview-actions">
        <a class="sz-button sz-button-primary" href="${ctx}${previewTarget}" data-auth-open="login">登录后开始使用</a>
        <a class="sz-text-link" href="${ctx}/species/list">先逛逛物种图鉴 →</a>
    </div>
    <p class="sz-preview-note">提示：该模块的操作需要登录账号。游客可以浏览图鉴、科普与公开社区，无需登录。</p>
</section>
