<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<p class="sz-eyebrow">探索与发现</p><h2>${demoMode == 'atlas' ? '生物分类目录' : '社区分类'}</h2>
<p class="sz-count">固定分类，右侧切换内容</p>
<nav aria-label="分类筛选">
<c:choose><c:when test="${demoMode == 'atlas'}"><c:set var="categories" value="all,plant,animal"/></c:when><c:otherwise><c:set var="categories" value="all,NOTE,SCIENCE,IDENTIFY_HELP"/></c:otherwise></c:choose>
<c:forTokens items="${categories}" delims="," var="category">
    <c:url var="categoryUrl" value="/frontend/preview/master-detail"><c:param name="mode" value="${demoMode}"/><c:param name="category" value="${category}"/></c:url>
    <a class="sz-master-category" data-master-link data-master-category href="<c:out value='${categoryUrl}'/>" <c:if test="${demoCategory == category}">aria-current="page"</c:if>><c:choose><c:when test="${category == 'all'}">全部</c:when><c:when test="${category == 'plant'}">植物界</c:when><c:when test="${category == 'animal'}">动物界</c:when><c:when test="${category == 'NOTE'}">观察笔记</c:when><c:when test="${category == 'SCIENCE'}">科普分享</c:when><c:otherwise>求鉴定</c:otherwise></c:choose><span aria-hidden="true">→</span></a>
</c:forTokens></nav>
<p class="sz-master-note">交互演示，示例内容未入库。正式分类与数据由对应业务模块提供。</p>
