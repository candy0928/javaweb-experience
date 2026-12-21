<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<%-- 移动首页：与桌面端首页同一套内容（sz-web68-hero + sz-web68-module-grid），窄屏由响应式样式自适应 --%>
<section class="sz-web68-hero" id="explore" aria-labelledby="explore-title">
    <div class="sz-web68-hero-copy">
        <h1 id="explore-title">森知野生动植物识别与知识服务平台</h1>
        <p>通过照片和声音辨识野生动植物，查阅物种图鉴，分享观察并向专家求证。平台也支持野外调查的任务分派、现场采集和成果验收。</p>
    </div>
    <img class="sz-web68-hero-image" src="${ctx}/static/img/forest-hero-generated.jpg" alt="群山间的森林与晨雾" fetchpriority="high">
</section>

<nav class="sz-web68-module-grid" id="ways" aria-label="平台功能入口">
    <a href="${ctx}/identify/task/new?shell=public"><strong>识图</strong><span>图像物种识别</span></a>
    <a href="${ctx}/audio/task/new?shell=public"><strong>知音</strong><span>野生动物辨声</span></a>
    <a href="${ctx}/species/list"><strong>知识</strong><span>物种分类图鉴</span></a>
    <a href="${ctx}/qa"><strong>知道</strong><span>自然知识问答</span></a>
    <a href="${ctx}/community/posts"><strong>自然社区</strong><span>观察交流分享</span></a>
    <a href="${ctx}/expert/question/hub"><strong>专家问答</strong><span>专家鉴定求证</span></a>
    <a href="${ctx}${empty loginUser ? '/preview/field' : '/field/tasks'}"><strong>野外作业</strong><span>调查采集验收</span></a>
</nav>

<c:choose>
    <c:when test="${empty loginUser}">
        <section class="sz-mobile-note">
            <p class="sz-eyebrow">一起观察，一起求知</p>
            <h2>分享你的自然手记。</h2>
            <p>公开图鉴、科普、公告与社区无需登录即可浏览；上传、问答和个人记录需要登录。</p>
            <div class="sz-mobile-hero-actions">
                <a class="sz-button sz-button-primary" href="${ctx}/login" data-auth-open="login">登录 / 注册</a>
                <a class="sz-text-link" href="${ctx}/community/posts">浏览自然社区 →</a>
            </div>
        </section>
    </c:when>
    <c:otherwise>
        <section class="sz-mobile-note">
            <p class="sz-eyebrow">欢迎回来</p>
            <h2><c:out value="${loginUser.realName}"/>，今天继续观察。</h2>
            <p>你的识别记录、收藏、问答与调查任务都已在「我的」里。</p>
            <div class="sz-mobile-hero-actions">
                <a class="sz-button sz-button-primary" href="${ctx}/mobile/mine">进入我的</a>
                <a class="sz-text-link" href="${ctx}/community/posts">浏览自然社区 →</a>
            </div>
        </section>
    </c:otherwise>
</c:choose>

<nav class="sz-mobile-more-links" aria-label="更多公开入口">
    <a class="sz-mobile-menu-link" href="${ctx}/mobile/directory">分类目录<span aria-hidden="true">›</span></a>
    <a class="sz-mobile-menu-link" href="${ctx}/mobile/qa">已公开问答<span aria-hidden="true">›</span></a>
    <a class="sz-mobile-menu-link" href="${ctx}/observations">公众观察<span aria-hidden="true">›</span></a>
    <a class="sz-mobile-menu-link" href="${ctx}/announcements">平台公告<span aria-hidden="true">›</span></a>
    <a class="sz-mobile-menu-link" href="${ctx}/science">科普频道<span aria-hidden="true">›</span></a>
</nav>
