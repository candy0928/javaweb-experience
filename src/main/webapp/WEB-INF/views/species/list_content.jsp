<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%-- 片段2：物种列表（成员4 交付；URL：/species/list?fragment=1，筛选参数同整页） --%>
<section class="sz-panel" data-atlas-category-view>
    <header class="sz-species-heading">
        <div>
            <h1>
                <c:choose>
                    <c:when test="${not empty currentTaxon}"><c:out value="${currentTaxon.nameCn}"/></c:when>
                    <c:otherwise>物种图鉴</c:otherwise>
                </c:choose>
            </h1>
            <c:if test="${not empty currentTaxon}">
                <p class="sz-category-description">
                    <c:out value="${currentTaxon.nameLatin}" default=""/> ·
                    该分类及下级共 <c:out value="${currentTaxonCount}"/> 个物种
                </p>
            </c:if>
        </div>
        <span class="sz-badge sz-badge-success">共 <c:out value="${page.total}"/> 条</span>
    </header>

    <c:url var="listUrl" value="/species/list"/>
    <%-- data-master-bypass：图鉴筛选必须整页提交，否则 master-detail 只刷新右栏，左树定位/展开/高亮会不同步（任务书 3(2)） --%>
    <form method="get" action="<c:out value='${listUrl}'/>" class="sz-list-filter" data-list-filter data-master-bypass role="search" aria-label="图鉴筛选">
        <input type="hidden" name="pageSize" value="<c:out value='${page.pageSize}'/>">
        <c:if test="${not empty listFilters.taxonId}">
            <input type="hidden" name="taxonId" value="<c:out value='${listFilters.taxonId}'/>">
        </c:if>
        <label>中文名 / 学名
            <input class="sz-field" type="search" name="keyword" maxlength="50"
                   value="<c:out value='${listFilters.keyword}'/>" placeholder="试试“银杏”">
        </label>
        <label>类别
            <select class="sz-field" name="category">
                <option value="">全部</option>
                <c:forEach items="${categories}" var="option">
                    <option value="<c:out value='${option.key}'/>"<c:if test="${listFilters.category == option.key}"> selected</c:if>><c:out value="${option.value}"/></option>
                </c:forEach>
            </select>
        </label>
        <button class="sz-button sz-button-primary" type="submit">筛选</button>
        <a class="sz-button" href="<c:out value='${listUrl}'/>" data-list-reset>重置</a>
    </form>

    <c:if test="${not empty matchedTaxonName}">
        <p class="sz-alert sz-alert-success" style="margin-bottom:14px">
            已在分类目录中定位并展开「<strong><c:out value="${matchedTaxonName}"/></strong>」，
            下方列表显示该分类下的全部物种。
            <a class="sz-text-link" href="<c:out value='${listUrl}'/>">清除关键词</a>
        </p>
    </c:if>

    <c:choose>
        <c:when test="${empty page.list}">
            <p class="sz-state sz-state-empty">没有符合条件的物种，换个关键词试试。</p>
        </c:when>
        <c:otherwise>
            <ul class="sz-species-result-list">
                <c:forEach items="${page.list}" var="item">
                    <li>
                        <a class="sz-species-result" href="${pageContext.request.contextPath}/species/${item.id}"
                           data-fragment-url="${pageContext.request.contextPath}/species/${item.id}?fragment=1">
                            <c:if test="${not empty item.coverImage}">
                                <img class="sz-species-cover" src="${pageContext.request.contextPath}${item.coverImage}" alt="<c:out value='${item.nameCn}'/> 缩略图" loading="lazy">
                            </c:if>
                            <span>
                                <strong><c:out value="${item.nameCn}"/></strong>
                                <em><c:out value="${item.nameLatin}" default=""/></em>
                                <small><c:out value="${item.classPath}" default=""/></small>
                            </span>
                            <span class="sz-species-result-meta">
                                <c:out value="${item.categoryLabel}"/>
                                <c:if test="${not empty item.protectionLevel}">
                                    <span class="sz-badge sz-badge-success"><c:out value="${item.protectionLevelLabel}"/></span>
                                </c:if>
                                查看 <span aria-hidden="true">→</span>
                            </span>
                        </a>
                    </li>
                </c:forEach>
            </ul>
        </c:otherwise>
    </c:choose>

    <jsp:include page="/WEB-INF/views/common/list-toolbar.jsp"><jsp:param name="part" value="pager"/></jsp:include>
</section>
