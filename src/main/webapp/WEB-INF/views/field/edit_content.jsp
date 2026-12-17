<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<fmt:setTimeZone value="Asia/Shanghai"/>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>

<link rel="stylesheet" href="${ctx}/static/css/field.css?v=m8frontend10">
<script src="${ctx}/static/js/field.js?v=20261217b" defer></script>
<!-- 地图增强层：Leaflet + 高德瓦片，与成员7 area/map_content.jsp 同一套依赖，无需 Key；
     Leaflet 未加载或初始化失败时，页面继续使用上面的 SVG 网格编辑器 -->
<link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css">
<script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
<script src="${ctx}/static/js/field-leaflet.js?v=20261217b" defer></script>
<!-- 项目 / 区域 / 样点三级联动：选项已由后端按权限过滤，这里只做按父级过滤 -->
<script src="${ctx}/static/js/field-options.js?v=20261217b" defer></script>

<div class="container m8-workbench-content sz-module-content sz-panel m8-draft" data-context="${ctx}" data-user="${loginUser.id}">
    <p id="feedback" role="status" aria-live="polite"></p>

    <fmt:formatDate var="startText" value="${task.startTime}" pattern="yyyy-MM-dd'T'HH:mm"/>
    <fmt:formatDate var="endText" value="${task.endTime}" pattern="yyyy-MM-dd'T'HH:mm"/>

    <form method="post" action="${ctx}/field/task/save">
        <input type="hidden" name="csrf" value="${csrf}">
        <input type="hidden" name="id" value="${task.id}" >

        <div class="m8-draft-toolbar" role="group" aria-label="草稿编辑步骤">
            <button type="button" data-draft-tab="draftBasics" aria-controls="draftBasics" aria-pressed="true">基本信息</button>
            <button type="button" data-draft-tab="planEditor" aria-controls="planEditor" aria-pressed="false">绘制范围</button>
            <button type="submit" class="m8-save-draft">保存草稿</button>
        </div>

        <div id="draftBasics" class="m8-draft-fields">
            <label>任务名称<input type="text" name="name" value="<c:out value="${task.name}"/>" required maxlength="120"></label>
            <label>项目名称
                <select name="projectId" required>
                    <option value="">请选择项目</option>
                    <c:forEach items="${projectOptions}" var="p">
                        <option value="${p.id}" ${task.projectId == p.id ? 'selected' : ''}><c:out value="${p.name}"/></option>
                    </c:forEach>
                </select>
            </label>
            <label>区域 / 分区名称
                <select name="workAreaId" required>
                    <option value="">请先选择项目</option>
                    <c:forEach items="${areaOptions}" var="a">
                        <option value="${a.id}" data-project="${a.projectId}"
                            ${task.workAreaId == a.id ? 'selected' : ''}><c:out value="${a.name}"/><c:if test="${a.nodeType == 'ZONE'}">（分区）</c:if></option>
                    </c:forEach>
                </select>
            </label>
            <label>样点名称
                <select name="surveySiteId">
                    <option value="">不关联样点</option>
                    <c:forEach items="${siteOptions}" var="s">
                        <option value="${s.id}" data-area-id="${s.areaId}"
                            ${task.surveySiteId == s.id ? 'selected' : ''}><c:out value="${s.name}"/></option>
                    </c:forEach>
                </select>
            </label>

            <label>目标物种（空=待鉴定）
                <select name="speciesId">
                    <option value="">待鉴定</option>
                    <c:forEach items="${speciesOptions}" var="s">
                        <option value="${s.id}" ${task.speciesId == s.id ? 'selected' : ''}><c:out value="${s.name}"/></option>
                    </c:forEach>
                </select>
            </label>

            <label>执行方式
                <select name="execType">
                    <c:forEach items="${execTypes}" var="e">
                        <option value="${e.key}" ${task.execType == e.key ? 'selected' : ''}><c:out value="${e.value}"/></option>
                    </c:forEach>
                </select>
            </label>

            <label>优先级
                <select name="priority">
                    <c:forEach items="${priorities}" var="e">
                        <option value="${e.key}" ${task.priority == e.key ? 'selected' : ''}><c:out value="${e.value}"/></option>
                    </c:forEach>
                </select>
            </label>

            <label>开始时间<input type="datetime-local" name="startTime" value="${startText}" required></label>
            <label>结束时间<input type="datetime-local" name="endTime" value="${endText}" required></label>

            <label>调查目标<textarea name="objective" required maxlength="1000"><c:out value="${task.objective}"/></textarea></label>
            <label>材料要求<textarea name="requirements" required maxlength="2000"><c:out value="${task.requirements}"/></textarea></label>

            <label>最大允许定位误差（米）<input type="number" name="maxAccuracy" value="${empty task.maxAccuracy ? 50 : task.maxAccuracy}" min="1" max="300" required></label>
            <label>任务最少音频数<input type="number" name="minAudio" value="${empty task.minAudio ? 0 : task.minAudio}" min="0" max="20" required></label>
        </div>

        <section id="planEditor" aria-label="绘制任务范围" hidden>
            <div class="m8-range-layout">

                <div class="m8-range-map">
                    <!--这里的网格是写死在JSP里面的，而任务空间视图网格是JS画的-->
                    <svg id="boundaryEditor" viewBox="0 0 800 450" role="img" aria-label="任务多边形编辑器">
                        <defs>
                            <!--定义一个90×46.25的重复网格单元-->
                            <pattern id="m8BoundaryGrid"
                                     width="90"
                                     height="46.25"
                                     patternUnits="userSpaceOnUse"
                                     x="40"
                                     y="40">
                                <path d="M90 0H0V46.25" fill="none"/>
                            </pattern>
                        </defs>
						
						<!-- 可绘制区域 -->
						<!-- 这里规定了绘制区的左边界、宽度、下边界、高度 -->
						<!-- 隐性耦合点：JS里面project和position里面的70/720/410/370必须和JSP里那个rect保持一致 -->
                        <rect class="m8-drawing-grid"
                              x="40"
                              y="40"
                              width="720"
                              height="370"
                              fill="url(#m8BoundaryGrid)"/>

                        <text x="40" y="27">北 ↑ · WGS84 经纬度</text>
                        <!-- 左右两侧显示当前视野的精度范围，由JS实时写入 -->
                        <text id="editorWest" x="40" y="438"></text>
                        <text id="editorEast" x="760" y="438" text-anchor="end"></text>
						<!-- 参考范围图层，也就是画的作业区/分区的范围 -->
                        <g id="draftAreaOutline" aria-hidden="true"></g>
                        <!-- 在新建草稿时，用户手绘的图层 -->
                        <g id="boundaryShape"></g>
                    </svg>

                    <!-- Leaflet 地图容器：加载成功后由 field-leaflet.js 显示，SVG 自动隐藏 -->
                    <div id="boundaryEditorLeaflet"
                         style="height:450px;border-radius:8px;overflow:hidden"
                         hidden></div>

                    <p id="draftAreaMessage" role="status"></p>
                    <p>点击添加顶点，拖动顶点调整。至少三个顶点，系统自动闭合。</p>
                    <p id="editorMessage" role="status">无范围时采用北京周边参考视图，不代表真实授权边界。</p>
                </div>

                <div class="m8-range-coordinates">
                    <h2>范围坐标</h2>
					
					<!-- 是在field.js中默认纬度计算出来的视觉中心 -->
					<!-- 修改边界数据后，输入框就会被立刻重新计算并覆盖 -->
                    <label>视图中心经度<input id="editorLon" type="number" step="any" value="116.31"></label>
                    <label>视图中心纬度<input id="editorLat" type="number" step="any" value="40.01"></label>
                    <!-- 把手绘结果全量写进textarea的value -->
                    <!-- field.json用属性选择器定位boundaryJson -->
                    <label>执行边界<textarea name="boundaryJson"
                        placeholder="[[116.3,40.0],[116.31,40.0],[116.31,40.01],[116.3,40.0]]"><c:out value="${task.boundaryJson}"/></textarea></label>

                    <div class="m8-range-toolbar">
                        <button type="button" id="centerEditor">定位视图中心</button>
                        <button type="button" id="undoVertex">撤销最后顶点</button>
                        <button type="button" id="clearBoundary">重画范围</button>
                    </div>
                </div>

            </div>
        </section>
    </form>
</div>
