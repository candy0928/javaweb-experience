<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<fmt:setTimeZone value="Asia/Shanghai"/>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<link rel="stylesheet" href="${ctx}/static/css/field.css?v=m8frontend21">
<script src="${ctx}/static/js/field.js?v=m8frontend12" defer></script>
<!-- 地图增强层：Leaflet + 高德瓦片，与成员7 area/map_content.jsp 同一套依赖，无需 Key；
     Leaflet 未加载或初始化失败时，页面继续使用下面的 SVG 空间视图 -->
<link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css">
<script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
<script src="${ctx}/static/js/field-leaflet.js?v=20261217" defer></script>

<div class="container m8-workbench-content" data-context="${ctx}" data-user="${loginUser.id}">
    <!-- id是唯一标识,JS靠这个id找到它 -->
    <!-- role=status：告诉读屏软件这是状态提示 -->
    <!-- sria-live="polite"：内容变化时，读屏软件会朗读，但不打断当前操作 -->
    <p id="feedback" role="status" aria-live="polite"></p>

    <div class="m8-detail-nav" role="group" aria-label="任务详情栏目" hidden>
        <button type="button" data-detail-tab="basic" aria-controls="task-basic" aria-pressed="true">基本信息</button>
        <button type="button" data-detail-tab="actions" aria-controls="task-actions" aria-pressed="false">任务操作</button>
        <button type="button" data-detail-tab="points" aria-controls="task-points" aria-pressed="false">计划点位</button>
        <button type="button" data-detail-tab="lines" aria-controls="task-lines" aria-pressed="false">计划样线</button>
        <button type="button" data-detail-tab="checks" aria-controls="task-checks" aria-pressed="false">现场定位</button>
        <button type="button" data-detail-tab="observations" aria-controls="task-observations" aria-pressed="false">观察成果</button>
        <c:if test="${task.execType == 'UAV'}">
            <button type="button" data-detail-tab="flights" aria-controls="task-flights" aria-pressed="false">架次信息</button>
        </c:if>
        <button type="button" data-detail-tab="media" aria-controls="task-media" aria-pressed="false">媒体样本</button>
        <button type="button" data-detail-tab="acceptances" aria-controls="task-acceptances" aria-pressed="false">验收历史</button>
    </div>

    <div id="task-basic" data-detail-panel="basic">
        <section class="m8-task-summary" aria-label="任务基本信息">
            <h2><c:out value="${task.name}"/></h2>
            <c:if test="${empty task.orgId and canEditPlan}">
                <p class="hint">这条旧草稿缺少单位归属，请点击“编辑草稿”核对区域后重新保存，系统会自动恢复归属及操作按钮。</p>
            </c:if>
            <div class="m8-task-summary-grid">
                <p><strong>任务状态</strong><span><c:out value="${task.statusLabel}"/></span></p>
                <p><strong>计划版本</strong><span>v<c:out value="${task.planVersion}"/></span></p>
                <p><strong>区域 ID</strong><span><c:out value="${task.workAreaId}"/></span></p>
                <p><strong>执行人 ID</strong><span><c:out value="${empty task.executorId ? '未分派' : task.executorId}"/></span></p>
                <p><strong>调查目标</strong><span><c:out value="${task.objective}"/></span></p>
                <p><strong>材料要求</strong><span><c:out value="${task.requirements}"/></span></p>
            </div>
            <p class="m8-summary-actions"><a href="${ctx}/field/task/export?id=${task.id}">导出任务成果 CSV</a><c:if test="${canCollect}">　<a href="${ctx}/field/observation/edit?taskId=${task.id}">采集观察</a></c:if><c:if test="${canEditPlan}">　<a href="${ctx}/field/task/edit?id=${task.id}">编辑草稿</a></c:if></p>
            <c:if test="${not empty task.revisionOf}">
                <p>这是 <a href="${ctx}/field/task?id=${task.revisionOf}">原任务 #${task.revisionOf}</a> 的独立修订任务。</p>
            </c:if>
        </section>
        <c:if test="${not empty task.revisionOf}">
            <p>这是 <a href="${ctx}/field/task?id=${task.revisionOf}">原任务 #${task.revisionOf}</a> 的独立修订任务。</p>
        </c:if>
    </div>

    <section class="m8-detail-map" data-detail-map data-map-task="${task.id}" aria-label="任务空间地图">
        <div class="m8-map-controls">
            <button class="m8-detail-button" type="button" data-zoom="1.25">放大</button>
            <button class="m8-detail-button" type="button" data-zoom="0.8">缩小</button>
            <button class="m8-detail-button" type="button" id="mapReset">重置</button>
        </div>
        <!-- viewBox固定800×450：缩放靠改viewBox，不改宽高 -->
        <svg id="fieldMap" viewBox="0 0 800 450" role="img" aria-label="含经纬度网格的任务空间地图"></svg>
        <!-- Leaflet 地图容器：加载成功后由 field-leaflet.js 显示，SVG 自动隐藏 -->
        <div id="fieldMapLeaflet"
             style="height:400px;border-radius:8px;overflow:hidden"
             hidden></div>
        <!-- 状态栏：加载中、点击某个点时显示的经纬度、错误信息都写在这里 -->
        <p id="mapInfo" role="status">正在加载地图…</p>
    </section>

    <div id="task-actions" data-detail-panel="actions" class="${task.status == 'UNASSIGNED' ? 'm8-task-actions-unassigned' : ''}">
        <c:set var="hasTaskAction" value="${(task.status == 'COMPLETED' and canManage) or (task.status == 'DRAFT' and canManage) or (task.status == 'UNASSIGNED' and canManage) or ((task.status == 'PUBLISHED' or task.status == 'STARTED') and (canManage or canExecute)) or ((task.status == 'EXECUTING' or task.status == 'CORRECTING') and canExecute) or (task.status == 'SUBMITTED' and canManage and canAccept)}"/>
        <p class="m8-task-action-status">当前任务状态：<strong><c:out value="${task.statusLabel}"/></strong></p>
        <c:if test="${not hasTaskAction}">
            <p class="hint">当前任务状态下没有可由此账号执行的操作。操作按钮受任务状态、所属单位和账号权限控制。</p>
        </c:if>

        <c:if test="${task.status == 'COMPLETED'}">
            <c:if test="${canManage}">
                <form method="post" action="${ctx}/field/task/revise">
                    <input type="hidden" name="csrf" value="${csrf}">
                    <input type="hidden" name="id" value="${task.id}">
                    <label>修订原因<input name="reason" required maxlength="1000"></label>
                    <button>另建成果修订任务</button>
                </form>
            </c:if>
        </c:if>
		<%-- 下面的 c:if 用 test 属性判断条件；test 里写的是 EL 表达式，
		     会依次从 page / request / session / application 作用域取值计算。
		     注意：这里必须用 JSP 注释，HTML 注释里的 EL 仍会被容器解析 --%>
        <c:if test="${task.status == 'DRAFT'}">
            <c:if test="${canManage}">
                <form method="post" action="${ctx}/field/task/action">
                    <input type="hidden" name="csrf" value="${csrf}">
                    <!-- 提交参数名,当前任务主键ID -->
                    <input type="hidden" name="id" value="${task.id}" >
                    <input type="hidden" name="version" value="${task.version}" >
                    <!-- 告诉后端这次要执行“发布”动作 -->
                    <input type="hidden" name="action" value="publish" >
                    <button>发布待分派</button>
                </form>
            </c:if>
        </c:if>

        <c:if test="${task.status == 'UNASSIGNED'}">
            <c:if test="${canManage}">
                <form method="post" action="${ctx}/field/task/action">
                    <input type="hidden" name="csrf" value="${csrf}">
                    <input type="hidden" name="id" value="${task.id}" >
                    <input type="hidden" name="version" value="${task.version}" >
                    <input type="hidden" name="action" value="assign" >
                    <label>执行人<select name="executorId" required><option value="">选择本单位作业人员</option><c:forEach items="${workers}" var="w"><option value="${w.id}"><c:out value="${w.name}"/>（#${w.id}）</option></c:forEach></select></label>
                    <c:if test="${empty workers}">
                        <p>当前单位没有已授权的作业人员，请由账号负责人配置角色及单位成员关系。</p>
                    </c:if>
                    <button>分派任务</button>
                </form>
            </c:if>
        </c:if>

		<!-- 只有PUBLISH+canExecute才显示接收 -->
        <c:if test="${task.status == 'PUBLISHED'}">
            <c:if test="${canExecute}">
                <form method="post" action="${ctx}/field/task/action">
                    <input type="hidden" name="csrf" value="${csrf}">
                    <input type="hidden" name="id" value="${task.id}" >
                    <input type="hidden" name="version" value="${task.version}" >
                    <input type="hidden" name="action" value="accept" >
                    <button>接收任务</button>
                </form>
            </c:if>
        </c:if>

		<!-- 拒收 -->
        <c:if test="${task.status == 'PUBLISHED'}">
            <c:if test="${canExecute}">
                <form method="post" action="${ctx}/field/task/action">
                    <input type="hidden" name="csrf" value="${csrf}">
                    <input type="hidden" name="id" value="${task.id}" >
                    <input type="hidden" name="version" value="${task.version}" >
                    <input type="hidden" name="action" value="refuse" >
                    <label>意见/原因<textarea name="reason" required maxlength="1000"></textarea></label>
                    <button>拒收任务</button>
                </form>
            </c:if>
        </c:if>

		<!-- 待开始状态的开始表单 -->
        <c:if test="${task.status == 'STARTED'}">
            <c:if test="${canExecute}">
                <form method="post" action="${ctx}/field/task/action">
                    <input type="hidden" name="csrf" value="${csrf}">
                    <input type="hidden" name="id" value="${task.id}" >
                    <input type="hidden" name="version" value="${task.version}" >
                    <input type="hidden" name="action" value="start" >
                    <button>开始执行</button>
                </form>
            </c:if>
        </c:if>

        <c:if test="${task.status == 'EXECUTING'}">
            <c:if test="${canExecute}">
                <form method="post" action="${ctx}/field/task/action">
                    <input type="hidden" name="csrf" value="${csrf}">
                    <input type="hidden" name="id" value="${task.id}" >
                    <input type="hidden" name="version" value="${task.version}" >
                    <input type="hidden" name="action" value="submit" >
                    <label>现场总结<textarea name="reason" required maxlength="1000"></textarea></label>
                    <button>提交验收</button>
                </form>
            </c:if>
        </c:if>

        <c:if test="${task.status == 'CORRECTING'}">
            <c:if test="${canExecute}">
                <form method="post" action="${ctx}/field/task/action">
                    <input type="hidden" name="csrf" value="${csrf}">
                    <input type="hidden" name="id" value="${task.id}" >
                    <input type="hidden" name="version" value="${task.version}" >
                    <input type="hidden" name="action" value="submit" >
                    <label>现场总结<textarea name="reason" required maxlength="1000"></textarea></label>
                    <button>补正后提交</button>
                </form>
            </c:if>
        </c:if>

        <c:if test="${task.status == 'SUBMITTED'}">
            <c:if test="${canManage}">
                <c:if test="${canAccept}">
                    <form method="post" action="${ctx}/field/task/action">
                        <input type="hidden" name="csrf" value="${csrf}">
                        <input type="hidden" name="id" value="${task.id}" >
                        <input type="hidden" name="version" value="${task.version}" >
                        <input type="hidden" name="action" value="pass" >
                        <label>意见/原因<textarea name="reason" required maxlength="1000"></textarea></label>
                        <button>验收通过</button>
                    </form>
                </c:if>
            </c:if>
        </c:if>

        <c:if test="${task.status == 'SUBMITTED'}">
            <c:if test="${canManage}">
                <c:if test="${canAccept}">
                    <form method="post" action="${ctx}/field/task/action">
                        <input type="hidden" name="csrf" value="${csrf}">
                        <input type="hidden" name="id" value="${task.id}" >
                        <input type="hidden" name="version" value="${task.version}" >
                        <input type="hidden" name="action" value="return" >
                        <label>意见/原因<textarea name="reason" required maxlength="1000"></textarea></label>
                        <button>退回补正</button>
                    </form>
                </c:if>
            </c:if>
        </c:if>

        <c:if test="${task.status == 'DRAFT' or task.status == 'UNASSIGNED' or task.status == 'PUBLISHED' or task.status == 'STARTED'}">
            <c:if test="${canManage}">
                <form method="post" action="${ctx}/field/task/action">
                    <input type="hidden" name="csrf" value="${csrf}">
                    <input type="hidden" name="id" value="${task.id}" >
                    <input type="hidden" name="version" value="${task.version}" >
                    <input type="hidden" name="action" value="cancel" >
                    <label>原因<input type="text" name="reason" value="" required maxlength="1000"></label>
                    <button>取消任务</button>
                </form>
            </c:if>
        </c:if>

        <c:if test="${task.status == 'UNASSIGNED' or task.status == 'PUBLISHED' or task.status == 'STARTED'}">
            <c:if test="${canManage}">
                <form method="post" action="${ctx}/field/task/action">
                    <input type="hidden" name="csrf" value="${csrf}">
                    <input type="hidden" name="id" value="${task.id}" >
                    <input type="hidden" name="version" value="${task.version}" >
                    <input type="hidden" name="action" value="reopen" >
                    <label>原因<input type="text" name="reason" value="" required maxlength="1000"></label>
                    <button>重开计划</button>
                </form>
            </c:if>
        </c:if>
    </div>

    <div id="task-points" data-detail-panel="points">
        <div class="m8-table-scroll">
            <table class="table m8-data-table m8-detail-table">
                <thead>
                    <tr>
                        <th>序号</th>
                        <th>点位名称</th>
                        <th>点位类型</th>
                        <th>WGS84 坐标</th>
                        <th>到达要求</th>
                        <th>现场说明</th>
                        <th>操作</th>
                    </tr>
                </thead>
                <tbody>
                    <c:forEach items="${points}" var="p">
                        <tr>
                            <td><c:out value="${p.sortNo}"/></td>
                            <td><c:out value="${p.name}"/></td>
                            <td><c:out value="${p.statusLabel}"/></td>
                            <td><c:out value="${p.longitude}"/>, <c:out value="${p.latitude}"/></td>
                            <td>半径 <c:out value="${p.arrivalRadius}"/> 米，照片 ≥ <c:out value="${p.minPhotos}"/> 张，${p.requiredFlag == 1 ? '必到' : '选到'}</td>
                            <td><c:out value="${p.instructions}"/></td>
                            <td>
                                <c:if test="${task.status == 'DRAFT' and canEditPlan}">
                                    <form method="post" action="${ctx}/field/plan/remove" onsubmit="return confirm('删除该计划点？');">
                                        <input type="hidden" name="csrf" value="${csrf}">
                                        <input type="hidden" name="taskId" value="${task.id}">
                                        <input type="hidden" name="itemId" value="${p.id}">
                                        <input type="hidden" name="line" value="false">
                                        <button type="submit" class="m8-detail-button m8-delete-button">删除</button>
                                    </form>
                                </c:if>
                            </td>
                        </tr>
                    </c:forEach>
                    <c:if test="${empty points}">
                        <tr><td colspan="7" class="empty">暂无计划点</td></tr>
                    </c:if>
                </tbody>
            </table>
        </div>
        <c:if test="${task.status == 'DRAFT'}">
            <details>
                <summary>设计/调整计划点</summary>	<!-- 原生折叠面板 -->
                <c:if test="${canEditPlan}">	<!-- 有管理权、本人创建且为草稿 -->
                    <form method="post" action="${ctx}/field/point/save">
                        <input type="hidden" name="csrf" value="${csrf}">
                        <input type="hidden" name="taskId" value="${task.id}">
                        <label>点位名称<input type="text" name="name" value="" required maxlength="120"></label>
                        <label>顺序号<input type="number" name="sortNo" value="" min="1" required></label>
                        <label>类型<select name="pointType"><c:forEach items="${pointTypes}" var="option"><option value="${option.key}"><c:out value="${option.value}"/></option></c:forEach></select></label>
                        <label>longitude 经度<input type="number" name="longitude" value="" step="0.000001" min="-180" max="180" required></label>
                        <label>latitude 纬度<input type="number" name="latitude" value="" step="0.000001" min="-90" max="90" required></label>
                        <label>必到<select name="requiredFlag"><option value="1">是</option><option value="0">否</option></select></label>
                        <label>到达半径（米）<input type="number" name="arrivalRadius" value="50" min="30" max="300" required></label>
                        <label>最少照片数<input type="number" name="minPhotos" value="1" min="0" max="20" required></label>
                        <label>现场说明<input type="text" name="instructions" value="" required maxlength="1000"></label>
                        <button>保存计划点</button>		<!-- 点击提交表单 -->
                    </form>
                </c:if>
            </details>
        </c:if>
        <nav class="pager">
            <span>共 <c:out value="${pointsPage.total}"/> 条，第 <c:out value="${pointsPage.pageNum}"/> 页</span>
            <c:if test="${pointsPage.hasPrev}">
                <a href="?id=${task.id}&amp;pointsPageNum=${pointsPage.pageNum-1}" data-page="${pointsPage.pageNum-1}" data-page-param="pointsPageNum">上一页</a>
            </c:if>
            <c:if test="${pointsPage.hasNext}">
                <a href="?id=${task.id}&amp;pointsPageNum=${pointsPage.pageNum+1}" data-page="${pointsPage.pageNum+1}" data-page-param="pointsPageNum">下一页</a>
            </c:if>
        </nav>
    </div>

    <div id="task-lines" data-detail-panel="lines">
        <div class="m8-table-scroll">
            <table class="table m8-data-table m8-detail-table">
                <thead>
                    <tr>
                        <th>序号</th>
                        <th>样线名称</th>
                        <th>WGS84 坐标序列</th>
                        <th>操作</th>
                    </tr>
                </thead>
                <tbody>
                    <c:forEach items="${lines}" var="l" varStatus="row">
                        <tr>
                            <td><c:out value="${row.count}"/></td>
                            <td><c:out value="${l.name}"/></td>
                            <td><code><c:out value="${l.coordinatesJson}"/></code></td>
                            <td>
                                <c:if test="${task.status == 'DRAFT' and canEditPlan}">
                                    <form method="post" action="${ctx}/field/plan/remove" onsubmit="return confirm('删除该样线？');">
                                        <input type="hidden" name="csrf" value="${csrf}">
                                        <input type="hidden" name="taskId" value="${task.id}">
                                        <input type="hidden" name="itemId" value="${l.id}">
                                        <input type="hidden" name="line" value="true">
                                        <button type="submit" class="m8-detail-button m8-delete-button">删除</button>
                                    </form>
                                </c:if>
                            </td>
                        </tr>
                    </c:forEach>
                    <c:if test="${empty lines}">
                        <tr><td colspan="4" class="empty">暂无计划样线</td></tr>
                    </c:if>
                </tbody>
            </table>
        </div>
        <c:if test="${task.status == 'DRAFT'}">
            <details>
                <summary>设计/调整样线</summary>
                <c:if test="${canEditPlan}">
                    <form class="m8-line-editor" method="post" action="${ctx}/field/line/save">
                        <input type="hidden" name="csrf" value="${csrf}">
                        <input type="hidden" name="taskId" value="${task.id}">
                        <label>样线名称<input type="text" name="name" value="" required></label>
                        <label>WGS84坐标序列<textarea name="coordinatesJson" required placeholder="[[116.3,40],[116.31,40.01]]"></textarea></label>
                        <div class="m8-line-editor-actions">
                            <button type="button" id="drawLine">绘制样线</button>
                            <button type="button" id="undoLine">撤销末点</button>
                            <button type="submit">保存样线</button>
                        </div>
                    </form>
                </c:if>
            </details>
        </c:if>
        <nav class="pager">
            <span>共 <c:out value="${linesPage.total}"/> 条，第 <c:out value="${linesPage.pageNum}"/> 页</span>
            <c:if test="${linesPage.hasPrev}">
                <a href="?id=${task.id}&amp;linesPageNum=${linesPage.pageNum-1}" data-page="${linesPage.pageNum-1}" data-page-param="linesPageNum">上一页</a>
            </c:if>
            <c:if test="${linesPage.hasNext}">
                <a href="?id=${task.id}&amp;linesPageNum=${linesPage.pageNum+1}" data-page="${linesPage.pageNum+1}" data-page-param="linesPageNum">下一页</a>
            </c:if>
        </nav>
    </div>

	<!-- 现场核验定位 -->
    <div id="task-checks" data-detail-panel="checks">
        <div class="m8-check-form">
            <c:if test="${task.status == 'EXECUTING' or task.status == 'CORRECTING'}">
                <c:if test="${canCollect}">
                    <form method="post" action="${ctx}/field/check">
                        <input type="hidden" name="csrf" value="${csrf}">
                        <input type="hidden" name="taskId" value="${task.id}">
                        <!-- 在页面上生成一个计划点下拉框，让用户选择本次观察关联的计划点 -->
                        <label>
                        	计划点
                        	<select name="pointId">
                        		<c:forEach items="${points}" var="p">
                        			<!-- 每遍历一个计划点，就生成一个下拉框选项 -->
                        			<option value="${p.id}">
                        				<c:out value="${p.name}"/>
                        			</option>
                        		</c:forEach>
                        	</select>
                        </label>
                        <!-- field.js调用浏览器定位 -->
                        <button type="button" data-gps data-max-accuracy="<c:out value='${task.maxAccuracy}'/>">获取GPS</button>
                        <p class="m8-location-status" data-location-status role="status"></p>
                        <label>longitude 经度<input type="number" name="longitude" value="" step="0.000001" required></label>
                        <label>latitude 纬度<input type="number" name="latitude" value="" step="0.000001" required></label>
                        <!-- 坐标系固定为WGS84 -->
                        <label>坐标系<input type="text" name="coordinateSystem" value="WGS84" readonly></label>
                        <label>位置来源<select name="locationSource"><c:forEach items="${locations}" var="option"><option value="${option.key}"><c:out value="${option.value}"/></option></c:forEach></select></label>
                        <label>精度（米）<input type="number" name="accuracy" value="" step="0.01" min="0" required></label>
                        <label>定位时间（北京时间）<input type="datetime-local" name="locatedAt" value="" required></label>
                        <label>异常/人工定位原因<input type="text" name="reason" value="" maxlength="1000"></label>
                        <button>提交到达核验</button>
                    </form>
                </c:if>
            </c:if>
        </div>
        <div class="m8-table-scroll">
            <table class="table m8-data-table m8-detail-table">
                <thead>
                    <tr>
                        <th>核验编号</th>
                        <th>计划点</th>
                        <th>核验结果</th>
                        <th>距离</th>
                        <th>位置来源</th>
                        <th>异常说明与审批意见</th>
                    </tr>
                </thead>
                <tbody>
                    <c:forEach items="${checks}" var="c">
                        <tr>
                            <td>#<c:out value="${c.id}"/></td>
                            <td>#<c:out value="${c.pointId}"/></td>
                            <td><c:out value="${c.statusLabel}"/></td>
                            <td><fmt:formatNumber value="${c.distanceMeters}" maxFractionDigits="2"/> 米</td>
                            <td><c:out value="${c.locationSource}"/></td>
                            <td><c:out value="${c.reason}"/><c:if test="${not empty c.approvedBy}"><br>批准人 <c:out value="${c.approvedBy}"/>：<c:out value="${c.approvalReason}"/></c:if></td>
                        </tr>
                    </c:forEach>
                    <c:if test="${empty checks}">
                        <tr><td colspan="6" class="empty">暂无定位证据</td></tr>
                    </c:if>
                </tbody>
            </table>
        </div>
        <nav class="pager">
            <span>共 <c:out value="${checksPage.total}"/> 条，第 <c:out value="${checksPage.pageNum}"/> 页</span>
            <c:if test="${checksPage.hasPrev}">
                <a href="?id=${task.id}&amp;checksPageNum=${checksPage.pageNum-1}" data-page="${checksPage.pageNum-1}" data-page-param="checksPageNum">上一页</a>
            </c:if>
            <c:if test="${checksPage.hasNext}">
                <a href="?id=${task.id}&amp;checksPageNum=${checksPage.pageNum+1}" data-page="${checksPage.pageNum+1}" data-page-param="checksPageNum">下一页</a>
            </c:if>
        </nav>
        <c:if test="${canApproveException}">
            <c:forEach items="${checks}" var="check">
                <c:if test="${check.result != 'ARRIVED' and empty check.approvedBy}">
                    <form method="post" action="${ctx}/field/check/approve">
                        <input type="hidden" name="csrf" value="${csrf}">
                        <input type="hidden" name="taskId" value="${task.id}">
                        <input type="hidden" name="checkId" value="${check.id}">
                        <label>批准原因（核验 #<c:out value="${check.id}"/>）<input name="reason" required></label>
                        <button class="m8-detail-button" type="submit">批准例外</button>
                    </form>
                </c:if>
            </c:forEach>
        </c:if>
    </div>

    <div id="task-observations" data-detail-panel="observations">
        <div class="m8-table-scroll">
            <table class="table m8-data-table m8-detail-table">
                <thead>
                    <tr>
                        <th>序号</th>
                        <th>观察名称</th>
                        <th>状态</th>
                        <th>数量</th>
                        <th>计划版本</th>
                        <th>操作</th>
                    </tr>
                </thead>
                <tbody>
                    <c:forEach items="${observations}" var="o" varStatus="row">
                        <tr>
                            <td><c:out value="${row.count}"/></td>
                            <td><c:out value="${o.tentativeName}"/></td>
                            <td><c:out value="${o.statusLabel}"/></td>
                            <td><c:out value="${o.quantity}"/></td>
                            <td>v<c:out value="${o.planVersion}"/></td>
                            <td><a href="${ctx}/field/observation/edit?id=${o.id}">查看</a></td>
                        </tr>
                    </c:forEach>
                    <c:if test="${empty observations}">
                        <tr><td colspan="6" class="empty">暂无观察成果</td></tr>
                    </c:if>
                </tbody>
            </table>
        </div>
        <nav class="pager">
            <span>共 <c:out value="${observationsPage.total}"/> 条，第 <c:out value="${observationsPage.pageNum}"/> 页</span>
            <c:if test="${observationsPage.hasPrev}">
                <a href="?id=${task.id}&amp;observationsPageNum=${observationsPage.pageNum-1}" data-page="${observationsPage.pageNum-1}" data-page-param="observationsPageNum">上一页</a>
            </c:if>
            <c:if test="${observationsPage.hasNext}">
                <a href="?id=${task.id}&amp;observationsPageNum=${observationsPage.pageNum+1}" data-page="${observationsPage.pageNum+1}" data-page-param="observationsPageNum">下一页</a>
            </c:if>
        </nav>
    </div>

    <c:if test="${task.execType == 'UAV'}">
        <div id="task-flights" data-detail-panel="flights">
            <div class="m8-uav-summary">
                <img src="${ctx}/static/img/field-shortcuts/uav-flight.webp" alt="">
                <p>无人机架次共 <strong><c:out value="${flightsPage.total}"/></strong> 架</p>
            </div>
            <c:if test="${canCollect}">
                <form method="post" action="${ctx}/field/flight">
                    <input type="hidden" name="csrf" value="${csrf}">
                    <input type="hidden" name="taskId" value="${task.id}">
                    <label><input type="hidden" name="action" value="plan" ></label>
                    <label>架次编号<input type="text" name="flightNo" value="" required></label>
                    <label>现场说明<textarea name="notes" required></textarea></label>
                    <button>新建计划架次</button>
                </form>
            </c:if>
            <c:forEach items="${flights}" var="f">
                <article class="mobile-card">
                    <h3><c:out value="${f.flightNo}"/> · <c:out value="${f.statusLabel}"/></h3>
                    <p><c:out value="${f.notes}"/></p>
                    <c:if test="${canCollect}">
                        <form method="post" action="${ctx}/field/flight">
                            <input type="hidden" name="csrf" value="${csrf}">
                            <input type="hidden" name="taskId" value="${task.id}">
                            <label><input type="hidden" name="flightId" value="${f.id}" ></label>
                            <label>操作<select name="action"><option value="start">开始</option><option value="finish">完成</option><option value="abort">中止</option></select></label>
                            <label>现场说明<textarea name="notes" required><c:out value="${f.notes}"/></textarea></label>
                            <label>中止原因<input type="text" name="reason" value="" ></label>
                            <button>保存架次进展</button>
                        </form>
                    </c:if>
                </article>
            </c:forEach>
            <c:if test="${empty flights}">
                <p>暂无架次</p>
            </c:if>
            <nav class="pager">
                <span>共 <c:out value="${flightsPage.total}"/> 条，第 <c:out value="${flightsPage.pageNum}"/> 页</span>
                <c:if test="${flightsPage.hasPrev}">
                    <a href="?id=${task.id}&amp;flightsPageNum=${flightsPage.pageNum-1}" data-page="${flightsPage.pageNum-1}" data-page-param="flightsPageNum">上一页</a>
                </c:if>
                <c:if test="${flightsPage.hasNext}">
                    <a href="?id=${task.id}&amp;flightsPageNum=${flightsPage.pageNum+1}" data-page="${flightsPage.pageNum+1}" data-page-param="flightsPageNum">下一页</a>
                </c:if>
            </nav>
        </div>
    </c:if>

    <div id="task-media" data-detail-panel="media">
        <c:if test="${empty media or not media.available}">
            <p class="hint">媒体服务尚未就绪；文件上传、样本关联与正式验收需要团队完成联调。</p>
        </c:if>
        <c:if test="${not empty media and media.available}">
            <p>图片 <c:out value="${media.images}"/>，音频 <c:out value="${media.audio}"/></p>
        </c:if>
        <div class="m8-media-table-stack">
            <div class="m8-table-scroll">
                <table class="table m8-data-table m8-detail-table">
                    <thead>
                        <tr>
                            <th>序号</th>
                            <th>样本编号</th>
                            <th>图片</th>
                            <th>识别来源与结论</th>
                        </tr>
                    </thead>
                    <tbody>
                        <c:forEach items="${media.items}" var="m" varStatus="row">
                            <c:if test="${m.mediaType == 'IMAGE'}">
                                <tr>
                                    <td><c:out value="${row.count}"/></td>
                                    <td>文件 #<c:out value="${m.fileId}"/><c:if test="${not empty m.sampleId}">，样本 #<c:out value="${m.sampleId}"/></c:if></td>
                                    <td><c:if test="${not empty m.previewPath}"><c:url var="previewUrl" value="${m.previewPath}"/><img class="field-media m8-media-thumbnail" src="<c:out value='${previewUrl}'/>" alt="观察原始图片"></c:if></td>
                                    <td><c:out value="${resultSources[m.resultSource]}"/>，<c:out value="${m.expertConclusion}"/></td>
                                </tr>
                            </c:if>
                        </c:forEach>
                        <c:if test="${empty media or empty media.items}">
                            <tr><td colspan="4" class="empty">暂无图片样本</td></tr>
                        </c:if>
                    </tbody>
                </table>
            </div>
            <div class="m8-table-scroll">
                <table class="table m8-data-table m8-detail-table">
                    <thead>
                        <tr>
                            <th>序号</th>
                            <th>样本编号</th>
                            <th>音频</th>
                            <th>识别来源与结论</th>
                        </tr>
                    </thead>
                    <tbody>
                        <c:forEach items="${media.items}" var="m" varStatus="row">
                            <c:if test="${m.mediaType == 'AUDIO'}">
                                <tr>
                                    <td><c:out value="${row.count}"/></td>
                                    <td>文件 #<c:out value="${m.fileId}"/><c:if test="${not empty m.sampleId}">，样本 #<c:out value="${m.sampleId}"/></c:if></td>
                                    <td><c:if test="${not empty m.previewPath}"><c:url var="previewUrl" value="${m.previewPath}"/><audio class="field-media m8-audio-player" controls preload="none" src="<c:out value='${previewUrl}'/>">当前环境不支持音频播放</audio></c:if></td>
                                    <td><c:out value="${resultSources[m.resultSource]}"/>，<c:out value="${m.expertConclusion}"/></td>
                                </tr>
                            </c:if>
                        </c:forEach>
                        <c:if test="${empty media or empty media.items}">
                            <tr><td colspan="4" class="empty">暂无音频样本</td></tr>
                        </c:if>
                    </tbody>
                </table>
            </div>
        </div>
    </div>

    <div id="task-acceptances" data-detail-panel="acceptances">
        <div class="m8-table-scroll">
            <table class="table m8-data-table m8-detail-table">
                <thead>
                    <tr>
                        <th>验收结果</th>
                        <th>验收人</th>
                        <th>验收时间</th>
                        <th>意见 / 原因</th>
                    </tr>
                </thead>
                <tbody>
                    <c:forEach items="${acceptances}" var="a">
                        <tr>
                            <td><c:out value="${a.statusLabel}"/></td>
                            <td>#<c:out value="${a.userId}"/></td>
                            <td><fmt:formatDate value="${a.createTime}" pattern="yyyy-MM-dd HH:mm"/></td>
                            <td><c:out value="${a.opinion}"/></td>
                        </tr>
                    </c:forEach>
                    <c:if test="${empty acceptances}">
                        <tr><td colspan="4" class="empty">暂无验收记录</td></tr>
                    </c:if>
                </tbody>
            </table>
        </div>
        <nav class="pager">
            <span>共 <c:out value="${acceptancesPage.total}"/> 条，第 <c:out value="${acceptancesPage.pageNum}"/> 页</span>
            <c:if test="${acceptancesPage.hasPrev}">
                <a href="?id=${task.id}&amp;acceptancesPageNum=${acceptancesPage.pageNum-1}" data-page="${acceptancesPage.pageNum-1}" data-page-param="acceptancesPageNum">上一页</a>
            </c:if>
            <c:if test="${acceptancesPage.hasNext}">
                <a href="?id=${task.id}&amp;acceptancesPageNum=${acceptancesPage.pageNum+1}" data-page="${acceptancesPage.pageNum+1}" data-page-param="acceptancesPageNum">下一页</a>
            </c:if>
        </nav>
    </div>
</div>
