<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:choose>
    <c:when test="${mode == 'edit'}"><c:set var="pageTitle" value="编辑区域"/></c:when>
    <c:when test="${mode == 'zone'}"><c:set var="pageTitle" value="新建分区"/></c:when>
    <c:otherwise><c:set var="pageTitle" value="新建区域"/></c:otherwise>
</c:choose>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <title>${pageTitle} · 地图绘制 · 森知平台</title>
    <link rel="stylesheet" href="${ctx}/static/css/app.css">
    <!--
      底图优先用 Leaflet + 高德瓦片（国内可直连，不需要 Key）。
      公司/学校网络把 CDN 拦掉时，area-map.js 会自动降级成内置画板，
      照样能画点、算面积、保存 —— 演示不依赖外网。
    -->
    <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css">
    <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
    <style>
        /* 本页专用样式，不动成员3 的 base.css */
        .map-wrap { display: flex; gap: 16px; align-items: flex-start; }
        .map-panel { width: 320px; flex: 0 0 320px; background: #fff; padding: 16px; border-radius: 8px;
                     box-shadow: 0 2px 10px rgba(0,0,0,.06); }
        .map-panel label { display: block; font-size: 13px; color: #4a5a63; margin: 12px 0 4px; }
        .map-panel input[type=text], .map-panel input[type=number], .map-panel select {
            width: 100%; padding: 8px 10px; border: 1px solid #cfd8e0; border-radius: 4px; font-size: 14px; }
        .map-panel .radios { display: flex; gap: 10px; font-size: 14px; }
        #map { flex: 1; height: 560px; background: #dfe8e4; border-radius: 8px; position: relative; overflow: hidden; }
        #drawCanvas { display: block; width: 100%; height: 100%; cursor: crosshair; }
        .btn { display: inline-block; padding: 8px 14px; border: 1px solid #cfd8e0; border-radius: 4px;
               background: #fff; color: #2f7d63; text-decoration: none; font-size: 14px; cursor: pointer; }
        .btn-primary { background: #2f7d63; border-color: #2f7d63; color: #fff; }
        .btn-primary:hover { background: #27654f; }
        .btn-row { display: flex; gap: 8px; margin-top: 16px; flex-wrap: wrap; }
        .muted { color: #7b8a93; font-size: 13px; }
        .stat { margin-top: 10px; padding: 8px 10px; background: #eef4f2; border-radius: 4px; font-size: 13px; color: #2f5d51; }
        .mode-tip { font-size: 12px; color: #8a97a3; margin-top: 6px; line-height: 1.5; }
    </style>
</head>
<body data-ctx="${ctx}" data-mode="${mode}"
      data-area-id="${area.id}"
      data-area-name="<c:out value='${area.areaName}'/>"
      data-area-org="${area.orgId}"
      data-area-project="${area.projectId}"
      data-area-type="${area.boundaryType}"
      data-area-geojson="<c:out value='${area.boundaryGeojson}'/>"
      data-area-lng="${area.centerLng}"
      data-area-lat="${area.centerLat}"
      data-area-radius="${area.radiusM}"
      data-area-version="${area.versionNo}"
      <%-- 分区模式：父区信息，用来画轮廓 + 提交 parentId --%>
      data-parent-id="${parent.id}"
      data-parent-code="<c:out value='${parent.areaCode}'/>"
      data-parent-name="<c:out value='${parent.areaName}'/>"
      data-parent-type="${parent.boundaryType}"
      data-parent-geojson="<c:out value='${parent.boundaryGeojson}'/>"
      data-parent-lng="${parent.centerLng}"
      data-parent-lat="${parent.centerLat}"
      data-parent-radius="${parent.radiusM}">
<header class="topbar">
    <strong>森知平台</strong>
    <span class="badge">作业区 · ${mode == 'edit' ? '编辑' : (mode == 'zone' ? '新建分区' : '新建')}</span>
    <span class="spacer"></span>
    <span class="user-name"><c:out value="${loginUser.realName}"/></span>
    <a href="${ctx}/logout" class="logout">退出系统</a>
</header>

<main class="container" style="max-width:1200px">
    <h1>${pageTitle} — 在地图上画边界</h1>
    <c:if test="${mode == 'edit'}">
        <p class="muted">
            正在编辑 <code><c:out value="${area.areaCode}"/></code>
            <c:out value="${area.areaName}"/>：当前第 <c:out value="${area.versionNo}"/> 版，
            保存后自动升为第 <c:out value="${area.versionNo + 1}"/> 版，旧边界仍留在版本表里。
        </p>
    </c:if>
    <c:if test="${mode == 'zone'}">
        <p class="muted">
            正在为 <code><c:out value="${parent.areaCode}"/></code>
            <c:out value="${parent.areaName}"/> 新建分区：
            地图上<span style="color:#c0392b">浅色区域是所属区域的范围</span>，分区必须画在它里面，
            服务端会用 ST_Contains 再校验一次。编码保存时自动生成（如 <code>${parent.areaCode}-Z3</code>）。
        </p>
    </c:if>

    <div class="map-wrap">
        <div class="map-panel">
            <label>区域名称 <span style="color:#c0392b">*</span></label>
            <input type="text" id="areaName" maxlength="100" placeholder="例如：松山北坡调查区">

            <c:choose>
                <c:when test="${mode == 'zone'}">
                    <%-- 分区只能继承父区归属，不做成可编辑下拉，避免"画完才报单位不一致" --%>
                    <label>所属单位 / 项目（继承所属区域）</label>
                    <div class="stat" style="margin-top:4px">
                        单位 <c:out value="${parent.orgId}"/>
                        <c:if test="${not empty parent.projectName}">
                            · <c:out value="${parent.projectName}"/>
                        </c:if>
                    </div>
                </c:when>
                <c:otherwise>
                    <label>所属单位 <span style="color:#c0392b">*</span></label>
                    <%-- sys_org 属成员1；这里先用约定值 1/2，等他的单位管理页合并后换成真实下拉 --%>
                    <select id="orgId">
                        <option value="1" <c:if test="${area.orgId == 1}">selected</c:if>>单位 1（甲单位）</option>
                        <option value="2" <c:if test="${area.orgId == 2}">selected</c:if>>单位 2（乙单位）</option>
                    </select>

                    <label>所属项目（可空）</label>
                    <select id="projectId">
                        <option value="">— 不关联项目 —</option>
                        <c:forEach items="${projects}" var="p">
                            <option value="${p.id}" <c:if test="${p.id == area.projectId}">selected</c:if>><c:out value="${p.projectName}"/></option>
                        </c:forEach>
                    </select>
                </c:otherwise>
            </c:choose>

            <label>边界类型 <span style="color:#c0392b">*</span></label>
            <div class="radios">
                <label style="margin:0"><input type="radio" name="boundaryType" value="POLYGON" checked> 多边形</label>
                <label style="margin:0"><input type="radio" name="boundaryType" value="RECTANGLE"> 矩形</label>
                <label style="margin:0"><input type="radio" name="boundaryType" value="CIRCLE"> 圆形</label>
            </div>

            <div class="stat" id="stat">尚未开始绘制</div>
            <div class="mode-tip" id="modeTip"></div>

            <div class="btn-row">
                <button class="btn" id="btnUndo" type="button">撤销上一个点</button>
                <button class="btn" id="btnClear" type="button">清空</button>
            </div>
            <div class="btn-row">
                <button class="btn btn-primary" id="btnSave" type="button">${mode == 'edit' ? '保存修改' : (mode == 'zone' ? '保存分区' : '保存区域')}</button>
                <a class="btn" href="${ctx}/area/list">返回列表</a>
            </div>
        </div>

        <div id="map"></div>
    </div>
</main>

<script src="${ctx}/static/js/area-map.js"></script>
</body>
</html>
