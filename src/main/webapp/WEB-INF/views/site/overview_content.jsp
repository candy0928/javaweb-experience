<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<link rel="stylesheet" href="${ctx}/static/css/area-editor.css?v=20261209h">
<link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css">
<script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>

<section class="sz-area-overview" id="site-overview-context"
         data-ctx="${ctx}" data-total="${siteTotal}">
    <div class="sz-overview-head">
        <div>
            <h2>区域地图</h2>
            <p class="sz-overview-sub" id="overviewSummary">
                共 <strong>${siteTotal}</strong> 个样点 · 统计时间：<%= new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm").format(new java.util.Date()) %>
            </p>
        </div>
        <div class="sz-overview-actions">
            <a class="btn" href="${ctx}/admin/site/list">返回列表</a>
            <a class="btn btn-primary" href="${ctx}/admin/site/new">新建样点</a>
        </div>
    </div>

    <div id="overview-map"></div>
    <p class="sz-overview-hint">一个圆点就是一个样点，点开看它的资料，再跳到编辑页改坐标。浅色块是所属区域的边界，只作位置参照。</p>

    <%-- 样点以 data-* 输出；引号由 c:out 转义成实体，JS 读 attribute 时自动还原 --%>
    <c:forEach items="${sites}" var="s">
        <span class="sz-site-point" hidden
              data-id="${s.id}"
              data-name="<c:out value='${s.siteName}'/>"
              data-code="<c:out value='${s.siteCode}'/>"
              data-area="<c:out value='${s.areaName}'/>"
              data-lng="${s.lng}"
              data-lat="${s.lat}"
              data-elev="<c:out value='${s.elevation}'/>"
              data-habitat="<c:out value='${s.habitat}'/>"
              data-source="<c:out value='${s.locationSource}'/>"></span>
    </c:forEach>
</section>
<script src="${ctx}/static/js/site-overview.js?v=20261209a"></script>
