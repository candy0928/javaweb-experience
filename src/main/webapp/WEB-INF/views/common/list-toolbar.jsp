<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:choose>
    <c:when test="${param.part == 'filters'}">
        <%-- 固定JSP路径只由服务端设置，不能把param直接作为include路径。 --%>
        <c:choose>
            <c:when test="${not empty requestScope.listFilterContent}"><jsp:include page="${requestScope.listFilterContent}"/></c:when>
            <c:when test="${requestScope.listFilterEnabled}">
                <c:url var="filterAction" value="${requestScope.listBasePath}"/>
                <form class="sz-list-filters" method="get" action="<c:out value='${filterAction}'/>" data-list-filter role="search" aria-label="列表筛选">
                    <div class="sz-filter-field"><label class="sz-search-label">${empty requestScope.listKeywordLabel ? '关键词' : ''}<c:if test="${not empty requestScope.listKeywordLabel}"><c:out value="${requestScope.listKeywordLabel}"/></c:if>
                        <input class="sz-field" type="search" name="keyword" maxlength="50" value="<c:out value='${requestScope.listFilters["keyword"]}'/>">
                    </label></div>
                    <c:if test="${not empty requestScope.listStatusOptions}">
                        <div class="sz-filter-field"><label class="sz-search-label">状态
                            <select class="sz-field" name="status"><option value="">全部状态</option><c:forEach items="${requestScope.listStatusOptions}" var="option"><option value="<c:out value='${option.key}'/>"<c:if test="${requestScope.listFilters['status'] == option.key}"> selected</c:if>><c:out value="${option.value}"/></option></c:forEach></select>
                        </label></div>
                    </c:if>
                    <c:forEach items="${requestScope.listFilters}" var="filter"><c:if test="${filter.key != 'keyword' and filter.key != 'status' and filter.key != 'pageNum' and filter.key != 'pageSize'}"><input type="hidden" name="<c:out value='${filter.key}'/>" value="<c:out value='${filter.value}'/>"></c:if></c:forEach>
                    <input type="hidden" name="pageNum" value="1"><input type="hidden" name="pageSize" value="${page.pageSize}">
                    <div class="sz-filter-actions"><button type="submit" class="sz-button sz-button-primary">查询</button><a class="sz-button" href="<c:out value='${filterAction}'/>" data-list-reset>重置</a></div>
                </form>
            </c:when>
        </c:choose>
    </c:when>
    <c:when test="${param.part == 'pager'}">
        <nav class="sz-pager" aria-label="列表分页">
            <div class="sz-page-sizes">
                <span>共 <c:out value="${page.total}"/> 条，第 <c:out value="${page.total == 0 ? 0 : page.pageNum}"/> / <c:out value="${page.totalPages}"/> 页</span>
                <span>每页</span>
                <c:forEach var="size" items="${pageSizes}">
                    <c:choose>
                        <c:when test="${page.pageSize == size}"><strong aria-current="true"><c:out value="${size}"/></strong></c:when>
                        <c:otherwise>
                            <c:url var="sizeUrl" value="${requestScope.listBasePath}">
                                <c:forEach items="${requestScope.listFilters}" var="filter"><c:param name="${filter.key}" value="${filter.value}"/></c:forEach>
                                <c:param name="pageNum" value="1"/><c:param name="pageSize" value="${size}"/>
                            </c:url>
                            <a href="<c:out value='${sizeUrl}'/>" data-list-page="1" data-list-size="${size}" aria-label="每页${size}条"><c:out value="${size}"/></a>
                        </c:otherwise>
                    </c:choose>
                </c:forEach>
                <span>条</span>
            </div>
            <div class="sz-pager-nav">
                <c:choose>
                    <c:when test="${page.hasPrev}">
                        <c:url var="prevUrl" value="${requestScope.listBasePath}">
                            <c:forEach items="${requestScope.listFilters}" var="filter"><c:param name="${filter.key}" value="${filter.value}"/></c:forEach>
                            <c:param name="pageNum" value="${page.pageNum - 1}"/><c:param name="pageSize" value="${page.pageSize}"/>
                        </c:url>
                        <a class="sz-button" href="<c:out value='${prevUrl}'/>" data-list-page="${page.pageNum - 1}" data-list-size="${page.pageSize}">上一页</a>
                    </c:when>
                    <c:otherwise><span class="sz-button" aria-disabled="true">上一页</span></c:otherwise>
                </c:choose>
                <c:choose>
                    <c:when test="${page.hasNext}">
                        <c:url var="nextUrl" value="${requestScope.listBasePath}">
                            <c:forEach items="${requestScope.listFilters}" var="filter"><c:param name="${filter.key}" value="${filter.value}"/></c:forEach>
                            <c:param name="pageNum" value="${page.pageNum + 1}"/><c:param name="pageSize" value="${page.pageSize}"/>
                        </c:url>
                        <a class="sz-button" href="<c:out value='${nextUrl}'/>" data-list-page="${page.pageNum + 1}" data-list-size="${page.pageSize}">下一页</a>
                    </c:when>
                    <c:otherwise><span class="sz-button" aria-disabled="true">下一页</span></c:otherwise>
                </c:choose>
            </div>
        </nav>
    </c:when>
    <c:otherwise>
        <div class="sz-list-toolbar">
            <div class="sz-list-selection">
                <label class="sz-checkbox-label"><input type="checkbox" data-list-all disabled>全选本页</label>
                <span class="sz-selected-count" aria-live="polite">已选 <strong data-list-count>0</strong> 条</span>
                <button type="button" class="sz-button" data-list-clear disabled>取消选择</button>
            </div>
            <div class="sz-list-actions"><button type="button" class="sz-button sz-button-danger" data-list-delete disabled>批量删除</button></div>
            <p class="sz-list-hint" data-list-delete-reason>组件加载后可选择记录；删除能力由所属模块提供。</p>
        </div>
        <p class="sz-list-hint sz-list-feedback">仅选择当前页，翻页或更改筛选会清空选择。</p>
        <div class="sz-list-feedback sz-alert" data-list-feedback role="status" aria-live="polite" hidden></div>
        <dialog class="sz-dialog" data-list-dialog aria-label="确认批量删除">
            <h2>确认批量删除</h2>
            <p data-list-confirm-summary></p>
            <div class="sz-delete-impact" data-list-confirm-impact></div>
            <div class="sz-dialog-actions">
                <button type="button" class="sz-button" data-list-cancel>取消</button>
                <button type="button" class="sz-button sz-button-danger" data-list-confirm>确认删除</button>
            </div>
        </dialog>
    </c:otherwise>
</c:choose>
