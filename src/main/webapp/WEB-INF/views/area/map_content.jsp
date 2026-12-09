<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:choose>
    <c:when test="${mode == 'edit'}"><c:set var="pageTitle" value="编辑区域"/></c:when>
    <c:when test="${mode == 'zone'}"><c:set var="pageTitle" value="新建分区"/></c:when>
    <c:otherwise><c:set var="pageTitle" value="新建区域"/></c:otherwise>
</c:choose>

<link rel="stylesheet" href="${ctx}/static/css/area-editor.css?v=20261209a">
<link rel="stylesheet" href="${ctx}/static/css/m7-glance.css?v=20261209a">
<link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css">
<script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
<div id="area-editor-context" class="sz-area-editor area-editor-v2"  data-ctx="${ctx}" data-mode="${mode}"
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

    <%-- 第一行：名称 / 单位 / 项目三个字段并排站顶部，原来左上角的「新建区域」标题已去掉 --%>
    <div class="area-top-fields">
        <label class="area-field">
            <span>区域名称 <b class="area-req">*</b></span>
            <input type="text" id="areaName" maxlength="100" placeholder="例如：松山北坡调查区">
        </label>

        <c:choose>
            <c:when test="${mode == 'zone'}">
                <%-- 分区只能继承父区归属，不做成可编辑下拉，避免"画完才报单位不一致" --%>
                <div class="area-field">
                    <span>所属单位（继承）</span>
                    <div class="area-static">单位 <c:out value="${parent.orgId}"/></div>
                </div>
                <div class="area-field">
                    <span>所属项目（继承）</span>
                    <div class="area-static">
                        <c:choose>
                            <c:when test="${not empty parent.projectName}"><c:out value="${parent.projectName}"/></c:when>
                            <c:otherwise>不关联项目</c:otherwise>
                        </c:choose>
                    </div>
                </div>
            </c:when>
            <c:otherwise>
                <div class="area-field">
                    <span>所属单位 <b class="area-req">*</b></span>
                    <%--
                      单位下拉由后端按数据范围下发（orgOptions）：
                        单位管理者只会拿到本单位一条 → 渲染成只读，避免"能选、选了又被服务端拒"；
                        超管/系统管理员拿到全部启用单位 → 正常下拉。
                      服务端仍会用 requireSubmitOrg / requireSameOrg 再判一次，前端只负责不误导。
                    --%>
                    <c:choose>
                        <c:when test="${empty orgOptions[1]}">
                            <div class="area-static">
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
                </div>

                <label class="area-field">
                    <span>所属项目（可空）</span>
                    <select id="projectId">
                        <option value="">— 不关联项目 —</option>
                        <c:forEach items="${projects}" var="p">
                            <option value="${p.id}" <c:if test="${p.id == area.projectId}">selected</c:if>><c:out value="${p.projectName}"/></option>
                        </c:forEach>
                    </select>
                </label>
            </c:otherwise>
        </c:choose>
    </div>

    <%-- 第二行：地图铺满一整行 --%>
    <div id="map"></div>

    <%-- 第三行：左「边界绘制」，右「作业区资料」，文字口径对齐组长给的示例 --%>
    <div class="area-meta">
        <section class="area-meta-draw">
            <h3>边界绘制</h3>

            <span class="area-field-label">边界类型 <b class="area-req">*</b></span>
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
            <div class="coord-row area-coord-row">
                <label class="area-coord">
                    <span>经度 longitude</span>
                    <input type="number" id="centerLng" step="0.000001" min="-180" max="180"
                           inputmode="decimal" placeholder="115.494000">
                </label>
                <label class="area-coord">
                    <span>纬度 latitude</span>
                    <input type="number" id="centerLat" step="0.000001" min="-90" max="90"
                           inputmode="decimal" placeholder="40.517000">
                </label>
            </div>
            <div class="btn-row coord-row">
                <button class="btn" id="btnCenterApply" type="button"
                        title="按输入的中心点定位；已画出图形时会整体平移过去">按坐标定位</button>
                <button class="btn" id="btnCenterReset" type="button"
                        title="放弃输入框里的改动，恢复成当前图形实际的中心">重置</button>
            </div>

            <%-- 三个绘制操作按钮从右侧资料卡移到绘图区下方，贴着它所属的操作 --%>
            <div class="btn-row area-draw-actions">
                <button class="btn" id="btnUndo" type="button">撤销上一个点</button>
                <button class="btn" id="btnClear" type="button" title="清空当前图形，从空白开始重新画边界">重画边界</button>
                <button class="btn" id="btnCopyRange" type="button" title="把当前边界的经纬度范围复制到剪贴板，可直接发给画任务范围的人">复制经纬度范围</button>
            </div>
        </section>

        <section class="area-meta-card">
            <div class="area-meta-head">
                <h3>
                    <c:choose>
                        <c:when test="${mode == 'edit'}"><c:out value="${area.areaName}"/></c:when>
                        <c:otherwise>${pageTitle}</c:otherwise>
                    </c:choose>
                    · 作业区资料
                </h3>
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

            <%-- 原绘图区那几行灰底小字搬到这里，用资料行的形式呈现，左边写"是什么"、右边写"现在是多少" --%>
            <p class="meta-line"><span>取点 / 面积</span><strong id="stat">尚未开始绘制</strong></p>
            <%-- 经纬度范围：让用户（和其他模块的成员）能直接读到"这块地到底在哪"，不用去猜 --%>
            <p class="meta-line"><span>当前边界</span><strong class="meta-num" id="rangeStat">经纬度范围 暂无</strong></p>
            <p class="meta-line"><span>光标位置</span><strong class="meta-num" id="coordTip">暂无（把鼠标移到地图上读取）</strong></p>
            <p class="meta-line meta-line-long"><span>数字回填</span><strong id="centerTip">地图上点或拖顶点，数字会自动回填</strong></p>
            <p class="meta-line meta-line-long"><span>操作说明</span><strong id="modeTip"></strong></p>

            <span class="meta-section-label">基本资料</span>
            <p class="meta-line"><span>坐标系 / 位置来源</span><strong>WGS84 / 地图点击或手工输入</strong></p>
            <p class="meta-line">
                <span>边界 / 版本</span>
                <strong>
                    <c:choose>
                        <c:when test="${mode == 'edit'}">第 <c:out value="${area.versionNo}"/> 版</c:when>
                        <c:otherwise>保存后生成</c:otherwise>
                    </c:choose>
                </strong>
            </p>
            <c:if test="${mode == 'edit'}">
                <p class="meta-line"><span>所属编码</span><strong><code><c:out value="${area.areaCode}"/></code></strong></p>
                <p class="meta-line"><span>创建时间</span><strong><fmt:formatDate value="${area.createTime}" pattern="yyyy-MM-dd HH:mm" timeZone="Asia/Shanghai"/></strong></p>
            </c:if>
            <c:if test="${mode == 'zone'}">
                <p class="meta-line"><span>所属区域</span><strong><c:out value="${parent.areaName}"/></strong></p>
            </c:if>

            <div class="btn-row area-save-row">
                <button class="btn btn-primary" id="btnSave" type="button">${mode == 'edit' ? '保存修改' : (mode == 'zone' ? '保存分区' : '保存区域')}</button>
                <a class="btn" href="${ctx}/area/list">返回列表</a>
            </div>
        </section>
    </div>
</div>
<script src="${ctx}/static/js/area-map.js?v=20261209b"></script>
