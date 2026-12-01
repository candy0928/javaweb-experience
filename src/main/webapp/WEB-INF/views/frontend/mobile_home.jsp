<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<section class="sz-mobile-hero"><p class="sz-eyebrow">在身边，发现自然</p><h1>把自然，<br>装进口袋。</h1><p>记录一片叶，倾听一声鸟鸣。<br>让每一次好奇都有迹可循。</p><a class="sz-button sz-button-primary" href="${ctx}/frontend/preview/mobile?section=atlas">探索物种图鉴 <span aria-hidden="true">↗</span></a></section>
<div class="sz-mobile-section-heading"><h2>四种方式，认识自然</h2></div>
<div class="sz-mobile-feature-grid">
    <a href="${ctx}/frontend/preview/mobile?section=identify"><span>01 / 影像</span><strong>识图</strong><p>用照片寻找物种线索。</p></a>
    <a href="${ctx}/frontend/preview/mobile?section=identify#sound-intro"><span>02 / 声音</span><strong>知音</strong><p>听见自然，留住发现。</p></a>
    <a href="${ctx}/frontend/preview/mobile?section=atlas"><span>03 / 图鉴</span><strong>知识</strong><p>沿分类目录认识物种。</p></a>
    <a href="${ctx}/frontend/preview/mobile?section=community#qa-intro"><span>04 / 问答</span><strong>知道</strong><p>带着问题，继续探索。</p></a>
</div>
<section class="sz-mobile-note"><p class="sz-eyebrow">自然观察手记</p><h2>先观察，再求证。</h2><p>留下清晰的图片、声音与现场背景，给每一次辨识更多依据。</p><button type="button" class="sz-button" data-drawer-open="taxonomy" aria-controls="mobile-drawer" aria-expanded="false">打开分类目录 <span aria-hidden="true">→</span></button></section>
