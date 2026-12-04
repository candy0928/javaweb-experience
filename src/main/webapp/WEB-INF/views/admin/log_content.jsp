<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:url var="baseUrl" value="/admin/log"/>
<section class="sz-list-page">
    <header class="sz-page-heading">
        <div>
            <p class="sz-eyebrow">管理 · 审计</p>
            <h1>操作日志</h1>
        </div>
        <p class="sz-count">共 <c:out value="${total}"/> 条</p>
    </header>

    <form class="sz-filter-bar" method="get" action="${baseUrl}">
        <label>操作人
            <input type="text" name="operator" value="<c:out value='${filters.operator}'/>" placeholder="账号或姓名">
        </label>
        <label>业务类型
            <select name="bizType">
                <option value="">全部</option>
                <c:forEach items="${bizTypes}" var="bt">
                    <option value="<c:out value='${bt}'/>" <c:if test="${filters.bizType eq bt}">selected</c:if>><c:out value="${bt}"/></option>
                </c:forEach>
            </select>
        </label>
        <label>结果
            <select name="result">
                <option value="">全部</option>
                <option value="SUCCESS" <c:if test="${filters.result eq 'SUCCESS'}">selected</c:if>>成功</option>
                <option value="FAIL" <c:if test="${filters.result eq 'FAIL'}">selected</c:if>>失败</option>
            </select>
        </label>
        <label>开始日期
            <input type="date" name="from" value="<c:out value='${filters.from}'/>">
        </label>
        <label>结束日期
            <input type="date" name="to" value="<c:out value='${filters.to}'/>">
        </label>
        <button type="submit" class="sz-button sz-button-primary">查询</button>
        <a class="sz-button" href="${baseUrl}">重置</a>
    </form>

    <div class="sz-table-scroll" role="region" aria-label="操作日志列表，可横向滚动" tabindex="0">
        <table class="sz-table">
            <thead><tr>
                <th>时间</th><th>操作人</th><th>身份</th><th>业务</th><th>动作</th>
                <th>结果</th><th>失败原因</th><th>IP</th>
            </tr></thead>
            <tbody>
            <c:forEach items="${rows}" var="r">
                <tr>
                    <td><c:out value="${r.operateTime}"/></td>
                    <td>
                        <c:choose>
                            <c:when test="${not empty r.operatorAccount}"><c:out value="${r.operatorAccount}"/></c:when>
                            <c:otherwise>匿名</c:otherwise>
                        </c:choose>
                        <c:if test="${not empty r.operatorName}"><small class="sz-muted"> / <c:out value="${r.operatorName}"/></small></c:if>
                    </td>
                    <td><c:out value="${r.execIdentity}"/></td>
                    <td><c:out value="${r.bizType}"/></td>
                    <td><c:out value="${r.action}"/></td>
                    <td>
                        <c:choose>
                            <c:when test="${r.result eq 'SUCCESS'}"><span class="sz-badge sz-badge-success">成功</span></c:when>
                            <c:otherwise><span class="sz-badge sz-badge-danger">失败</span></c:otherwise>
                        </c:choose>
                    </td>
                    <td class="sz-cell-wrap"><c:out value="${r.failReason}"/></td>
                    <td><c:out value="${r.ip}"/></td>
                </tr>
            </c:forEach>
            <c:if test="${empty rows}">
                <tr><td colspan="8" class="sz-state sz-state-empty">没有符合条件的操作记录</td></tr>
            </c:if>
            </tbody>
        </table>
    </div>

    <nav class="sz-pagination" aria-label="分页">
        <span>共 <c:out value="${total}"/> 条，第 <c:out value="${pageNum}"/> / <c:out value="${totalPages}"/> 页</span>
        <span>每页
            <c:forEach items="${[10,20,50,100]}" var="s">
                <c:url var="sizeUrl" value="/admin/log">
                    <c:param name="operator" value="${filters.operator}"/>
                    <c:param name="bizType" value="${filters.bizType}"/>
                    <c:param name="result" value="${filters.result}"/>
                    <c:param name="from" value="${filters.from}"/>
                    <c:param name="to" value="${filters.to}"/>
                    <c:param name="pageSize" value="${s}"/>
                </c:url>
                <a class="sz-page-size <c:if test='${pageSize eq s}'>sz-page-size-active</c:if>" href="${sizeUrl}"><c:out value="${s}"/></a>
            </c:forEach>
        </span>
        <c:url var="prevUrl" value="/admin/log">
            <c:param name="operator" value="${filters.operator}"/>
            <c:param name="bizType" value="${filters.bizType}"/>
            <c:param name="result" value="${filters.result}"/>
            <c:param name="from" value="${filters.from}"/>
            <c:param name="to" value="${filters.to}"/>
            <c:param name="pageSize" value="${pageSize}"/>
            <c:param name="pageNum" value="${pageNum - 1}"/>
        </c:url>
        <c:url var="nextUrl" value="/admin/log">
            <c:param name="operator" value="${filters.operator}"/>
            <c:param name="bizType" value="${filters.bizType}"/>
            <c:param name="result" value="${filters.result}"/>
            <c:param name="from" value="${filters.from}"/>
            <c:param name="to" value="${filters.to}"/>
            <c:param name="pageSize" value="${pageSize}"/>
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
