<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<div class="sz-preview-strip"><span class="sz-badge sz-badge-success">首页 · 界面联调</span><span>公共页面基座，物种与公开内容待业务接口接入。</span><a href="${ctx}/frontend/preview/master-detail?mode=atlas">体验图鉴交互 →</a></div>
<section class="sz-hero sz-hero-landscape" id="explore" aria-labelledby="explore-title">
    <div class="sz-hero-copy">
        <p class="sz-eyebrow">认识身边的每一种生命</p>
        <h1 id="explore-title">从一片叶，<br>到一整个自然世界。</h1>
        <p class="sz-hero-description">听一声鸟鸣，辨一片叶影。用影像与声音记录发现，<br class="sz-desktop-break">让好奇成为探索自然的起点。</p>
        <div class="sz-hero-actions"><a class="sz-button sz-button-primary" href="${ctx}/frontend/preview/master-detail?mode=atlas">探索物种图鉴 <span aria-hidden="true">↗</span></a><a class="sz-text-link" href="#ways">发现森知的四种方式 <span aria-hidden="true">↓</span></a></div>
    </div>
    <p class="sz-hero-caption">森林意境 · AI生成的装饰画面</p>
</section>
<section class="sz-public-section" id="ways" aria-labelledby="ways-title">
    <div class="sz-section-heading"><div><p class="sz-eyebrow">每一种好奇，都有一个入口</p><h2 id="ways-title">用你的方式，走近自然</h2></div><span class="sz-count">四个核心入口</span></div>
    <div class="sz-feature-grid">
        <a class="sz-feature" href="${ctx}/identify/file/list"><span class="sz-feature-index">01 / 影像</span><h3>识图</h3><p>用一张照片，寻找物种的名字。</p><span class="sz-feature-more">记录影像线索 <span aria-hidden="true">↗</span></span></a>
        <a class="sz-feature" href="${ctx}/audio/task/new"><span class="sz-feature-index">02 / 声音</span><h3>知音</h3><p>让听见的声音，成为新的发现。</p><span class="sz-feature-more">开始声音辨识 <span aria-hidden="true">↗</span></span></a>
        <a class="sz-feature" href="${ctx}/frontend/preview/master-detail?mode=atlas"><span class="sz-feature-index">03 / 图鉴</span><h3>知识</h3><p>沿分类目录，认识生命之间的联系。</p><span class="sz-feature-more">探索物种图鉴 <span aria-hidden="true">↗</span></span></a>
        <a class="sz-feature" href="${ctx}/qa/session/list"><span class="sz-feature-index">04 / 问答</span><h3>知道</h3><p>带着问题出发，找到有来源的答案。</p><span class="sz-feature-more">带着问题出发 <span aria-hidden="true">↗</span></span></a>
    </div>
</section>
<section class="sz-public-section" id="atlas" aria-labelledby="atlas-title">
    <div class="sz-section-heading"><div><p class="sz-eyebrow">沿着分类，读懂自然</p><h2 id="atlas-title">每个物种，都有自己的故事。</h2></div><a class="sz-text-link" href="${ctx}/frontend/preview/master-detail?mode=atlas">探索图鉴 →</a></div>
    <c:choose><c:when test="${not empty publicSpeciesCards}"><div class="sz-portal-cards"><c:forEach items="${publicSpeciesCards}" var="card"><c:url var="cardUrl" value="${card.path}"/><a class="sz-portal-card" href="<c:out value='${cardUrl}'/>"><span class="sz-portal-art" aria-hidden="true">森</span><span class="sz-eyebrow"><c:out value="${card.kind}"/></span><h2><c:out value="${card.label}"/></h2><p><c:out value="${card.summary}"/></p></a></c:forEach></div></c:when><c:otherwise><div class="sz-portal-cards"><c:forTokens items="叶,羽,声" delims="," var="symbol"><div class="sz-portal-card"><span class="sz-portal-art" aria-hidden="true"><c:out value="${symbol}"/></span><span class="sz-eyebrow">物种卡片 · 展示位置</span><h2>等待物种档案</h2><p>真实名称、分类与封面由物种服务提供。</p></div></c:forTokens></div></c:otherwise></c:choose>
</section>
<section class="sz-public-section" id="community" aria-labelledby="community-title">
    <div class="sz-section-heading"><div><p class="sz-eyebrow">把发现留给更多人</p><h2 id="community-title">一起观察，一起求知。</h2></div></div>
    <div class="sz-portal-feed"><div><p class="sz-eyebrow">自然社区</p><c:choose><c:when test="${not empty publicCommunityCards}"><c:forEach items="${publicCommunityCards}" var="card"><c:url var="postUrl" value="${card.path}"/><a class="sz-portal-row" href="<c:out value='${postUrl}'/>"><strong><c:out value="${card.label}"/></strong><small><c:out value="${card.summary}"/></small></a></c:forEach></c:when><c:otherwise><p class="sz-portal-empty">公开帖子待社区接口接入。这里将展示观察笔记、科普分享和求鉴定。</p></c:otherwise></c:choose><a class="sz-text-link" href="${ctx}/frontend/preview/master-detail?mode=community">探索社区交互 →</a></div><div><p class="sz-eyebrow">一起求知</p><h3>让问题，成为发现的起点。</h3><c:choose><c:when test="${not empty publicQuestionCards}"><c:forEach items="${publicQuestionCards}" var="card"><c:url var="questionUrl" value="${card.path}"/><a class="sz-portal-row" href="<c:out value='${questionUrl}'/>"><strong><c:out value="${card.label}"/></strong><small><c:out value="${card.summary}"/></small></a></c:forEach></c:when><c:otherwise><p class="sz-portal-empty">公开问答内容待接口确认，个人会话不会作为公开内容展示。</p></c:otherwise></c:choose><a class="sz-text-link" href="${ctx}/qa/session/list">提出你的问题 →</a></div></div>
</section>
<section class="sz-public-section" id="science" aria-labelledby="science-title"><div class="sz-section-heading"><div><p class="sz-eyebrow">观察之前，多一点准备</p><h2 id="science-title">把好奇，变成细致的观察。</h2></div><a class="sz-text-link" href="${ctx}/community/posts?category=SCIENCE">更多科普 →</a></div><div class="sz-guide-grid"><article class="sz-guide"><p class="sz-eyebrow">01 / 看见</p><h3>先看整体，再看细节</h3><p>记录整体轮廓与局部特征，保留几张不同角度的照片。</p></article><article class="sz-guide"><p class="sz-eyebrow">02 / 倾听</p><h3>给声音一点安静的背景</h3><p>减少说话与设备摩擦，记录一段清楚的声音线索。</p></article><article class="sz-guide"><p class="sz-eyebrow">03 / 记录</p><h3>为每次发现留下上下文</h3><p>记下时间、地点与观察环境。暂时不确定的物种，可以保留待鉴定。</p></article></div></section>
<section class="sz-about-section" id="about"><div><p class="sz-eyebrow">关于森知</p><h2>好奇有方向，发现有记录。</h2></div><p>森知连接物种知识、公众观察与野外调查协作。<br>让知识有所依据，让观察留下线索，让自然得到尊重。</p></section>
