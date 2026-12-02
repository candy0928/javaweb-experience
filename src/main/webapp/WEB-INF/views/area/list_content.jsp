<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="listBasePath" value="/area/list" scope="request"/>
<section class="sz-panel">
<header class="sz-panel-heading"><h2>区域与分区</h2><a class="sz-button sz-button-primary" href="${ctx}/area/map">新建区域 · 地图绘制</a></header>
<jsp:include page="/WEB-INF/views/common/list-toolbar.jsp"><jsp:param name="part" value="filters"/></jsp:include>


    <div class="sz-table-scroll" role="region" aria-label="列表，可横向滚动" tabindex="0"><table class="sz-table sz-wide-table">
        <thead>
        <tr>
            <th>ID</th>
            <th>编码</th>
            <th>名称</th>
            <th>层级</th>
            <th>边界</th>
            <th>所属单位</th>
            <th>所属项目</th>
            <th>面积</th>
            <th>状态</th>
            <th>版本</th>
            <th>创建时间</th>
        </tr>
        </thead>
        <tbody>
        <c:forEach items="${page.list}" var="a">
            <tr>
                <td><c:out value="${a.id}"/></td>
                <td><code><c:out value="${a.areaCode}"/></code></td>
                <td>
                    <%-- 分区向右缩进，一眼能看出层级关系 --%>
                    <c:if test="${a.nodeType == 'ZONE'}">&nbsp;&nbsp;&nbsp;&nbsp;└ </c:if>
                    <c:out value="${a.areaName}"/>
                </td>
                <td><c:out value="${a.nodeTypeLabel}"/></td>
                <td><c:out value="${a.boundaryTypeLabel}"/></td>
                <td>单位 <c:out value="${a.orgId}"/></td>
                <td>
                    <c:choose>
                        <c:when test="${empty a.projectName}">-</c:when>
                        <c:otherwise><c:out value="${a.projectName}"/></c:otherwise>
                    </c:choose>
                </td>
                <td><c:out value="${a.areaSizeText}"/></td>
                <td><c:out value="${a.statusLabel}"/></td>
                <td>v<c:out value="${a.versionNo}"/></td>
                <td><fmt:formatDate value="${a.createTime}" pattern="yyyy-MM-dd HH:mm" timeZone="Asia/Shanghai"/></td>
            </tr>
        </c:forEach>
        <c:if test="${empty page.list}">
            <tr><td colspan="11" class="sz-state sz-state-empty">暂无作业区，去「新建区域」画一个</td></tr>
        </c:if>
        </tbody>
    </table></div>

    <jsp:include page="/WEB-INF/views/common/list-toolbar.jsp"><jsp:param name="part" value="pager"/></jsp:include>
<div class="sz-state sz-state-loading" role="status" hidden>正在加载列表…</div><div class="sz-state sz-state-error" role="alert" hidden>列表加载失败，请刷新重试。</div>
</section>
