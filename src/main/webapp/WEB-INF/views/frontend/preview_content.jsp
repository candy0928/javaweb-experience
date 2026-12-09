<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<style>
    /* 只在本页生效：三段场景卡片，顶部一张实景照片，下面是手记式短文 */
    .sz-preview-scenes { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 20px; margin-bottom: 34px; }
    .sz-scene { border: 1px solid var(--color-border); border-radius: var(--radius); overflow: hidden; background: var(--color-card); display: flex; flex-direction: column; }
    .sz-scene-media { margin: 0; }
    .sz-scene-media img { display: block; width: 100%; height: 190px; object-fit: cover; }
    .sz-scene-body { padding: 16px 20px 22px; }
    .sz-scene-step { margin: 0 0 6px; font-size: 12px; letter-spacing: .14em; color: var(--color-primary-dark); }
    .sz-scene-body h2 { margin: 0 0 2px; font-size: 21px; font-family: "Songti SC", "STSong", serif; }
    .sz-scene-body p { margin: 4px 0 0; color: var(--color-muted); font-size: 14px; line-height: 1.9; }
    @media (max-width: 900px) { .sz-preview-scenes { grid-template-columns: minmax(0, 1fr); } }
</style>
<c:if test="${previewModule eq 'qa'}"><link rel="stylesheet" href="${ctx}/static/css/m5-question.css?v=20261208c"></c:if>
<section class="sz-public-section sz-preview">
    <c:if test="${previewModule ne 'qa' and previewModule ne 'field'}"><p class="sz-eyebrow">游客预览</p></c:if>
    <h1 class="sz-preview-title sz-serif">
        <c:out value="${previewTitle}"/>
        <c:if test="${previewModule ne 'qa' and previewModule ne 'field'}"><span class="sz-preview-badge">需登录</span></c:if>
    </h1>
    <p class="sz-preview-lead"><c:choose><c:when test="${previewModule eq 'qa'}">心有所问，知有所源。</c:when><c:otherwise><c:out value="${previewLead}"/></c:otherwise></c:choose></p>

    <ul class="sz-preview-points">
        <c:forEach items="${previewPoints}" var="point">
            <li><c:out value="${point}"/></li>
        </c:forEach>
    </ul>

<c:choose>
<c:when test="${previewModule eq 'field'}">
            <%-- 野外作业：遇、观、存三步，配实景照片；文案只写现场看到的事，不写功能说明 --%>
            <div class="sz-preview-scenes">
                <article class="sz-scene">
                    <figure class="sz-scene-media">
                        <img src="${ctx}/static/img/preview/field-bird.jpg" alt="草地上低头觅食的珠颈斑鸠" loading="lazy" width="800" height="567">
                    </figure>
                    <div class="sz-scene-body">
                        <p class="sz-scene-step">其一 · 遇见</p>
                        <h2>珠颈斑鸠</h2>
                        <p class="sz-preview-latin">Spilopelia chinensis</p>
                        <p>午后打草地过，见它低首啄食，颈侧点点如缀细珠。拍一张便走，不惊它。</p>
                    </div>
                </article>
                <article class="sz-scene">
                    <figure class="sz-scene-media">
                        <img src="${ctx}/static/img/preview/field-obs.jpg" alt="深秋校园里金黄成片的银杏林" loading="lazy" width="800" height="533">
                    </figure>
                    <div class="sz-scene-body">
                        <p class="sz-scene-step">其二 · 观察</p>
                        <h2>校园银杏</h2>
                        <p class="sz-preview-latin">初冬晴日 · 已归档</p>
                        <p>霜降一过，满廊银杏转金。三点位、两帧照片、一段风声，逐条落进册页，回来便成凭据。</p>
                    </div>
                </article>
                <article class="sz-scene">
                    <figure class="sz-scene-media">
                        <img src="${ctx}/static/img/preview/field-archive.jpg" alt="白底上一片金黄的银杏叶标本" loading="lazy" width="800" height="568">
                    </figure>
                    <div class="sz-scene-body">
                        <p class="sz-scene-step">其三 · 存档</p>
                        <h2>银杏</h2>
                        <p class="sz-preview-latin">Ginkgo biloba</p>
                        <p>一片叶子也是一段来历。录入之后，何时、何地、何人见过，日后翻检仍一清二楚。</p>
                    </div>
                </article>
            </div>
        </c:when>
<c:otherwise>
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
    <c:if test="${previewModule ne 'qa' and previewModule ne 'field'}">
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
</c:otherwise>
</c:choose>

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
    <c:if test="${previewModule ne 'qa' and previewModule ne 'field'}"><p class="sz-preview-note">提示：该模块的操作需要登录账号。游客可以浏览图鉴、科普与公开社区，无需登录。</p></c:if>
</section>
