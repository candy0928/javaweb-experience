<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<article data-master-fragment data-master-category-value="<c:out value='${demoCategory}'/>">
<c:url var="listUrl" value="/frontend/preview/master-detail"><c:param name="mode" value="${demoMode}"/><c:param name="category" value="${demoCategory}"/></c:url>
<a class="sz-text-link" data-master-link href="<c:out value='${listUrl}'/>">← 返回列表</a>
<div class="sz-preview-strip"><span class="sz-badge sz-badge-success">右栏详情·布局示例</span><span>非真实物种档案或用户帖子</span></div>
<p class="sz-eyebrow">${demoMode == 'atlas' ? '观察线索' : '自然观察手记'}</p><h1>${demoItem == 'leaf' ? '从一片叶开始' : demoItem == 'bird' ? '听一声林间鸟鸣' : '一次林间观察手记'}</h1>
<div class="sz-panel sz-master-article"><h2>先观察，再记录。</h2><p>留意叶片的轮廓、枝干的纹理，也听一听周围的声音。把时间、地点和观察到的特征记录下来，让每一次发现都有迹可循。</p><p>这里用于演示列表与详情在右栏切换。真实物种资料、帖子内容与评论点赞由对应模块接入。</p></div>
</article>
