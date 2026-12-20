<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<link rel="stylesheet" href="${ctx}/static/css/area-editor.css?v=20261210w">
<link rel="stylesheet" href="${ctx}/static/css/m7-glance.css?v=20261211a">
<link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css">
<script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>

<%-- 版式与作业区地图页一致：顶部字段并排 → 地图整行 → 下方左右两卡 --%>
<section class="sz-site-editor area-editor-v2" id="site-form"
         data-ctx="${ctx}"
         data-mode="${mode}"
         data-site-id="${site.id}"
         data-site-area="${empty site.areaId ? presetAreaId : site.areaId}"
         data-site-lng="${site.lng}"
         data-site-lat="${site.lat}"
         data-site-source="${empty site.locationSource ? 'MAP_PICK' : site.locationSource}">

    <div class="area-top-fields">
        <label class="area-field">
            <span>样点名称 <b class="area-req">*</b></span>
            <input type="text" id="siteName" maxlength="100" value="<c:out value='${site.siteName}'/>"
                   placeholder="例如：松山样点一">
        </label>

        <label class="area-field">
            <span>所属区域 <b class="area-req">*</b></span>
            <select id="areaSelect">
                <option value="">请选择区域</option>
                <c:forEach items="${areas}" var="a">
                    <option value="${a.id}"><c:out value="${a.areaCode}"/> · <c:out value="${a.areaName}"/></option>
                </c:forEach>
            </select>
        </label>

        <label class="area-field">
            <span>取点方式</span>
            <select id="locationSource">
                <option value="MAP_PICK">地图取点</option>
                <option value="GPS">GPS 定位（自动获取）</option>
                <option value="MANUAL">手工录入</option>
                <option value="SIMULATED">模拟点</option>
            </select>
        </label>
    </div>

    <div id="map"></div>

    <div class="area-meta">
        <section class="area-meta-draw">
            <h3>取点</h3>
            <p class="site-tip">图上点一下落点，也可直接填经纬度。取点方式选「GPS 定位」会请求本机定位；设备不支持或权限被拒会自动退回地图取点。</p>

            <div class="coord-row area-coord-row">
                <label class="area-coord">
                    <span>经度 longitude</span>
                    <input type="number" id="lng" step="0.000001" min="-180" max="180"
                           inputmode="decimal" value="${site.lng}" placeholder="116.350000">
                </label>
                <label class="area-coord">
                    <span>纬度 latitude</span>
                    <input type="number" id="lat" step="0.000001" min="-90" max="90"
                           inputmode="decimal" value="${site.lat}" placeholder="40.550000">
                </label>
            </div>

            <div class="btn-row coord-row">
                <button class="btn" id="btnGps" type="button"
                        title="调用本机定位回填经纬度（需设备支持并允许定位权限）">获取当前位置</button>
                <button class="btn" id="btnLocate" type="button"
                        title="把输入框里的经纬度标到地图上">按坐标定位</button>
                <button class="btn" id="btnPickReset" type="button"
                        title="回到打开页面时的位置；新建就是清空">重置</button>
            </div>

            <div class="site-pick-stat" id="pickStat">还没有取点</div>
            <div class="site-err" id="formErr"></div>
        </section>

        <section class="area-meta-card">
            <div class="area-meta-head">
                <h3>
                    <c:choose>
                        <c:when test="${mode == 'edit'}"><c:out value="${site.siteName}"/></c:when>
                        <c:otherwise>新建样点</c:otherwise>
                    </c:choose>
                    · 样点资料
                </h3>
            </div>

            <label class="meta-field">
                <span>海拔（米，可空）</span>
                <input type="text" id="elevation" value="${site.elevation}" placeholder="例如：812.5">
            </label>
            <label class="meta-field">
                <span>生境</span>
                <input type="text" id="habitat" maxlength="100" value="<c:out value='${site.habitat}'/>"
                       placeholder="例如：针阔混交林下">
            </label>
            <label class="meta-field">
                <span>备注</span>
                <textarea id="remark" rows="3" maxlength="500" placeholder="记一下这个点的特别之处，可空"><c:out value="${site.remark}"/></textarea>
            </label>

            <c:if test="${mode == 'edit'}">
                <p class="meta-line"><span>所属编码</span><strong><code><c:out value="${site.siteCode}"/></code></strong></p>
                <p class="meta-line"><span>所属区域</span><strong><c:out value="${site.areaName}"/></strong></p>
                <p class="meta-line"><span>创建时间</span><strong><fmt:formatDate value="${site.createTime}" pattern="yyyy-MM-dd HH:mm" timeZone="Asia/Shanghai"/></strong></p>
            </c:if>

            <div class="btn-row area-save-row">
                <button type="button" class="btn btn-primary" id="btnSave">${mode == 'edit' ? '保存修改' : '创建样点'}</button>
                <a class="btn" href="${ctx}/admin/site/list">返回列表</a>
            </div>
        </section>
    </div>
</section>

<script src="${ctx}/static/js/site-form.js?v=20261214a"></script>
