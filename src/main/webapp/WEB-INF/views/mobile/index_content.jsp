<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<section class="sz-mobile-hero"><p class="sz-eyebrow">在身边，发现自然</p><h1>把自然，<br>装进口袋。</h1><p>记录一片叶，倾听一声鸟鸣。<br>让每次好奇都有迹可循。</p><a class="sz-button sz-button-primary" href="${ctx}/species/list">探索物种图鉴 →</a></section>
<section><div class="sz-mobile-section-heading"><h2>四种方式，认识自然</h2></div><div class="sz-mobile-feature-grid"><a href="${ctx}/identify/file/list"><span>01 / 影像</span><strong>识图</strong><p>上传照片，保留观察线索。</p></a><a href="${ctx}/audio/task/new"><span>02 / 声音</span><strong>知音</strong><p>听见自然，记录发现。</p></a><a href="${ctx}/species/list"><span>03 / 图鉴</span><strong>知识</strong><p>沿着分类，探索生命。</p></a><a href="${ctx}/qa/session/list"><span>04 / 问答</span><strong>知道</strong><p>带着问题，继续求知。</p></a></div></section>
<section class="sz-mobile-note"><p class="sz-eyebrow">一起观察，一起求知</p><h2>分享你的自然手记。</h2><p>公开图鉴与社区无需登录即可浏览，上传、问答和个人记录需要登录。</p><a class="sz-text-link" href="${ctx}/community/posts">浏览自然社区 →</a></section>
