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
                <h1 id="explore-title">森知野生动植物<br>识别与知识服务平台</h1>
                <p>上传照片或录音辨识物种，查阅物种知识，记录观察并向专家求证。</p>
                <a class="sz-button sz-button-primary" href="${ctx}/species/list">探索物种图鉴</a>
            </div>
            <img class="sz-web68-hero-image" src="${ctx}/static/img/forest-hero-generated.jpg" alt="森林中的野生动植物" fetchpriority="high">
        </section>
<section class="sz-public-section sz-ways" id="ways" aria-labelledby="ways-title">
    <div class="sz-ways-head">
        <h2 id="ways-title" class="sz-serif">用你的方式　走近自然</h2>
        <p class="sz-eyebrow">每一种好奇，都有一个入口</p>
    </div>
    <div class="sz-feature-grid">
        <%-- 游客点需要登录的入口先看预览页；登录用户直接进功能页 --%>
        <%-- 识图/知音对所有人（含游客）都进真实识别页，操作时才要求登录 --%>
        <c:set var="identifyEntry" value="${ctx}/identify/task/new?shell=public"/>
        <c:set var="audioEntry" value="${ctx}/audio/task/new?shell=public"/>
        <c:set var="qaEntry" value="${empty loginUser ? ctx.concat('/preview/qa') : ctx.concat('/qa/session/list')}"/>
        <a class="sz-feature" href="${identifyEntry}"><span class="sz-feature-index">01 / 影像</span><h3>识图</h3><p>用一张照片，寻找物种的名字。</p><span class="sz-feature-more">记录影像线索 <span aria-hidden="true">↗</span></span></a>
        <a class="sz-feature" href="${audioEntry}"><span class="sz-feature-index">02 / 声音</span><h3>知音</h3><p>让听见的声音，成为新的发现。</p><span class="sz-feature-more">开始声音辨识 <span aria-hidden="true">↗</span></span></a>
        <a class="sz-feature" href="${ctx}/species/list"><span class="sz-feature-index">03 / 图鉴</span><h3>知识</h3><p>沿分类目录，认识生命之间的联系。</p><span class="sz-feature-more">探索物种图鉴 <span aria-hidden="true">↗</span></span></a>
        <a class="sz-feature" href="${qaEntry}"><span class="sz-feature-index">04 / 问答</span><h3>知道</h3><p>带着问题出发，找到有来源的答案。</p><span class="sz-feature-more">带着问题出发 <span aria-hidden="true">↗</span></span></a>
    </div>
</section>
<section class="sz-public-section sz-atlas-section" id="atlas" aria-labelledby="atlas-title">
    <div class="sz-atlas-split">
        <div class="sz-atlas-media-grid">
            <c:choose>
                <c:when test="${not empty publicSpeciesCards}">
                    <c:forEach items="${publicSpeciesCards}" var="card">
                        <c:url var="cardUrl" value="${card.path}"/>
                        <a class="sz-atlas-media" href="<c:out value='${cardUrl}'/>">
                            <span class="sz-atlas-media-art" aria-hidden="true">森</span>
                            <span class="sz-atlas-media-body">
                                <strong class="sz-serif"><c:out value="${card.label}"/></strong>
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
                            <span class="sz-atlas-media-body"><strong class="sz-serif">等待物种档案</strong><small>名称与分类由物种服务提供</small></span>
                        </div>
                    </c:forTokens>
                </c:otherwise>
            </c:choose>
        </div>
        <div class="sz-atlas-copy">
            <p class="sz-eyebrow">图鉴 · 物种档案</p>
            <div class="sz-atlas-copy-top">
            <h2 id="atlas-title" class="sz-serif">认识一个物种，<br>从它的名字开始。</h2>
            <p>一个学名，一条从界到种的完整路径。<br>再往下是它的生境与形态、图像与声音，以及它与这片土地的关系。</p>
            <p class="sz-atlas-note">查不到、拿不准的时候，可以留一条待鉴定的观察，请专家一起看。</p>
            </div>
            <div class="sz-atlas-copy-bottom">
            <ul class="sz-atlas-facts">
                <li><strong>30</strong><span>物种档案</span></li>
                <li><strong>118</strong><span>分类节点</span></li>
                <li><strong>20</strong><span>知识关系</span></li>
            </ul>
            <div class="sz-atlas-actions">
                <a class="sz-button sz-button-primary" href="${ctx}/species/list">打开物种图鉴</a>
                <a class="sz-text-link" href="${ctx}/identify/file/list" data-auth-open="login">拍一张照片试试 →</a>
            </div>
            </div>
        </div>
    </div>
