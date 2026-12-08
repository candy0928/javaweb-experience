<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<link rel="stylesheet" href="${ctx}/static/css/m7-glance.css?v=20261208f">
<link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css">
<script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
<style>
    .sz-site-editor .map-wrap { display: flex; gap: 16px; align-items: flex-start; }
    .sz-site-editor .map-panel { width: 360px; flex: 0 0 360px; background: #fff; padding: 16px;
                                 border: 1px solid var(--color-border); border-radius: 8px; }
    .sz-site-editor .map-panel label { display: block; font-size: 13px; color: #102d27; margin: 12px 0 4px; }
    .sz-site-editor .map-panel input, .sz-site-editor .map-panel select, .sz-site-editor .map-panel textarea {
        width: 100%; padding: 8px 10px; border: 1px solid #cfd8e0; border-radius: 8px; font-size: 14px; box-sizing: border-box; }
    .sz-site-editor #map { flex: 1; height: 560px; background: #eef2f1; border: 1px solid var(--color-border); border-radius: 8px; }
    .sz-site-editor .btn { display: inline-block; padding: 8px 14px; border: 1px solid #cfe4de; border-radius: 8px;
                           background: #fff; color: #102d27; text-decoration: none; font-size: 14px; cursor: pointer; }
    .sz-site-editor .btn:hover { background: #e8f5f1; border-color: #5fb3a1; }
    .sz-site-editor .btn-primary { background: #5fb3a1; border-color: #5fb3a1; color: #fff; }
    .sz-site-editor .btn-primary:hover { background: #53a493; border-color: #53a493; color: #fff; }
    .sz-site-editor .btn-row { display: flex; gap: 8px; margin-top: 16px; flex-wrap: wrap; }
    .sz-site-editor .stat { margin-top: 10px; padding: 8px 10px; background: #e8f5f1; border-radius: 8px; font-size: 13px; color: #102d27; }
    .sz-site-editor .err { margin-top: 10px; padding: 8px 10px; background: #fdecec; color: #a33; border-radius: 8px; font-size: 13px; display: none; }
    @media (max-width: 900px) { .sz-site-editor .map-wrap { flex-direction: column; }
        .sz-site-editor .map-panel { width: 100%; flex: auto; } .sz-site-editor #map { width: 100%; height: 420px; } }
</style>

<section class="sz-site-editor" id="site-form"
         data-ctx="${ctx}"
         data-mode="${mode}"
         data-site-id="${site.id}"
         data-site-area="${empty site.areaId ? presetAreaId : site.areaId}"
         data-site-lng="${site.lng}"
         data-site-lat="${site.lat}"
         data-site-source="${empty site.locationSource ? 'MAP_PICK' : site.locationSource}">
    <p class="sz-site-back"><a href="${ctx}/admin/site/list">返回样点列表</a></p>
    <div class="map-wrap">
        <div class="map-panel">
            <label>
                <span class="sz-heading-title" style="display:inline-flex;align-items:center;gap:4px">
                    所属区域
                    <details class="sz-tip">
                        <summary aria-label="区域规则说明">i</summary>
                        <div class="sz-tip-body">
                            <p>样点只能挂在「区域」下；换区域后地图会画出它的轮廓。</p>
                        </div>
                    </details>
                </span>
            </label>
            <select id="areaSelect">
                <option value="">请选择区域</option>
                <c:forEach items="${areas}" var="a">
                    <option value="${a.id}"><c:out value="${a.areaCode}"/> · <c:out value="${a.areaName}"/></option>
                </c:forEach>
            </select>

            <label>样点名称</label>
            <input type="text" id="siteName" maxlength="100" value="<c:out value='${site.siteName}'/>"
                   placeholder="例如 松山样点一">

            <label>经度 / 纬度（WGS84）</label>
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
</section>

<script src="${ctx}/static/js/site-form.js?v=20261208g"></script>
