<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:choose>
    <c:when test="${mode == 'edit'}"><c:set var="pageTitle" value="编辑区域"/></c:when>
    <c:when test="${mode == 'zone'}"><c:set var="pageTitle" value="新建分区"/></c:when>
    <c:otherwise><c:set var="pageTitle" value="新建区域"/></c:otherwise>
</c:choose>

<link rel="stylesheet" href="${ctx}/static/css/area-editor.css?v=20261208c">
<link rel="stylesheet" href="${ctx}/static/css/m7-glance.css?v=20261208f">
<link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css">
<script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
<div id="area-editor-context" class="sz-area-editor"  data-ctx="${ctx}" data-mode="${mode}"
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
    <div class="sz-area-title">
        <h2>${pageTitle}</h2>
        <c:if test="${mode == 'edit'}">
            <details class="sz-tip">
                <summary aria-label="版本说明">i</summary>
                <div class="sz-tip-body">
                    <p>保存后版本号自动加一，旧边界仍留在版本表里，可回溯。</p>
                </div>
            </details>
        </c:if>
        <c:if test="${mode == 'zone'}">
            <details class="sz-tip">
                <summary aria-label="分区规则说明">i</summary>
                <div class="sz-tip-body">
                    <p>地图上浅色区域是所属区域的范围，分区必须画在它里面，服务端会再校验一次。</p>
                    <p>编码保存时自动生成，如 <code><c:out value="${parent.areaCode}"/>-Z3</code>。</p>
                </div>
            </details>
        </c:if>
    </div>

    <c:if test="${mode == 'edit'}">
        <p class="sz-area-context"><code><c:out value="${area.areaCode}"/></code> <c:out value="${area.areaName}"/> · 第 <c:out value="${area.versionNo}"/> 版</p>
        <p class="sz-area-context">
            经度 <c:out value="${area.lngRangeText}"/> · 纬度 <c:out value="${area.latRangeText}"/>
            · 面积 <c:out value="${area.areaSizeText}"/>
            · 创建于 <fmt:formatDate value="${area.createTime}" pattern="yyyy-MM-dd HH:mm" timeZone="Asia/Shanghai"/>
        </p>
    </c:if>
    <c:if test="${mode == 'zone'}">
        <p class="sz-area-context">所属 <code><c:out value="${parent.areaCode}"/></code> <c:out value="${parent.areaName}"/></p>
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
                    <%--
                      单位下拉由后端按数据范围下发（orgOptions）：
                        单位管理者只会拿到本单位一条 → 渲染成只读，避免"能选、选了又被服务端拒"；
                        超管/系统管理员拿到全部启用单位 → 正常下拉。
                      服务端仍会用 requireSubmitOrg / requireSameOrg 再判一次，前端只负责不误导。
                    --%>
                    <c:choose>
                        <c:when test="${empty orgOptions[1]}">
                            <div class="stat" style="margin-top:4px">
                                <c:choose>
                                    <c:when test="${not empty orgOptions[0]}"><c:out value="${orgOptions[0].orgName}"/></c:when>
                                    <c:otherwise>未分配单位</c:otherwise>
                                </c:choose>
                            </div>
                            <input type="hidden" id="orgId" value="${orgOptions[0].id}"/>
                        </c:when>
                        <c:otherwise>
                            <select id="orgId">
                                <c:forEach items="${orgOptions}" var="o">
                                    <option value="${o.id}" <c:if test="${o.id == area.orgId}">selected</c:if>><c:out value="${o.orgName}"/></option>
                                </c:forEach>
                            </select>
                        </c:otherwise>
                    </c:choose>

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

            <%--
              中心经纬度输入框：任务书 7(2) 要求"桌面端和移动端都支持手工输入经纬度"。
              之前的页面只能在地图上点，坐标偏几十米就只能重画；这里支持手输 6 位小数，
              改数字地图跟着走，地图上画/拖之后数字也回填（双向同步）。
              注意：手输的是"中心点"，圆形=圆心；多边形/矩形=整体平移，形状不变。
            --%>
            <label>中心经度 / 纬度（WGS84，可手工输入）</label>
            <div class="coord-row">
                <input type="number" id="centerLng" step="0.000001" min="-180" max="180"
                       inputmode="decimal" placeholder="经度 115.494000">
                <input type="number" id="centerLat" step="0.000001" min="-90" max="90"
                       inputmode="decimal" placeholder="纬度 40.517000">
            </div>
            <div class="btn-row coord-row">
                <button class="btn" id="btnCenterApply" type="button"
                        title="按输入的中心点定位；已画出图形时会整体平移过去">按坐标定位</button>
                <button class="btn" id="btnCenterReset" type="button"
                        title="放弃输入框里的改动，恢复成当前图形实际的中心">重置</button>
            </div>
            <div class="mode-tip" id="centerTip">地图上点或拖顶点，数字会自动回填</div>

            <div class="stat" id="stat">尚未开始绘制</div>
            <%-- 经纬度范围：让用户（和其他模块的成员）能直接读到"这块地到底在哪"，不用去猜 --%>
            <div class="stat stat-coord" id="rangeStat">经纬度范围 暂无</div>
            <div class="mode-tip" id="coordTip">光标位置：把鼠标移到地图上即可读取经纬度</div>
            <div class="mode-tip" id="modeTip"></div>

            <div class="btn-row">
                <button class="btn" id="btnUndo" type="button">撤销上一个点</button>
                <button class="btn" id="btnClear" type="button">清空</button>
                <button class="btn" id="btnCopyRange" type="button" title="把当前边界的经纬度范围复制到剪贴板，可直接发给画任务范围的人">复制经纬度范围</button>
            </div>
            <div class="btn-row">
                <button class="btn btn-primary" id="btnSave" type="button">${mode == 'edit' ? '保存修改' : (mode == 'zone' ? '保存分区' : '保存区域')}</button>
                <a class="btn" href="${ctx}/area/list">返回列表</a>
            </div>
        </div>

        <div id="map"></div>
    </div>
</div>
<script src="${ctx}/static/js/area-map.js?v=20261208c"></script>