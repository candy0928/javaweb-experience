<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<h2>探索生命的分类</h2><p class="sz-count">进入图鉴后可以逐级展开分类目录。</p>
<nav aria-label="生物分类入口"><a class="sz-mobile-menu-link" href="${ctx}/species/list">全部物种 →</a><a class="sz-mobile-menu-link" href="${ctx}/species/list?category=PLANT">植物界 →</a><a class="sz-mobile-menu-link" href="${ctx}/species/list?category=ANIMAL">动物界 →</a></nav>
