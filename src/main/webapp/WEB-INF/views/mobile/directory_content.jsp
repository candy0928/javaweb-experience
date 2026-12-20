<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<h2>探索生命的分类</h2>
<p class="sz-count">进入图鉴后可逐级展开分类目录（界—门—纲—目—科—属—种）。</p>
<form class="sz-mobile-search" method="get" action="${ctx}/species/list" role="search">
    <label class="sr-only" for="mobile-species-keyword">搜索物种</label>
    <input id="mobile-species-keyword" class="sz-field" type="search" name="keyword" maxlength="50" placeholder="搜索物种名，如 银杏">
    <button class="sz-button sz-button-primary" type="submit">搜索</button>
</form>
<nav aria-label="生物分类入口">
    <a class="sz-mobile-menu-link" href="${ctx}/species/list">全部物种<span aria-hidden="true">›</span></a>
    <a class="sz-mobile-menu-link" href="${ctx}/species/list?category=PLANT">植物界<span aria-hidden="true">›</span></a>
    <a class="sz-mobile-menu-link" href="${ctx}/species/list?category=ANIMAL">动物界<span aria-hidden="true">›</span></a>
</nav>
<p class="sz-mobile-footnote">图鉴列表与详情为响应式页面，手机上可直接浏览、搜索与收藏。</p>
