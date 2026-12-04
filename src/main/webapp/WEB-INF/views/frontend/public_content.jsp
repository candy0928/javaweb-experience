<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:if test="${homeDataError}"><p class="sz-alert sz-alert-error" role="alert">部分公开内容暂不可用，请稍后重试。</p></c:if>
<section class="sz-hero sz-hero-landscape" id="explore" aria-labelledby="explore-title">
    <div class="sz-hero-copy">
        <p class="sz-eyebrow">认识身边的每一种生命</p>
        <h1 id="explore-title">从一片叶，<br>到一整个自然世界。</h1>
        <p class="sz-hero-description">听一声鸟鸣，辨一片叶影。用影像与声音记录发现，<br class="sz-desktop-break">让好奇成为探索自然的起点。</p>
        <div class="sz-hero-actions"><a class="sz-button sz-button-primary" href="#atlas">探索物种图鉴 <span aria-hidden="true">↓</span></a><a class="sz-text-link" href="#ways">发现森知的四种方式 <span aria-hidden="true">↓</span></a></div>
    </div>
    <p class="sz-hero-caption">森林意境 · AI生成的装饰画面</p>
</section>
<section class="sz-public-section" id="ways" aria-labelledby="ways-title">
    <div class="sz-section-heading"><div><p class="sz-eyebrow">每一种好奇，都有一个入口</p><h2 id="ways-title">用你的方式，走近自然</h2></div><span class="sz-count">四个核心入口</span></div>
    <div class="sz-feature-grid">
        <a class="sz-feature" href="${ctx}/identify/file/list"><span class="sz-feature-index">01 / 影像</span><h3>识图</h3><p>用一张照片，寻找物种的名字。</p><span class="sz-feature-more">记录影像线索 <span aria-hidden="true">↗</span></span></a>
        <a class="sz-feature" href="${ctx}/audio/task/new"><span class="sz-feature-index">02 / 声音</span><h3>知音</h3><p>让听见的声音，成为新的发现。</p><span class="sz-feature-more">开始声音辨识 <span aria-hidden="true">↗</span></span></a>
        <a class="sz-feature" href="${ctx}/species/list"><span class="sz-feature-index">03 / 图鉴</span><h3>知识</h3><p>沿分类目录，认识生命之间的联系。</p><span class="sz-feature-more">探索物种图鉴 <span aria-hidden="true">↗</span></span></a>
        <a class="sz-feature" href="${ctx}/qa/session/list"><span class="sz-feature-index">04 / 问答</span><h3>知道</h3><p>带着问题出发，找到有来源的答案。</p><span class="sz-feature-more">带着问题出发 <span aria-hidden="true">↗</span></span></a>
    </div>
</section>
<section class="sz-public-section" id="atlas" aria-labelledby="atlas-title">
    <div class="sz-section-heading"><div><p class="sz-eyebrow">沿着分类，读懂自然</p><h2 id="atlas-title">每个物种，都有自己的故事。</h2></div><a class="sz-text-link" href="${ctx}/species/list">探索图鉴 →</a></div>
    <div class="sz-atlas-split">
        <div class="sz-atlas-media-grid">
            <c:choose>
                <c:when test="${not empty publicSpeciesCards}">
                    <c:forEach items="${publicSpeciesCards}" var="card">
                        <c:url var="cardUrl" value="${card.path}"/>
                        <a class="sz-atlas-media" href="<c:out value='${cardUrl}'/>">
                            <span class="sz-atlas-media-art" aria-hidden="true">森</span>
                            <span class="sz-atlas-media-body">
                                <strong><c:out value="${card.label}"/></strong>
                                <small><c:out value="${card.summary}"/></small>
                                <span class="sz-atlas-media-tag"><c:out value="${card.kind}"/></span>
                            </span>
                        </a>
                    </c:forEach>
                </c:when>
                <c:otherwise>
                    <c:forTokens items="叶,羽,声,林" delims="," var="symbol">
                        <div class="sz-atlas-media">
                            <span class="sz-atlas-media-art" aria-hidden="true"><c:out value="${symbol}"/></span>
                            <span class="sz-atlas-media-body"><strong>等待物种档案</strong><small>名称与分类由物种服务提供</small></span>
                        </div>
                    </c:forTokens>
                </c:otherwise>
            </c:choose>
        </div>
        <div class="sz-atlas-copy">
            <p class="sz-eyebrow">动物与植物</p>
            <h2>从界、门、纲、目、科、属到种。</h2>
            <p>每个物种都有一页完整档案：中文名、学名、完整分类路径、生境与形态特征、图像与音频样本、知识关系，以及经审核的公开观察记录。</p>
            <ul class="sz-atlas-facts">
                <li><strong>30</strong><span>物种档案</span></li>
                <li><strong>118</strong><span>分类节点</span></li>
                <li><strong>20</strong><span>知识关系</span></li>
            </ul>
            <a class="sz-button sz-button-primary" href="${ctx}/species/list">打开物种图鉴</a>
            <a class="sz-text-link" href="${ctx}/identify/file/list" data-auth-open="login">拍一张照片试试 →</a>
        </div>
    </div>
