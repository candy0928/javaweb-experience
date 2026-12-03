<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<section data-master-fragment data-master-category-value="<c:out value='${demoCategory}'/>">
<div class="sz-preview-strip"><span class="sz-badge sz-badge-success">主从视图·布局示例</span><span>演示分类、列表和详情切换，不代表真实业务记录。</span></div>
<p class="sz-eyebrow">${demoMode == 'atlas' ? '沿着分类，认识自然' : '把发现留给更多人'}</p><h1>${demoMode == 'atlas' ? '每个物种，都有自己的故事。' : '一起观察，一起求知。'}</h1>
<p class="sz-master-note">点击卡片查看详情，左侧分类栏保持不动。浏览器后退可返回列表。</p>
<div class="sz-portal-cards">
<c:choose><c:when test="${demoMode == 'community'}"><c:set var="items" value="note"/></c:when><c:when test="${demoCategory == 'plant'}"><c:set var="items" value="leaf"/></c:when><c:when test="${demoCategory == 'animal'}"><c:set var="items" value="bird"/></c:when><c:otherwise><c:set var="items" value="leaf,bird"/></c:otherwise></c:choose>
<c:forTokens items="${items}" delims="," var="item">
<c:url var="detailUrl" value="/frontend/preview/master-detail"><c:param name="mode" value="${demoMode}"/><c:param name="category" value="${demoCategory}"/><c:param name="item" value="${item}"/></c:url>
<a class="sz-portal-card" data-master-link href="<c:out value='${detailUrl}'/>"><span class="sz-portal-art" aria-hidden="true">${item == 'leaf' ? '叶' : item == 'bird' ? '羽' : '记'}</span><span class="sz-eyebrow">界面示例</span><h2>${item == 'leaf' ? '从一片叶开始' : item == 'bird' ? '听一声林间鸟鸣' : '一次林间观察手记'}</h2><p>查看详情 <span aria-hidden="true">↗</span></p></a>
</c:forTokens></div></section>
