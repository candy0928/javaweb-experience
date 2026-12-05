<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<section class="sz-list-page">
    <header class="sz-page-heading">
        <div>
            <p class="sz-eyebrow">管理 · 基础资料</p>
            <h1>知识关系</h1>
        </div>
        <p class="sz-count">共 <c:out value="${total}"/> 条关联</p>
    </header>

    <c:if test="${not empty okMsg}"><p class="sz-alert sz-alert-success"><c:out value="${okMsg}"/></p></c:if>
    <c:if test="${not empty errMsg}"><p class="sz-alert sz-alert-danger"><c:out value="${errMsg}"/></p></c:if>

    <%-- 筛选 --%>
    <form class="sz-list-filter" method="get" action="${ctx}/admin/knowledge/manage">
        <label>物种
            <select class="sz-field" name="speciesId">
                <option value="">全部物种</option>
                <c:forEach items="${speciesOptions}" var="s">
                    <option value="${s.id}" <c:if test="${speciesId eq s.id}">selected</c:if>><c:out value="${s.name}"/></option>
                </c:forEach>
            </select>
        </label>
        <label>关系类型
            <select class="sz-field" name="relationType">
                <option value="">全部类型</option>
                <c:forEach items="${relationTypes}" var="option">
                    <option value="<c:out value='${option.key}'/>" <c:if test="${relationType eq option.key}">selected</c:if>><c:out value="${option.value}"/></option>
                </c:forEach>
            </select>
        </label>
        <button class="sz-button sz-button-primary" type="submit">筛选</button>
        <a class="sz-button" href="${ctx}/admin/knowledge/manage">重置</a>
    </form>

    <%-- 新增关联 --%>
    <details class="sz-panel" style="padding:16px 18px;margin-bottom:18px" <c:if test="${not empty speciesId}">open</c:if>>
        <summary style="cursor:pointer;font-weight:600">新增关联</summary>
        <form class="sz-list-filter" method="post" action="${ctx}/admin/knowledge/add" style="margin-top:14px">
            <label>物种 <em>*</em>
                <select class="sz-field" name="speciesId" required>
                    <option value="">请选择</option>
                    <c:forEach items="${speciesOptions}" var="s">
                        <option value="${s.id}" <c:if test="${speciesId eq s.id}">selected</c:if>><c:out value="${s.name}"/></option>
                    </c:forEach>
                </select>
            </label>
            <label>关系类型 <em>*</em>
                <select class="sz-field" name="relationType" required>
                    <c:forEach items="${relationTypes}" var="option">
                        <option value="<c:out value='${option.key}'/>"><c:out value="${option.value}"/></option>
                    </c:forEach>
                </select>
            </label>
            <label>知识实体 <em>*</em>
                <select class="sz-field" name="entityId" required>
                    <option value="">请选择</option>
                    <c:forEach items="${entities}" var="e">
                        <option value="${e.id}"><c:out value="${e.name}"/></option>
                    </c:forEach>
                </select>
            </label>
            <label>关系说明
                <input class="sz-field" type="text" name="relationDesc" maxlength="500" placeholder="例如：银杏常见于温带落叶阔叶林">
            </label>
            <label>资料来源
                <input class="sz-field" type="text" name="source" maxlength="200" placeholder="例如：《中国植物志》">
            </label>
            <button class="sz-button sz-button-primary" type="submit">添加</button>
        </form>
    </details>

    <div class="sz-table-scroll" role="region" aria-label="知识关系列表" tabindex="0">
        <table class="sz-table">
            <thead><tr>
                <th>ID</th><th>物种</th><th>关系</th><th>知识实体</th><th>说明</th><th>来源</th><th class="sz-actions-column">操作</th>
            </tr></thead>
            <tbody>
            <c:forEach items="${rows}" var="r">
                <tr>
                    <td><c:out value="${r.id}"/></td>
                    <td><c:out value="${r.speciesName}"/></td>
                    <td><c:out value="${r.relationType}"/></td>
                    <td><c:out value="${r.entityName}"/></td>
                    <td class="sz-cell-wrap"><c:out value="${r.relationDesc}"/></td>
                    <td class="sz-cell-wrap"><c:out value="${r.source}"/></td>
                    <td class="sz-actions-column">
                        <form method="post" action="${ctx}/admin/knowledge/remove" style="display:inline">
                            <input type="hidden" name="id" value="${r.id}">
                            <input type="hidden" name="speciesId" value="${r.speciesId}">
                            <button class="sz-button sz-button-danger" type="submit">删除</button>
                        </form>
                    </td>
                </tr>
            </c:forEach>
            <c:if test="${empty rows}">
                <tr><td colspan="7" class="sz-state sz-state-empty">还没有关联，展开上方「新增关联」添加一条</td></tr>
            </c:if>
            </tbody>
        </table>
    </div>

    <nav class="sz-pagination" aria-label="分页">
        <span>共 <c:out value="${total}"/> 条，第 <c:out value="${pageNum}"/> 页</span>
        <c:if test="${pageNum > 1}">
            <c:url var="prevUrl" value="/admin/knowledge/manage">
                <c:param name="speciesId" value="${speciesId}"/><c:param name="relationType" value="${relationType}"/>
                <c:param name="pageNum" value="${pageNum - 1}"/>
            </c:url>
            <a class="sz-button" href="${prevUrl}">上一页</a>
        </c:if>
        <c:if test="${total > pageNum * pageSize}">
            <c:url var="nextUrl" value="/admin/knowledge/manage">
                <c:param name="speciesId" value="${speciesId}"/><c:param name="relationType" value="${relationType}"/>
                <c:param name="pageNum" value="${pageNum + 1}"/>
            </c:url>
            <a class="sz-button" href="${nextUrl}">下一页</a>
        </c:if>
    </nav>
</section>
