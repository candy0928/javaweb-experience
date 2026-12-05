<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:url var="baseUrl" value="/admin/species/manage"/>
<section class="sz-list-page">
    <header class="sz-page-heading">
        <div>
            <p class="sz-eyebrow">管理 · 基础资料</p>
            <h1>物种资料</h1>
        </div>
        <p class="sz-count">共 <c:out value="${total}"/> 个物种</p>
    </header>

    <c:if test="${not empty okMsg}"><p class="sz-alert sz-alert-success"><c:out value="${okMsg}"/></p></c:if>
    <c:if test="${not empty errMsg}"><p class="sz-alert sz-alert-danger"><c:out value="${errMsg}"/></p></c:if>

    <form class="sz-list-filter" method="get" action="${baseUrl}">
        <label>中文名 / 学名
            <input class="sz-field" type="search" name="keyword" maxlength="50"
                   value="<c:out value='${keyword}'/>" placeholder="试试“银杏”">
        </label>
        <label>类别
            <select class="sz-field" name="category">
                <option value="">全部</option>
                <c:forEach items="${categories}" var="option">
                    <option value="<c:out value='${option.key}'/>" <c:if test="${category eq option.key}">selected</c:if>><c:out value="${option.value}"/></option>
                </c:forEach>
            </select>
        </label>
        <button class="sz-button sz-button-primary" type="submit">筛选</button>
        <a class="sz-button" href="${baseUrl}">重置</a>
    </form>

    <div class="sz-table-scroll" role="region" aria-label="物种资料列表，可横向滚动" tabindex="0">
        <table class="sz-table">
            <thead><tr>
                <th>ID</th><th>中文名</th><th>学名</th><th>类别</th><th>保护级别</th><th>生境</th><th class="sz-actions-column">操作</th>
            </tr></thead>
            <tbody>
            <c:forEach items="${rows}" var="s">
                <tr>
                    <td><c:out value="${s.id}"/></td>
                    <td><strong><c:out value="${s.nameCn}"/></strong></td>
                    <td><em><c:out value="${s.nameLatin}"/></em></td>
                    <td><c:out value="${s.categoryLabel}"/></td>
                    <td><c:out value="${s.protectionLevelLabel}"/></td>
                    <td class="sz-cell-wrap"><c:out value="${s.habitat}"/></td>
                    <td class="sz-actions-column">
                        <a class="sz-button" href="${ctx}/admin/species/edit?id=${s.id}">编辑</a>
                        <a class="sz-text-link" href="${ctx}/species/${s.id}" target="_blank" rel="noopener">看前台</a>
                    </td>
                </tr>
            </c:forEach>
            <c:if test="${empty rows}">
                <tr><td colspan="7" class="sz-state sz-state-empty">没有符合条件的物种</td></tr>
            </c:if>
            </tbody>
        </table>
    </div>

    <nav class="sz-pagination" aria-label="分页">
        <span>共 <c:out value="${total}"/> 条，第 <c:out value="${pageNum}"/> 页</span>
        <c:if test="${pageNum > 1}">
            <c:url var="prevUrl" value="/admin/species/manage">
                <c:param name="keyword" value="${keyword}"/><c:param name="category" value="${category}"/>
                <c:param name="pageNum" value="${pageNum - 1}"/>
            </c:url>
            <a class="sz-button" href="${prevUrl}">上一页</a>
        </c:if>
        <c:if test="${total > pageNum * pageSize}">
            <c:url var="nextUrl" value="/admin/species/manage">
                <c:param name="keyword" value="${keyword}"/><c:param name="category" value="${category}"/>
                <c:param name="pageNum" value="${pageNum + 1}"/>
            </c:url>
            <a class="sz-button" href="${nextUrl}">下一页</a>
        </c:if>
    </nav>
</section>
