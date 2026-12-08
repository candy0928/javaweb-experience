<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:if test="${requestScope.publicPreview}"><div class="sz-preview-strip"><span class="sz-badge sz-badge-success">首页 · 界面联调</span><span>此处为开发预览，正式首页位于站点入口。</span><a href="${ctx}/">打开正式首页 →</a></div></c:if>
<c:if test="${homeDataError}"><p class="sz-alert sz-alert-error" role="alert">部分公开内容暂不可用，请稍后重试。</p></c:if>
<div class="sz-web68-home-grid">
    <aside class="sz-web68-home-sidebar" aria-labelledby="web68-category-title">
        <h2 id="web68-category-title">探索森知</h2>
        <ul>
            <li><a href="${ctx}/" aria-current="page">平台首页</a></li>
            <li><a href="${ctx}/identify/task/new?shell=public">识图</a></li>
            <li><a href="${ctx}/audio/task/new?shell=public">知音</a></li>
            <li><a href="${ctx}/species/list">物种图鉴</a></li>
            <li><a href="${ctx}${empty loginUser ? '/preview/qa' : '/qa/session/list'}">知道</a></li>
            <li><a href="${ctx}/community/posts">社区交流</a></li>
            <li><a href="${ctx}${empty loginUser ? '/preview/expertQ' : '/expert/question/list'}">专家问答</a></li>
            <li><a href="${ctx}${empty loginUser ? '/preview/field' : '/field/tasks'}">野外作业</a></li>
            <li><a href="${ctx}/science">科普内容</a></li>
            <li><a href="${ctx}/announcements">平台公告</a></li>
        </ul>
    </aside>
    <div class="sz-web68-home-content">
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
            <a href="${ctx}${empty loginUser ? '/preview/qa' : '/qa/session/list'}"><strong>知道</strong><span>自然知识问答</span></a>
            <a href="${ctx}/community/posts"><strong>自然社区</strong><span>观察交流分享</span></a>
            <a href="${ctx}${empty loginUser ? '/preview/expertQ' : '/expert/question/list'}"><strong>专家问答</strong><span>专家鉴定求证</span></a>
            <a href="${ctx}${empty loginUser ? '/preview/field' : '/field/tasks'}"><strong>野外作业</strong><span>调查采集验收</span></a>
        </nav>
    </div>
</div>
