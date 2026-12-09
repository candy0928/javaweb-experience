<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<link rel="stylesheet" href="${ctx}/static/css/area-editor.css?v=20261209g">
<link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css">
<script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>

<section class="sz-area-overview" id="area-overview-context"
         data-ctx="${ctx}" data-total="${areaTotal}">
    <div class="sz-overview-head">
        <div>
            <h2>区域地图</h2>
            <p class="sz-overview-sub" id="overviewSummary">
                共 <strong>${areaTotal}</strong> 个作业区 / 分区 · 统计时间：<%= new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm").format(new java.util.Date()) %>
            </p>
        </div>
        <div class="sz-overview-actions">
            <a class="btn" href="${ctx}/area/list">返回列表</a>
            <a class="btn btn-primary" href="${ctx}/area/map">新建区域</a>
        </div>
    </div>

    <div id="overview-map"></div>
    <p class="sz-overview-hint">点图形可以看这个区域的资料，再跳到编辑页重画边界。分区用浅色虚线表示，画在所属区域里面。</p>

    <%-- 数据以 data-* 输出，避免在 JSP 里手拼 JSON；c:out 会把引号转义成实体，JS 读 attribute 时自动还原 --%>
    <c:forEach items="${areas}" var="a">
        <span class="sz-area-shape" hidden
              data-id="${a.id}"
              data-name="<c:out value='${a.areaName}'/>"
              data-code="<c:out value='${a.areaCode}'/>"
              data-type="${a.boundaryType}"
              data-zone="${not empty a.parentId}"
              data-geojson="<c:out value='${a.boundaryGeojson}'/>"
              data-lng="${a.centerLng}"
              data-lat="${a.centerLat}"
              data-radius="${a.radiusM}"
              data-size="<c:out value='${a.areaSizeText}'/>"
              data-project="<c:out value='${a.projectName}'/>"
              data-status="${a.status}"></span>
    </c:forEach>
</section>
<script src="${ctx}/static/js/area-overview.js?v=20261209e"></script>
