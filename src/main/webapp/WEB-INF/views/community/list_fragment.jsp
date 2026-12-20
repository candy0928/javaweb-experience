
<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<jsp:include page="community_styles.jsp"/>

<%-- 帖子列表容器，设置样式及主从页面交互标识 --%>
<section class="sz-panel community-feed" data-master-fragment data-master-category-value="<c:out value='${activeCategory}'/>">

    <%-- 页面标题及社区业务导航栏 --%>
    <header class="community-feed-header">
        <h1>社区帖子</h1>
        <jsp:include page="community_navigation.jsp"/>
    </header>

    <%-- 根据外部提供的基础路径生成搜索请求地址 --%>
    <c:url var="listUrl" value="${listBasePath}"/>
    <section class="community-search-panel" aria-label="帖子筛选">
        <%-- 分类快捷入口只改变 category，并保留当前关键词和分页大小 --%>
        <div class="community-filter-group community-filter-box">
            <h2 class="community-filter-heading">按类搜索</h2>
            <nav class="community-filter-options" aria-label="按分类搜索">
                <c:url var="allCategoryUrl" value="${listBasePath}">
                    <c:if test="${not empty listFilters.keyword}"><c:param name="keyword" value="${listFilters.keyword}"/></c:if>
                    <c:if test="${page.pageSize ne 10}"><c:param name="pageSize" value="${page.pageSize}"/></c:if>
                </c:url>
                <a class="community-filter-button community-category-button" href="<c:out value='${allCategoryUrl}'/>"<c:if test="${empty activeCategory}"> aria-current="page"</c:if>>全部</a>

                <c:url var="observationCategoryUrl" value="${listBasePath}">
                    <c:param name="category" value="OBSERVATION_NOTE"/>
                    <c:if test="${not empty listFilters.keyword}"><c:param name="keyword" value="${listFilters.keyword}"/></c:if>
                    <c:if test="${page.pageSize ne 10}"><c:param name="pageSize" value="${page.pageSize}"/></c:if>
                </c:url>
                <a class="community-filter-button community-category-button" href="<c:out value='${observationCategoryUrl}'/>"<c:if test="${activeCategory eq 'OBSERVATION_NOTE'}"> aria-current="page"</c:if>>观察笔记</a>

                <c:url var="scienceCategoryUrl" value="${listBasePath}">
                    <c:param name="category" value="SCIENCE"/>
                    <c:if test="${not empty listFilters.keyword}"><c:param name="keyword" value="${listFilters.keyword}"/></c:if>
                    <c:if test="${page.pageSize ne 10}"><c:param name="pageSize" value="${page.pageSize}"/></c:if>
                </c:url>
                <a class="community-filter-button community-category-button" href="<c:out value='${scienceCategoryUrl}'/>"<c:if test="${activeCategory eq 'SCIENCE'}"> aria-current="page"</c:if>>科普分享</a>

                <c:url var="identifyCategoryUrl" value="${listBasePath}">
                    <c:param name="category" value="ASK_ID"/>
                    <c:if test="${not empty listFilters.keyword}"><c:param name="keyword" value="${listFilters.keyword}"/></c:if>
                    <c:if test="${page.pageSize ne 10}"><c:param name="pageSize" value="${page.pageSize}"/></c:if>
                </c:url>
                <a class="community-filter-button community-category-button" href="<c:out value='${identifyCategoryUrl}'/>"<c:if test="${activeCategory eq 'ASK_ID'}"> aria-current="page"</c:if>>求鉴定</a>
            </nav>
        </div>

        <%-- 保留原有六个关键词快捷筛选入口 --%>
        <div class="community-filter-group community-filter-box">
            <h2 class="community-filter-heading">按关键词搜索</h2>
            <nav class="community-filter-options" aria-label="按关键词搜索">
                <c:forTokens items="银杏,鸟类,样线,叶片,松科,鸣声" delims="," var="tag">
                    <c:url var="tagUrl" value="${listBasePath}">
                        <c:param name="keyword" value="${tag}"/>
                        <c:if test="${not empty listFilters.category}"><c:param name="category" value="${listFilters.category}"/></c:if>
                        <c:if test="${page.pageSize ne 10}"><c:param name="pageSize" value="${page.pageSize}"/></c:if>
                    </c:url>
                    <a class="community-filter-button community-keyword-button" href="<c:out value='${tagUrl}'/>"><c:out value="${tag}"/></a>
                </c:forTokens>
            </nav>
        </div>

        <%-- 关键词搜索表单，使用GET方式提交查询条件 --%>
        <form method="get" action="<c:out value='${listUrl}'/>" class="sz-list-filter community-search" role="search">
            <%-- 隐藏输入框，保留当前每页显示数量 --%>
            <input type="hidden" name="pageSize" value="<c:out value='${page.pageSize}'/>">

            <%-- 如果存在分类条件，则搜索时保留当前分类 --%>
            <c:if test="${not empty listFilters.category}">
                <input type="hidden" name="category" value="<c:out value='${listFilters.category}'/>">
            </c:if>

            <%-- 关键词输入框，回显当前搜索关键词 --%>
            <label class="community-search-field" for="community-keyword">
                <span class="sr-only">关键词</span>
                <input id="community-keyword" class="sz-field" type="search" name="keyword" maxlength="200" value="<c:out value='${listFilters.keyword}'/>" placeholder="请输入关键词">
            </label>

            <%-- 提交搜索表单 --%>
            <button class="sz-button sz-button-primary community-search-submit" type="submit">筛选</button>
        </form>
    </section>

    <%-- 当前页没有帖子时显示空状态提示 --%>
    <c:if test="${empty page.list}"><p class="sz-state sz-state-empty">暂无已发布帖子</p></c:if>

    <%-- 循环遍历后端提供的当前页帖子集合 --%>
    <ul class="community-posts">
        <c:forEach items="${page.list}" var="item">

            <%-- 根据当前帖子ID生成详情访问链接 --%>
            <c:url var="detail" value="/community/posts/${item.id}">
                <c:if test="${not empty listFilters.category}"><c:param name="category" value="${listFilters.category}"/></c:if>
                <c:if test="${not empty listFilters.keyword}"><c:param name="keyword" value="${listFilters.keyword}"/></c:if>
                <c:param name="pageNum" value="${page.pageNum}"/>
                <c:param name="pageSize" value="${page.pageSize}"/>
            </c:url>

            <%-- 单个帖子卡片 --%>
            <li class="community-post-card">

                <%-- 显示帖子分类名称 --%>
                <span class="sz-badge sz-badge-success"><c:out value="${item.categoryLabel}"/></span>

                <%-- 显示帖子标题，点击可进入详情页面 --%>
                <h2><a data-md-open href="<c:out value='${detail}'/>"><c:out value="${item.title}"/></a></h2>

                <%-- 展示作者、发布时间、评论数及点赞数 --%>
                <p class="community-meta">
                    <span><c:out value="${item.authorName}" default="社区用户"/></span>
                    <span><fmt:formatDate value="${item.publishTime}" pattern="yyyy-MM-dd HH:mm"/></span>
                    <span>评论 <c:out value="${item.commentCount}"/></span>
                    <span>点赞 <c:out value="${item.likeCount}"/></span>
                </p>
            </li>
        </c:forEach>
    </ul>

    <%-- 引入公共列表工具栏的分页部分 --%>
    <jsp:include page="/WEB-INF/views/common/list-toolbar.jsp"><jsp:param name="part" value="pager"/></jsp:include>
</section>