</section>
<section class="sz-public-section" id="community" aria-labelledby="community-title">
    <div class="sz-section-heading">
        <div><p class="sz-eyebrow">把发现留给更多人</p><h2 id="community-title" class="sz-serif">自然社区</h2></div>
    </div>
    <div class="sz-community-cards">
        <article class="sz-community-card">
            <h3 class="sz-community-card-title">最新观察</h3>
            <c:choose>
                <c:when test="${not empty publicCommunityCards}">
                    <c:forEach items="${publicCommunityCards}" var="card">
                        <c:url var="postUrl" value="${card.path}"/>
                        <a class="sz-portal-row" href="<c:out value='${postUrl}'/>">
                            <strong><c:out value="${card.label}"/></strong>
                            <small><c:out value="${card.summary}"/></small>
                        </a>
                    </c:forEach>
                </c:when>
                <c:otherwise>
                    <p class="sz-portal-empty">公开帖子待社区接口接入。这里将展示观察笔记、科普分享和求鉴定。</p>
                </c:otherwise>
            </c:choose>
            <a class="sz-text-link" href="${ctx}/community/posts">探索社区交互 →</a>
        </article>
        <article class="sz-community-card">
            <h3 class="sz-community-card-title">一起求知</h3>
            <p class="sz-community-card-desc">让问题，成为发现的起点。拿不准的物种、看不懂的特征，都可以交给专家。</p>
            <c:choose>
                <c:when test="${not empty publicQuestionCards}">
                    <c:forEach items="${publicQuestionCards}" var="card">
                        <c:url var="questionUrl" value="${card.path}"/>
                        <a class="sz-portal-row" href="<c:out value='${questionUrl}'/>">
                            <strong><c:out value="${card.label}"/></strong>
                            <small><c:out value="${card.summary}"/></small>
                        </a>
                    </c:forEach>
                </c:when>
                <c:otherwise>
                    <p class="sz-portal-empty">公开问答内容待接口确认，个人会话不会作为公开内容展示。</p>
                </c:otherwise>
            </c:choose>
            <%-- 提出你的问题：指向专家问答；游客先看预览页 --%>
            <%-- 游客点「提出你的问题」直接进登录页，登录后回到专家问题列表 --%>
            <c:set var="askEntry" value="${empty loginUser ? ctx.concat('/login?redirect=%2Fexpert%2Fquestion%2Flist') : ctx.concat('/expert/question/list')}"/>
            <a class="sz-text-link" href="${ctx}/preview/expertQ">浏览已公开问答 →</a>
            <a class="sz-text-link" href="${askEntry}">提出你的问题 →</a>
        </article>
    </div>
</section>
<section class="sz-public-section sz-science" id="science" aria-labelledby="science-title">
    <div class="sz-ways-head">
        <h2 id="science-title" class="sz-serif">自然正在发生什么</h2>
    </div>
    <p class="sz-science-source"><a class="sz-text-link" href="${ctx}/science">查看全部科普 →</a></p>
    <div class="sz-science-row">
        <article class="sz-science-item">
            <span class="sz-science-icon" aria-hidden="true">
                <svg viewBox="0 0 48 48" fill="none" stroke="currentColor" stroke-width="1.5"><path d="M24 42V26"/><path d="M24 26c-7 0-11-4-11-10 0-5 4-9 11-9s11 4 11 9c0 6-4 10-11 10z"/><path d="M18 30l-4 3M30 30l4 3"/></svg>
            </span>
            <h3>森林</h3>
            <p>超过 80% 的陆生物种生活在森林中。热带雨林尤其如此，那里生机勃勃。</p>
        </article>
        <article class="sz-science-item">
            <span class="sz-science-icon" aria-hidden="true">
                <svg viewBox="0 0 48 48" fill="none" stroke="currentColor" stroke-width="1.5"><path d="M24 40V22"/><path d="M24 22c-6 0-9-3-9-8s3-8 9-8 9 3 9 8-3 8-9 8z"/><circle cx="15" cy="34" r="4"/><circle cx="33" cy="30" r="4"/><path d="M24 34v6"/></svg>
            </span>
            <h3>生物多样性</h3>
            <p>生物多样性是指特定区域内物种的多样性。如果生物多样性消失，需要数百万年才能恢复。</p>
        </article>
        <article class="sz-science-item">
            <span class="sz-science-icon" aria-hidden="true">
                <svg viewBox="0 0 48 48" fill="none" stroke="currentColor" stroke-width="1.5"><circle cx="18" cy="18" r="7"/><path d="M18 6v3M18 27v3M6 18h3M27 18h3M9 9l2 2M25 25l2 2M9 27l2-2M25 11l2-2"/><path d="M34 20v12a4 4 0 0 0 8 0V20a4 4 0 0 0-8 0z"/><path d="M38 32v-8"/></svg>
            </span>
            <h3>气候危机</h3>
            <p>气候变化影响着地球上的所有物种。植物、人类、真菌、昆虫和动物都无一幸免。</p>
        </article>
    </div>
</section>
<section class="sz-about-section" id="about"><div><p class="sz-eyebrow">关于森知</p><h2>好奇有方向，发现有记录。</h2></div><p>森知连接物种知识、公众观察与野外调查协作。<br>让知识有所依据，让观察留下线索，让自然得到尊重。</p></section>
    </div>
</div>
