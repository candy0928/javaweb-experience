<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="pageTitle" value="${mode == 'edit' ? '编辑样点' : '新建样点'}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>${pageTitle} · 森知平台</title>
    <link rel="stylesheet" href="${ctx}/static/css/app.css">
    <!-- 底图：Leaflet + 高德瓦片（国内直连、无需 Key）；网络不通时地图区会给提示，坐标仍可手工填 -->
    <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css">
    <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
    <style>
        .map-wrap { display: flex; gap: 16px; align-items: flex-start; }
        .map-panel { width: 360px; flex: 0 0 360px; background: #fff; padding: 16px; border-radius: 8px;
                     box-shadow: 0 2px 10px rgba(0,0,0,.06); }
        .map-panel label { display: block; font-size: 13px; color: #4a5a63; margin: 12px 0 4px; }
        .map-panel input, .map-panel select, .map-panel textarea {
            width: 100%; padding: 8px 10px; border: 1px solid #cfd8e0; border-radius: 4px; font-size: 14px; box-sizing: border-box; }
        #map { flex: 1; height: 560px; background: #dfe8e4; border-radius: 8px; }
        .btn { display: inline-block; padding: 8px 14px; border: 1px solid #cfd8e0; border-radius: 4px;
               background: #fff; color: #2f7d63; text-decoration: none; font-size: 14px; cursor: pointer; }
        .btn-primary { background: #2f7d63; border-color: #2f7d63; color: #fff; }
        .btn-row { display: flex; gap: 8px; margin-top: 16px; flex-wrap: wrap; }
        .muted { color: #7b8a93; font-size: 12px; line-height: 1.6; }
        .stat { margin-top: 10px; padding: 8px 10px; background: #eef4f2; border-radius: 4px; font-size: 13px; color: #2f5d51; }
        .err { margin-top: 10px; padding: 8px 10px; background: #fdecec; color: #a33; border-radius: 4px; font-size: 13px; display: none; }
    </style>
</head>
<body data-ctx="${ctx}" data-mode="${mode}"
      data-site-id="${site.id}"
      data-site-area="${empty site.areaId ? presetAreaId : site.areaId}"
      data-site-lng="${site.lng}"
      data-site-lat="${site.lat}"
      data-site-source="${empty site.locationSource ? 'MAP_PICK' : site.locationSource}">
<header class="topbar">
    <strong>森知平台</strong>
    <span class="badge">样点 · ${mode == 'edit' ? '编辑' : '新建'}</span>
    <span class="spacer"></span>
    <span class="user-name"><c:out value="${loginUser.realName}"/></span>
    <a href="${ctx}/admin/site/list" class="logout">返回列表</a>
</header>

<main class="page-body" style="padding:16px; max-width:none;">
    <div class="map-wrap">
        <div class="map-panel">
            <label>所属作业区</label>
            <select id="areaSelect">
                <option value="">请选择区域</option>
                <c:forEach items="${areas}" var="a">
                    <option value="${a.id}"><c:out value="${a.areaCode}"/> · <c:out value="${a.areaName}"/></option>
                </c:forEach>
            </select>
            <p class="muted">样点只能挂在「区域」下；换区域后地图会画出它的轮廓。</p>

            <label>样点名称</label>
            <input type="text" id="siteName" maxlength="100" value="<c:out value='${site.siteName}'/>"
                   placeholder="例如 松山样点一">

            <label>经度 / 纬度（WGS84，点击地图自动填）</label>
            <input type="text" id="lng" value="${site.lng}" placeholder="116.350000">
            <input type="text" id="lat" value="${site.lat}" placeholder="40.550000" style="margin-top:6px;">

            <label>取点方式</label>
            <select id="locationSource">
                <option value="MAP_PICK">地图取点</option>
                <option value="GPS">GPS 上报</option>
                <option value="MANUAL">手工录入</option>
                <option value="SIMULATED">模拟点</option>
            </select>

            <label>海拔（米，可空）</label>
            <input type="text" id="elevation" value="${site.elevation}" placeholder="例如 812.5">

            <label>生境</label>
            <input type="text" id="habitat" maxlength="100" value="<c:out value='${site.habitat}'/>"
                   placeholder="例如 针阔混交林下">

            <label>备注</label>
            <textarea id="remark" rows="3" maxlength="500"><c:out value="${site.remark}"/></textarea>

            <div class="btn-row">
                <button type="button" class="btn btn-primary" id="btnSave">${mode == 'edit' ? '保存修改' : '创建样点'}</button>
                <a class="btn" href="${ctx}/admin/site/list">取消</a>
            </div>
            <div class="stat" id="pickStat">还没有取点</div>
            <div class="err" id="formErr"></div>
        </div>
        <div id="map"></div>
    </div>
</main>

<script src="${ctx}/static/js/site-form.js"></script>
</body>
</html>
