<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<%-- 移动首页：四个主入口 + 扩展入口；游客先看预览页，登录后进真实功能页 --%>
<c:set var="identifyHref" value="${empty loginUser ? ctx.concat('/preview/identify') : ctx.concat('/identify/file/list')}"/>
<c:set var="audioHref" value="${empty loginUser ? ctx.concat('/preview/audio') : ctx.concat('/audio/task/new')}"/>
<c:set var="qaHref" value="${empty loginUser ? ctx.concat('/preview/qa') : ctx.concat('/qa/session/list')}"/>
<c:set var="expertHref" value="${empty loginUser ? ctx.concat('/preview/expertQ') : ctx.concat('/expert/question/list')}"/>
<c:set var="fieldHref" value="${empty loginUser ? ctx.concat('/preview/field') : ctx.concat('/field/tasks')}"/>

<section class="sz-mobile-hero">
    <p class="sz-eyebrow">在身边，发现自然</p>
    <h1>把自然，<br>装进口袋。</h1>
    <p>记录一片叶，倾听一声鸟鸣。<br>让每次好奇都有迹可循。</p>
    <div class="sz-mobile-hero-actions">
        <a class="sz-button sz-button-primary" href="${ctx}/species/list">探索物种图鉴 →</a>
        <c:choose>
            <c:when test="${empty loginUser}"><a class="sz-button" href="${ctx}/login" data-auth-open="login">登录 / 注册</a></c:when>
            <c:otherwise><a class="sz-button" href="${ctx}/mobile/mine">我的</a></c:otherwise>
        </c:choose>
    </div>
</section>

<section>
    <div class="sz-mobile-section-heading"><h2>四种方式，认识自然</h2></div>
    <div class="sz-mobile-feature-grid">
        <a href="${identifyHref}"><span>01 / 影像</span><strong>识图</strong><p>上传照片，保留观察线索。</p></a>
        <a href="${audioHref}"><span>02 / 声音</span><strong>知音</strong><p>听见自然，记录发现。</p></a>
        <a href="${ctx}/species/list"><span>03 / 图鉴</span><strong>知识</strong><p>沿着分类，探索生命。</p></a>
        <a href="${qaHref}"><span>04 / 问答</span><strong>知道</strong><p>带着问题，继续求知。</p></a>
    </div>
</section>

<section>
    <div class="sz-mobile-section-heading"><h2>更多入口</h2></div>
    <div class="sz-mobile-feature-grid">
        <a href="${expertHref}"><span>专家协作</span><strong>专家问答</strong><p>拿不准的物种，交给专家确认。</p></a>
        <a href="${fieldHref}"><span>调查作业</span><strong>野外作业</strong><p>任务、计划点与样线、现场采集。</p></a>
    </div>
    <nav class="sz-mobile-more-links" aria-label="公开内容与我的">
        <a class="sz-mobile-menu-link" href="${ctx}/community/posts">自然社区<span aria-hidden="true">›</span></a>
        <a class="sz-mobile-menu-link" href="${ctx}/mobile/directory">分类目录<span aria-hidden="true">›</span></a>
        <a class="sz-mobile-menu-link" href="${ctx}/qa/public">已公开问答<span aria-hidden="true">›</span></a>
        <a class="sz-mobile-menu-link" href="${ctx}/observations">公众观察<span aria-hidden="true">›</span></a>
        <a class="sz-mobile-menu-link" href="${ctx}/announcements">平台公告<span aria-hidden="true">›</span></a>
        <a class="sz-mobile-menu-link" href="${ctx}/science">科普频道<span aria-hidden="true">›</span></a>
        <a class="sz-mobile-menu-link" href="${ctx}/mobile/mine">我的<span aria-hidden="true">›</span></a>
    </nav>
</section>

<section class="sz-mobile-note">
    <p class="sz-eyebrow">一起观察，一起求知</p>
    <h2>分享你的自然手记。</h2>
    <p>公开图鉴、科普、公告与社区无需登录即可浏览；上传、问答和个人记录需要登录。</p>
    <a class="sz-text-link" href="${ctx}/community/posts">浏览自然社区 →</a>
</section>
