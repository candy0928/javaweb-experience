<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<div class="sz-preview-strip sz-atlas-preview-note"><span class="sz-badge sz-badge-success"><c:out value="${empty requestScope.atlasPreviewLabel ? 'L3 三栏布局预览' : requestScope.atlasPreviewLabel}"/></span><span>分类、物种为界面示例，尚未接入业务数据。</span></div>
<section data-atlas-species-view>
    <header class="sz-species-heading"><div><p class="sz-eyebrow">植物界 / 银杏科 / 银杏属</p><h1>银杏</h1><p class="sz-latin-name">Ginkgo biloba</p></div><span class="sz-badge sz-badge-success">物种档案 · 示例</span></header>
    <p class="sz-species-intro">从一片扇形叶片，开启对植物的观察。</p>
    <div class="sz-species-tabs" role="tablist" aria-label="物种资料">
        <button id="atlas-tab-intro" type="button" role="tab" aria-selected="true" aria-controls="atlas-panel-intro" data-atlas-tab="intro">物种介绍</button>
        <button id="atlas-tab-images" type="button" role="tab" aria-selected="false" aria-controls="atlas-panel-images" tabindex="-1" data-atlas-tab="images">图像样本</button>
        <button id="atlas-tab-audio" type="button" role="tab" aria-selected="false" aria-controls="atlas-panel-audio" tabindex="-1" data-atlas-tab="audio">音频样本</button>
        <button id="atlas-tab-relations" type="button" role="tab" aria-selected="false" aria-controls="atlas-panel-relations" tabindex="-1" data-atlas-tab="relations">知识关系</button>
    </div>
    <section id="atlas-panel-intro" role="tabpanel" aria-labelledby="atlas-tab-intro" data-atlas-panel="intro" tabindex="0">
        <div class="sz-species-facts"><div><span>中文名</span><strong>银杏</strong></div><div><span>学名</span><em>Ginkgo biloba</em></div><div><span>所属分类</span><strong>银杏科 · 银杏属</strong></div></div>
        <article class="sz-species-article"><p class="sz-eyebrow">观察线索</p><h2>从形态开始，慢慢认识。</h2><p>观察叶片的整体轮廓、叶脉与生长状态，并记录观察的日期和地点。照片与现场描述可以作为进一步辨识的线索。</p><h3>记录建议</h3><p>拍摄整株、枝叶与叶片细节。保持适当距离，不采摘、不破坏，不公开敏感位置。</p><p class="sz-source-note">此页展示档案排版方式；正式资料及来源由物种模块维护。</p></article>
    </section>
    <section id="atlas-panel-images" role="tabpanel" aria-labelledby="atlas-tab-images" data-atlas-panel="images" tabindex="0" hidden><div class="sz-state sz-atlas-empty"><p class="sz-eyebrow">图像样本</p><h2>暂无图像样本</h2><p>没有可展示的已审核图片。</p></div></section>
    <section id="atlas-panel-audio" role="tabpanel" aria-labelledby="atlas-tab-audio" data-atlas-panel="audio" tabindex="0" hidden><div class="sz-state sz-atlas-empty"><p class="sz-eyebrow">音频样本</p><h2>暂无音频样本</h2><p>没有可播放的已审核音频。</p></div></section>
    <section id="atlas-panel-relations" role="tabpanel" aria-labelledby="atlas-tab-relations" data-atlas-panel="relations" tabindex="0" hidden><div class="sz-state sz-atlas-empty"><p class="sz-eyebrow">知识关系</p><h2>暂无关系数据</h2><p>有来源的关系将在这里展示。</p></div></section>
</section>
<section data-atlas-category-view hidden><p class="sz-eyebrow">分类浏览</p><h1 data-atlas-category-title></h1><p class="sz-category-description">本演示目录下包含 1 个物种</p><button class="sz-species-result" type="button" data-atlas-open-species><span><strong>银杏</strong><em>Ginkgo biloba</em></span><span>查看物种 <span aria-hidden="true">→</span></span></button></section>
<div class="sz-state sz-state-loading" role="status" hidden>正在加载物种资料…</div>
<div class="sz-state sz-state-error" role="alert" hidden>物种资料加载失败，请重试。</div>
<c:url var="atlasBackUrl" value="${empty requestScope.atlasBackPath ? '/frontend/preview/public' : requestScope.atlasBackPath}"/>
<a class="sz-atlas-back" href="<c:out value='${atlasBackUrl}'/>"><c:out value="${empty requestScope.atlasBackLabel ? '返回公开前台预览' : requestScope.atlasBackLabel}"/> <span aria-hidden="true">↗</span></a>