</section>
<section class="sz-public-section" id="community" aria-labelledby="community-title">
    <div class="sz-section-heading"><div><p class="sz-eyebrow">把发现留给更多人</p><h2 id="community-title">一起观察，一起求知。</h2></div></div>
    <div class="sz-portal-feed"><div><p class="sz-eyebrow">自然社区</p><c:choose><c:when test="${not empty publicCommunityCards}"><c:forEach items="${publicCommunityCards}" var="card"><c:url var="postUrl" value="${card.path}"/><a class="sz-portal-row" href="<c:out value='${postUrl}'/>"><strong><c:out value="${card.label}"/></strong><small><c:out value="${card.summary}"/></small></a></c:forEach></c:when><c:otherwise><p class="sz-portal-empty">公开帖子待社区接口接入。这里将展示观察笔记、科普分享和求鉴定。</p></c:otherwise></c:choose><a class="sz-text-link" href="${ctx}/community/posts">探索社区交互 →</a></div><div><p class="sz-eyebrow">一起求知</p><h3>让问题，成为发现的起点。</h3><c:choose><c:when test="${not empty publicQuestionCards}"><c:forEach items="${publicQuestionCards}" var="card"><c:url var="questionUrl" value="${card.path}"/><a class="sz-portal-row" href="<c:out value='${questionUrl}'/>"><strong><c:out value="${card.label}"/></strong><small><c:out value="${card.summary}"/></small></a></c:forEach></c:when><c:otherwise><p class="sz-portal-empty">公开问答内容待接口确认，个人会话不会作为公开内容展示。</p></c:otherwise></c:choose><a class="sz-text-link" href="${ctx}/qa/session/list">提出你的问题 →</a></div></div>
</section>
<section class="sz-public-section" id="science" aria-labelledby="science-title">
    <div class="sz-section-heading"><div><p class="sz-eyebrow">观察之前，多一点准备</p><h2 id="science-title">把好奇，变成细致的观察。</h2></div><a class="sz-text-link" href="${ctx}/community/posts?category=SCIENCE">更多科普 →</a></div>
    <div class="sz-science-row">
        <article class="sz-science-item">
            <span class="sz-science-icon" aria-hidden="true"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6"><path d="M4 20c0-7 5-12 16-13-1 9-6 13-12 13"/><path d="M4 20l7-7"/></svg></span>
            <h3>先看整体</h3>
            <p>记录整株或整只的轮廓，带上生境背景。</p>
        </article>
        <article class="sz-science-item">
            <span class="sz-science-icon" aria-hidden="true"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6"><path d="M12 4a4 4 0 0 0-4 4v3a4 4 0 0 0 8 0V8a4 4 0 0 0-4-4z"/><path d="M5 11a7 7 0 0 0 14 0"/><path d="M12 18v2"/></svg></span>
            <h3>再听声音</h3>
            <p>减少说话与摩擦，留一段干净的现场音。</p>
        </article>
        <article class="sz-science-item">
            <span class="sz-science-icon" aria-hidden="true"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6"><rect x="3" y="6" width="18" height="14" rx="2"/><circle cx="12" cy="13" r="3.4"/><path d="M8 6l1.5-2h5L16 6"/></svg></span>
            <h3>拍清细节</h3>
            <p>叶背、树皮、花或果实，各来一张特写。</p>
        </article>
        <article class="sz-science-item">
            <span class="sz-science-icon" aria-hidden="true"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6"><path d="M12 21s7-5.6 7-11a7 7 0 1 0-14 0c0 5.4 7 11 7 11z"/><circle cx="12" cy="10" r="2.6"/></svg></span>
            <h3>记下位置</h3>
            <p>时间、地点与生境，是观察可复核的前提。</p>
        </article>
        <article class="sz-science-item">
            <span class="sz-science-icon" aria-hidden="true"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6"><path d="M4 5h9a3 3 0 0 1 3 3v11a3 3 0 0 0-3-3H4z"/><path d="M20 5h-2a2 2 0 0 0-2 2v12a3 3 0 0 1 3-3h1z"/></svg></span>
            <h3>留下记录</h3>
            <p>不确定的物种先标"待鉴定"，交给专家确认。</p>
        </article>
    </div>
</section>
<section class="sz-about-section" id="about"><div><p class="sz-eyebrow">关于森知</p><h2>好奇有方向，发现有记录。</h2></div><p>森知连接物种知识、公众观察与野外调查协作。<br>让知识有所依据，让观察留下线索，让自然得到尊重。</p></section>
