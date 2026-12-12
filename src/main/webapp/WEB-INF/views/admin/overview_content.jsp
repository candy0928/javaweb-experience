<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<section class="sz-ov2">

    <form class="sz-ov2-filter" method="get" action="${ctx}/admin/overview">
        <label><span>分类</span>
            <select name="category">
                <option value="">全部类别</option>
                <option value="ANIMAL" <c:if test="${filter.category eq 'ANIMAL'}">selected</c:if>>动物</option>
                <option value="PLANT" <c:if test="${filter.category eq 'PLANT'}">selected</c:if>>植物</option>
            </select>
        </label>
        <label><span>单位</span>
            <select name="orgId">
                <option value="">全部单位</option>
                <c:forEach items="${options.orgs}" var="o">
                    <option value="${o.id}" <c:if test="${filter.orgId eq o.id}">selected</c:if>><c:out value="${o.name}"/></option>
                </c:forEach>
            </select>
        </label>
        <label><span>作业区</span>
            <select name="areaId">
                <option value="">全部作业区</option>
                <c:forEach items="${options.areas}" var="a">
                    <option value="${a.id}" <c:if test="${filter.areaId eq a.id}">selected</c:if>><c:out value="${a.name}"/></option>
                </c:forEach>
            </select>
        </label>
        <label><span>起始日期</span><input type="date" name="from" value="<c:out value='${filter.from}'/>"></label>
        <label><span>结束日期</span><input type="date" name="to" value="<c:out value='${filter.to}'/>"></label>
        <button type="submit" class="sz-button sz-button-primary">查询</button>
        <a class="sz-button" href="${ctx}/admin/overview">重置</a>
        <c:if test="${filterActive}"><span class="sz-badge">筛选中</span></c:if>
    </form>

    <%-- ① 关键指标 --%>
    <div class="sz-ov2-kpis">
        <article class="sz-ov2-kpi">
            <div>
                <p class="sz-ov2-kpi-label">物种总数</p>
                <p class="sz-ov2-kpi-value"><c:out value="${ov.species.total}"/></p>
                <p class="sz-ov2-kpi-sub">动物 <c:out value="${ov.species.animal}"/> · 植物 <c:out value="${ov.species.plant}"/></p>
            </div>
        </article>
        <article class="sz-ov2-kpi">
            <div>
                <p class="sz-ov2-kpi-label">作业区 / 分区 / 样点</p>
                <p class="sz-ov2-kpi-value"><c:out value="${ov.field.areas}"/> / <c:out value="${ov.field.zones}"/> / <c:out value="${ov.field.sites}"/></p>
                <p class="sz-ov2-kpi-sub">覆盖单位 <c:out value="${ov.field.orgs}"/> 个</p>
            </div>
        </article>
        <article class="sz-ov2-kpi">
            <div>
                <p class="sz-ov2-kpi-label">任务总数</p>
                <p class="sz-ov2-kpi-value"><c:out value="${ov.field.tasks}"/></p>
                <p class="sz-ov2-kpi-sub">进行中 <c:out value="${ov.field.tasksRunning}"/> · 已完成 <c:out value="${ov.field.tasksDone}"/></p>
            </div>
        </article>
        <article class="sz-ov2-kpi">
            <div>
                <p class="sz-ov2-kpi-label">样本总数</p>
                <p class="sz-ov2-kpi-value"><c:out value="${ov.samples.total}"/></p>
                <p class="sz-ov2-kpi-sub">图像 <c:out value="${ov.samples.image}"/> · 音频 <c:out value="${ov.samples.audio}"/></p>
            </div>
        </article>
        <article class="sz-ov2-kpi">
            <div>
                <p class="sz-ov2-kpi-label">用户与单位</p>
                <p class="sz-ov2-kpi-value"><c:out value="${ov.users.total}"/> <span>/ <c:out value="${ov.field.orgs}"/></span></p>
                <p class="sz-ov2-kpi-sub">启用 <c:out value="${ov.users.enabled}"/> · 禁用 <c:out value="${ov.users.disabled}"/></p>
            </div>
        </article>
    </div>

    <%-- ② 主体：地图 + 右侧图表 / 样本 + Top5 --%>
    <div class="sz-ov2-grid">
        <article class="sz-ov2-panel sz-ov2-map-panel">
            <h2>物种与观察记录地理分布</h2>
            <c:choose>
                <c:when test="${empty ov.areas}">
                    <p class="sz-ov2-empty">暂无带中心坐标的作业区。</p>
                </c:when>
                <c:otherwise>
                    <div id="sz-ov-map" class="sz-ov2-map sz-ov-map-live" role="region" aria-label="作业区地理分布，可缩放与点击筛选"></div>
                    <script type="application/json" id="sz-ov-areas"><c:out value="${areasJson}" escapeXml="false"/></script>
                    <script>
                        window.SZ_OV = {
                            base: '${ctx}/admin/overview',
                            filters: {
                                category: '<c:out value="${filter.category}"/>',
                                orgId: '<c:out value="${filter.orgId}"/>',
                                from: '<c:out value="${filter.from}"/>',
                                to: '<c:out value="${filter.to}"/>',
                                areaId: '<c:out value="${filter.areaId}"/>'
                            }
                        };
                    </script>
                    <script src="${ctx}/static/vendor/leaflet/leaflet.js"></script>
                    <script src="${ctx}/static/js/overview-map.js?v=20261208c"></script>
                </c:otherwise>
            </c:choose>
        </article>

        <div class="sz-ov2-side">
            <article class="sz-ov2-panel">
                <h2>任务状态分布</h2>
                <c:choose>
                    <c:when test="${empty ov.taskStatus}">
                        <p class="sz-ov2-empty">暂无任务。</p>
                    </c:when>
                    <c:otherwise>
                        <div class="sz-ov2-donut-wrap">
                            <c:set var="grad" value=""/>
                            <c:set var="acc" value="0"/>
                            <c:forEach items="${ov.taskStatus}" var="row" varStatus="st">
                                <c:set var="start" value="${acc}"/>
                                <c:set var="acc" value="${acc + row.percent}"/>
                                <c:set var="color" value="#2f7d5e"/>
                                <c:if test="${st.index == 1}"><c:set var="color" value="#9fd3b8"/></c:if>
                                <c:if test="${st.index == 2}"><c:set var="color" value="#cfe8db"/></c:if>
                                <c:if test="${st.index == 3}"><c:set var="color" value="#e3efe9"/></c:if>
                                <c:if test="${st.index == 4}"><c:set var="color" value="#b9c9c1"/></c:if>
                                <c:set var="grad" value="${grad}${st.first ? '' : ', '}${color} ${start}% ${acc}%"/>
                            </c:forEach>
                            <div class="sz-ov2-donut" style="background: conic-gradient(${grad})" aria-hidden="true">
                                <span><b><c:out value="${ov.field.tasks}"/></b><small>任务总数</small></span>
                            </div>
                            <ul class="sz-ov2-legend">
                                <c:forEach items="${ov.taskStatus}" var="row" varStatus="st">
                                    <li>
                                        <span class="sz-ov2-dot sz-ov2-dot-${st.index}"></span>
                                        <span class="sz-ov2-legend-label"><c:out value="${row.label}"/></span>
                                        <span class="sz-ov2-legend-value"><c:out value="${row.total}"/> · <c:out value="${row.percent}"/>%</span>
                                    </li>
                                </c:forEach>
                            </ul>
                        </div>
                    </c:otherwise>
                </c:choose>
            </article>

            <article class="sz-ov2-panel sz-ov2-samples-panel">
            <h2>各类样本数量</h2>
            <c:choose>
                <c:when test="${ov.samples.total == 0}">
                    <p class="sz-ov2-empty">暂无样本数据。</p>
                </c:when>
                <c:otherwise>
                    <ul class="sz-ov2-samples">
                        <li>
                            <span class="sz-ov2-sample-label">图像</span>
                            <span class="sz-ov2-sample-track"><span class="sz-ov2-sample-fill is-image" style="width:${ov.samples.image * 100 / ov.samples.total}%"></span></span>
                            <span class="sz-ov2-sample-value"><c:out value="${ov.samples.image}"/></span>
                        </li>
                        <li>
                            <span class="sz-ov2-sample-label">音频</span>
                            <span class="sz-ov2-sample-track"><span class="sz-ov2-sample-fill is-audio" style="width:${ov.samples.audio * 100 / ov.samples.total}%"></span></span>
                            <span class="sz-ov2-sample-value"><c:out value="${ov.samples.audio}"/></span>
                        </li>
                        <li>
                            <span class="sz-ov2-sample-label">待鉴定</span>
                            <span class="sz-ov2-sample-track"><span class="sz-ov2-sample-fill is-unid" style="width:${ov.samples.unidentified * 100 / ov.samples.total}%"></span></span>
                            <span class="sz-ov2-sample-value"><c:out value="${ov.samples.unidentified}"/></span>
                        </li>
                    </ul>
                    <p class="sz-ov2-hint">已覆盖物种 <c:out value="${ov.samples.coveredSpecies}"/> 种 · 图像 <c:out value="${ov.samples.image}"/> · 音频 <c:out value="${ov.samples.audio}"/></p>
                </c:otherwise>
            </c:choose>
        </article>
        </div>

        

        <article class="sz-ov2-panel sz-ov2-top5-panel">
            <h2>物种样本明细（Top 5）</h2>
            <c:choose>
                <c:when test="${empty ov.topSpecies}">
                    <p class="sz-ov2-empty">暂无样本数据。</p>
                </c:when>
                <c:otherwise>
                    <table class="sz-ov2-table">
                        <thead><tr><th>物种名称</th><th>类别</th><th>样本总数</th><th>占比</th></tr></thead>
                        <tbody>
                        <c:forEach items="${ov.topSpecies}" var="row">
                            <c:url var="sampleUrl" value="/admin/overview/sample">
                                <c:param name="speciesId" value="${row.speciesId}"/>
                                <c:param name="category" value="${filter.category}"/>
                                <c:param name="orgId" value="${filter.orgId}"/>
                                <c:param name="areaId" value="${filter.areaId}"/>
                                <c:param name="from" value="${filter.from}"/>
                                <c:param name="to" value="${filter.to}"/>
                            </c:url>
                            <tr>
                                <td><a class="sz-ov2-species" href="${sampleUrl}"><c:out value="${row.name}"/></a></td>
                                <td>
                                    <c:choose>
                                        <c:when test="${row.category eq 'ANIMAL'}">动物</c:when>
                                        <c:when test="${row.category eq 'PLANT'}">植物</c:when>
                                        <c:otherwise>其他</c:otherwise>
                                    </c:choose>
                                </td>
                                <td><c:out value="${row.total}"/></td>
                                <td><span class="sz-ov2-mini-track"><span style="width:${row.percent}%"></span></span></td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                </c:otherwise>
            </c:choose>
        </article>
    </div>

    <%-- ③ 待办 --%>
    <article class="sz-ov2-panel sz-ov2-todos">
        <h2>待办</h2>
        <ul>
            <li><span>待审核帖文</span><b><c:out value="${todos.postsPending}"/></b><a href="${ctx}/admin/community/post/list">内容审核台 →</a></li>
            <li><span>待分派专家问题</span><b><c:out value="${todos.questionsUnassigned}"/></b><a href="${ctx}/expert/question/list">专家问题 →</a></li>
            <li><span>待验收任务</span><b><c:out value="${todos.tasksPendingCheck}"/></b><a href="${ctx}/field/task/list">任务列表 →</a></li>
            <li><span>需补正任务</span><b><c:out value="${todos.tasksCorrecting}"/></b><a href="${ctx}/field/task/list">任务列表 →</a></li>
        </ul>
    </article>

    <p class="sz-ov2-meta">统计时间：<c:out value="${statTime}"/> ｜ 口径：物种/观察按 ID 去重；样本按识别任务去重（图像/音频），逻辑删不计入。</p>
</section>


