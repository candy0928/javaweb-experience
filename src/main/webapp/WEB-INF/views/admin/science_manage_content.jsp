<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<link rel="stylesheet" href="${ctx}/static/css/m7-glance.css?v=20261211a">

<section class="sz-list-page sz-list-ui" data-list-ui data-can-delete="true"
           data-delete-url="${ctx}/admin/science/batchDelete" data-object-label="科普内容"
           data-delete-impact="删除后科普内容从列表移除，前台不再展示。"
           data-total="${rows.size()}" data-page-num="1" data-page-size="20">
      <jsp:include page="/WEB-INF/views/common/list-toolbar.jsp"><jsp:param name="part" value="selection"/></jsp:include>
    <c:if test="${not empty okMsg}"><p class="sz-alert sz-alert-success" role="status"><c:out value="${okMsg}"/></p></c:if>
    <c:if test="${not empty errMsg}"><p class="sz-alert sz-alert-danger" role="alert"><c:out value="${errMsg}"/></p></c:if>

    <form class="sz-list-filter sz-config-filter" method="get" action="${ctx}/admin/science/manage">
        <label>状态
            <select name="status" onchange="this.form.submit()">
                <option value="">全部</option>
                <option value="PUBLISHED" <c:if test="${statusFilter eq 'PUBLISHED'}">selected</c:if>>已发布</option>
                <option value="DRAFT" <c:if test="${statusFilter eq 'DRAFT'}">selected</c:if>>待发布</option>
                <option value="OFFLINE" <c:if test="${statusFilter eq 'OFFLINE'}">selected</c:if>>已下架</option>
            </select>
        </label>
        <noscript><button type="submit" class="sz-button sz-button-primary">筛选</button></noscript>
        <a class="sz-button sz-button-primary" href="${ctx}/admin/science/edit">新建科普</a>
    </form>

    <div class="sz-table-scroll" role="region" aria-label="科普内容列表" tabindex="0">
        <table class="sz-table sz-wide-table sz-sci-table">
            <thead><tr><th class="sz-check-column">选择</th><th>标题</th><th>状态</th><th>发布时间</th><th>操作</th></tr></thead>
            <tbody>
            <c:forEach items="${rows}" var="p">
                <tr>
                    <td><input type="checkbox" data-list-row value="${p.id}" aria-label="选择科普 ${p.id}"></td>
                    <td><c:out value="${p.title}"/></td>
                    <td>
                        <c:choose>
                            <c:when test="${p.status eq 'PUBLISHED'}"><span class="sz-badge sz-badge-success">已发布</span></c:when>
                            <c:when test="${p.status eq 'DRAFT' or p.status eq 'REVIEW'}"><span class="sz-badge">待发布</span></c:when>
                            <c:when test="${p.status eq 'OFFLINE'}"><span class="sz-badge sz-badge-danger">已下架</span></c:when>
                            <c:otherwise><span class="sz-badge"><c:out value="${p.status}"/></span></c:otherwise>
                        </c:choose>
                    </td>
                    <td><c:if test="${not empty p.publishTime}"><fmt:formatDate value="${p.publishTime}" pattern="yyyy-MM-dd HH:mm"/></c:if></td>
                    <td>
                        <a class="sz-button" href="${ctx}/admin/science/edit?id=${p.id}">查看/编辑</a>
                        <form method="post" action="${ctx}/admin/science/${p.id}/status" style="display:inline">
                            <c:choose>
                                <c:when test="${p.status eq 'PUBLISHED'}"><input type="hidden" name="to" value="OFFLINE"><button type="submit" class="sz-button sz-button-danger">下架</button></c:when>
                                <c:otherwise><input type="hidden" name="to" value="PUBLISHED"><button type="submit" class="sz-button sz-button-primary">发布</button></c:otherwise>
                            </c:choose>
                        </form>
                    </td>
                </tr>
            </c:forEach>
            <c:if test="${empty rows}"><tr><td colspan="4"><div class="sz-state sz-state-empty">暂无科普内容。</div></td></tr></c:if>
            </tbody>
        </table>
    </div>

    <nav class="sz-pager" aria-label="分页">
        <div class="sz-page-sizes"><span>共 <c:out value="${total}"/> 条</span><span>第 ${pageNum} / ${totalPages} 页</span></div>
        <div class="sz-pager-nav">
            <c:if test="${pageNum > 1}">
                <a class="sz-button" href="${ctx}/admin/science/manage?pageNum=${pageNum-1}<c:if test='${not empty statusFilter}'>&amp;status=${statusFilter}</c:if>">上一页</a>
            </c:if>
            <c:if test="${pageNum < totalPages}">
                <a class="sz-button" href="${ctx}/admin/science/manage?pageNum=${pageNum+1}<c:if test='${not empty statusFilter}'>&amp;status=${statusFilter}</c:if>">下一页</a>
            </c:if>
        </div>
    </nav>
</section>
