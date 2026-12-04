<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:url var="baseUrl" value="/admin/config"/>
<section class="sz-list-page">
    <header class="sz-page-heading">
        <div>
            <p class="sz-eyebrow">管理 · 系统</p>
            <h1>接口配置</h1>
        </div>
        <p class="sz-count">共 <c:out value="${total}"/> 项</p>
    </header>

    <c:if test="${not empty okMsg}"><p class="sz-alert sz-alert-success"><c:out value="${okMsg}"/></p></c:if>
    <c:if test="${not empty errMsg}"><p class="sz-alert sz-alert-danger"><c:out value="${errMsg}"/></p></c:if>

    <form class="sz-filter-bar" method="get" action="${baseUrl}">
        <label>关键字
            <input type="text" name="keyword" value="<c:out value='${keyword}'/>" placeholder="接口编码或名称">
        </label>
        <label>状态
            <select name="status">
                <option value="">全部</option>
                <option value="ACTIVE" <c:if test="${status eq 'ACTIVE'}">selected</c:if>>启用</option>
                <option value="INACTIVE" <c:if test="${status eq 'INACTIVE'}">selected</c:if>>停用</option>
            </select>
        </label>
        <button type="submit" class="sz-button sz-button-primary">查询</button>
        <a class="sz-button" href="${baseUrl}">重置</a>
        <a class="sz-button sz-button-primary" href="${ctx}/admin/config/edit">新建配置</a>
    </form>

    <p class="sz-hint">密钥只允许写入，页面与接口都不会回传明文；表格中只显示「已配置 / 未配置」。</p>

    <div class="sz-table-scroll" role="region" aria-label="接口配置列表，可横向滚动" tabindex="0">
        <table class="sz-table">
            <thead><tr>
                <th>接口编码</th><th>名称</th><th>地址</th><th>调用模式</th><th>密钥</th><th>状态</th><th>备注</th><th class="sz-actions-column">操作</th>
            </tr></thead>
            <tbody>
            <c:forEach items="${rows}" var="r">
                <tr>
                    <td><c:out value="${r.apiCode}"/></td>
                    <td><c:out value="${r.apiName}"/></td>
                    <td class="sz-cell-wrap"><c:out value="${r.baseUrl}"/></td>
                    <td>
                        <c:choose>
                            <c:when test="${r.callMode eq 'REMOTE_API'}">远程接口</c:when>
                            <c:otherwise>模拟结果</c:otherwise>
                        </c:choose>
                    </td>
                    <td>
                        <c:choose>
                            <c:when test="${r.secretConfigured}"><span class="sz-badge sz-badge-success">已配置</span></c:when>
                            <c:otherwise><span class="sz-badge">未配置</span></c:otherwise>
                        </c:choose>
                    </td>
                    <td>
                        <c:choose>
                            <c:when test="${r.status eq 'ACTIVE'}"><span class="sz-badge sz-badge-success">启用</span></c:when>
                            <c:otherwise><span class="sz-badge">停用</span></c:otherwise>
                        </c:choose>
                    </td>
                    <td class="sz-cell-wrap"><c:out value="${r.remark}"/></td>
                    <td class="sz-actions-column">
                        <a class="sz-button" href="${ctx}/admin/config/edit?id=${r.id}">编辑</a>
                        <form method="post" action="${ctx}/admin/config/status" style="display:inline">
                            <input type="hidden" name="id" value="${r.id}">
                            <input type="hidden" name="status" value="${r.status eq 'ACTIVE' ? 'INACTIVE' : 'ACTIVE'}">
                            <button type="submit" class="sz-button">
                                <c:out value="${r.status eq 'ACTIVE' ? '停用' : '启用'}"/>
                            </button>
                        </form>
                    </td>
                </tr>
            </c:forEach>
            <c:if test="${empty rows}">
                <tr><td colspan="8" class="sz-state sz-state-empty">还没有接口配置，点「新建配置」添加一项</td></tr>
            </c:if>
            </tbody>
        </table>
    </div>

    <nav class="sz-pagination" aria-label="分页">
        <span>共 <c:out value="${total}"/> 项，第 <c:out value="${pageNum}"/> / <c:out value="${totalPages}"/> 页</span>
        <c:url var="prevUrl" value="/admin/config">
            <c:param name="keyword" value="${keyword}"/><c:param name="status" value="${status}"/>
            <c:param name="pageNum" value="${pageNum - 1}"/>
        </c:url>
        <c:url var="nextUrl" value="/admin/config">
            <c:param name="keyword" value="${keyword}"/><c:param name="status" value="${status}"/>
            <c:param name="pageNum" value="${pageNum + 1}"/>
        </c:url>
        <c:choose>
            <c:when test="${pageNum > 1}"><a class="sz-button" href="${prevUrl}">上一页</a></c:when>
            <c:otherwise><button class="sz-button" disabled>上一页</button></c:otherwise>
        </c:choose>
        <c:choose>
            <c:when test="${pageNum < totalPages}"><a class="sz-button" href="${nextUrl}">下一页</a></c:when>
            <c:otherwise><button class="sz-button" disabled>下一页</button></c:otherwise>
        </c:choose>
    </nav>
</section>
