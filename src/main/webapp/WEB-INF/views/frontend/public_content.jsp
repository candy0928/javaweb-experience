<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<div class="sz-preview-strip"><span class="sz-badge sz-badge-success">L1 公开前台预览</span><span>以下为布局示例，尚未接入业务数据。</span><a href="${ctx}/frontend/preview/atlas">查看三栏图鉴</a></div>
<section class="sz-hero" id="explore" aria-labelledby="explore-title">
    <div class="sz-hero-copy">
        <p class="sz-eyebrow">认识身边的每一种生命</p>
        <h1 id="explore-title">从一片叶，<br>到一整个自然世界。</h1>
        <p class="sz-hero-description">听一声鸟鸣，辨一片叶影。用影像与声音记录发现，<br class="sz-desktop-break">让好奇成为探索自然的起点。</p>
        <div class="sz-hero-actions"><a class="sz-button sz-button-primary" href="${ctx}/frontend/preview/atlas">探索物种图鉴 <span aria-hidden="true">↗</span></a><a class="sz-text-link" href="#ways">发现森知的四种方式 <span aria-hidden="true">↓</span></a></div>
    </div>
    <aside class="sz-nature-note" aria-label="自然观察手记">
        <p class="sz-note-caption">自然观察手记 <span>示例</span></p>
        <p class="sz-note-season">在细微处，发现自然。</p>
        <div class="sz-note-entry"><span class="sz-note-index">01</span><div><h2>一片银杏叶</h2><p>从叶片的轮廓开始，认识身边的植物。</p></div></div>
        <div class="sz-note-entry"><span class="sz-note-index">02</span><div><h2>一段林间声音</h2><p>先倾听，再记录，留下属于现场的线索。</p></div></div>
        <p class="sz-note-footer">观察 · 记录 · 求证</p>
    </aside>
</section>
<section class="sz-public-section" id="ways" aria-labelledby="ways-title">
    <div class="sz-section-heading"><div><p class="sz-eyebrow">每一种好奇，都有一个入口</p><h2 id="ways-title">用你的方式，走近自然</h2></div><span class="sz-count">四个核心入口</span></div>
    <div class="sz-feature-grid">
        <a class="sz-feature" href="#image-entry"><span class="sz-feature-index">01 / 影像</span><h3>识图</h3><p>用一张照片，寻找物种的名字。</p><span class="sz-feature-more">了解影像识别 <span aria-hidden="true">↗</span></span></a>
        <a class="sz-feature" href="#sound-entry"><span class="sz-feature-index">02 / 声音</span><h3>知音</h3><p>让听见的声音，成为新的发现。</p><span class="sz-feature-more">了解声音辨识 <span aria-hidden="true">↗</span></span></a>
        <a class="sz-feature" href="${ctx}/frontend/preview/atlas"><span class="sz-feature-index">03 / 图鉴</span><h3>知识</h3><p>沿分类目录，认识生命之间的联系。</p><span class="sz-feature-more">浏览图鉴预览 <span aria-hidden="true">↗</span></span></a>
        <a class="sz-feature" href="#qa-entry"><span class="sz-feature-index">04 / 问答</span><h3>知道</h3><p>带着问题出发，找到有来源的答案。</p><span class="sz-feature-more">了解知识问答 <span aria-hidden="true">↗</span></span></a>
    </div>
</section>
<section class="sz-public-section sz-atlas-highlight" id="atlas" aria-labelledby="atlas-title">
    <div><p class="sz-eyebrow">沿着分类，读懂自然</p><h2 id="atlas-title">每个物种，都有自己的故事。</h2><p>从界、门、纲、目、科、属到种，逐级展开，查看物种档案、图像与声音样本。</p><a class="sz-text-link" href="${ctx}/frontend/preview/atlas">打开三栏图鉴预览 <span aria-hidden="true">→</span></a></div>
    <div class="sz-species-teaser"><span class="sz-badge sz-badge-success">植物 · 示例档案</span><h3>银杏</h3><p class="sz-latin-name">Ginkgo biloba</p><p>从一片扇形叶片开始认识它。</p></div>
</section>
<section class="sz-public-section" id="community" aria-labelledby="community-title">
    <div class="sz-section-heading"><div><p class="sz-eyebrow">把发现留给更多人</p><h2 id="community-title">一起观察，一起求知。</h2></div></div>
    <div class="sz-guide-grid">
        <article class="sz-guide" id="image-entry"><p class="sz-eyebrow">识图</p><h3>留下一张清晰的照片</h3><p>记录整体与局部特征，让每一次辨识都有可以回看的依据。</p></article>
        <article class="sz-guide" id="sound-entry"><p class="sz-eyebrow">知音</p><h3>保留一段现场的声音</h3><p>上传、试听与辨识，结合观察背景了解声音的主人。</p></article>
        <article class="sz-guide" id="qa-entry"><p class="sz-eyebrow">知道</p><h3>提出一个具体的问题</h3><p>查看回答与资料来源，需要进一步求证时向专家请教。</p></article>
    </div>
</section>
<section class="sz-about-section" id="about"><div><p class="sz-eyebrow">关于森知</p><h2>好奇有方向，发现有记录。</h2></div><p>森知连接物种知识、公众观察与野外调查协作。<br>让知识有所依据，让观察留下线索，让自然得到尊重。</p></section>
