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
            <span class="sz-ov2-ico" aria-hidden="true"><svg viewBox="0 0 24 24"><path d="M20 4C11 4 5 8 5 15c0 3 2 5 5 5 7 0 10-6 10-16Z"/><path d="M4 21c2-6 6-9 11-11"/></svg></span>
            <div>
                <p class="sz-ov2-kpi-label">物种总数</p>
                <p class="sz-ov2-kpi-value"><c:out value="${ov.species.total}"/></p>
                <p class="sz-ov2-kpi-sub">动物 <c:out value="${ov.species.animal}"/> · 植物 <c:out value="${ov.species.plant}"/></p>
            </div>
        </article>
        <article class="sz-ov2-kpi">
            <span class="sz-ov2-ico" aria-hidden="true"><svg viewBox="0 0 24 24"><path d="M12 21s7-6 7-12a7 7 0 1 0-14 0c0 6 7 12 7 12Z"/><circle cx="12" cy="9" r="2.5"/></svg></span>
            <div>
                <p class="sz-ov2-kpi-label">作业区 / 分区 / 样点</p>
                <p class="sz-ov2-kpi-value"><c:out value="${ov.field.areas}"/> / <c:out value="${ov.field.zones}"/> / <c:out value="${ov.field.sites}"/></p>
                <p class="sz-ov2-kpi-sub">覆盖单位 <c:out value="${ov.field.orgs}"/> 个</p>
            </div>
        </article>
        <article class="sz-ov2-kpi">
            <span class="sz-ov2-ico" aria-hidden="true"><svg viewBox="0 0 24 24"><rect x="5" y="4" width="14" height="17" rx="2"/><path d="M9 4V3h6v1M8 10h8M8 14h8M8 18h5"/></svg></span>
            <div>
                <p class="sz-ov2-kpi-label">任务总数</p>
                <p class="sz-ov2-kpi-value"><c:out value="${ov.field.tasks}"/></p>
                <p class="sz-ov2-kpi-sub">进行中 <c:out value="${ov.field.tasksRunning}"/> · 已完成 <c:out value="${ov.field.tasksDone}"/></p>
            </div>
        </article>
        <article class="sz-ov2-kpi">
            <span class="sz-ov2-ico" aria-hidden="true"><svg viewBox="0 0 24 24"><path d="m12 3 9 5-9 5-9-5 9-5Z"/><path d="m4 13 8 4 8-4M4 17l8 4 8-4"/></svg></span>
            <div>
                <p class="sz-ov2-kpi-label">样本总数</p>
                <p class="sz-ov2-kpi-value"><c:out value="${ov.samples.total}"/></p>
                <p class="sz-ov2-kpi-sub">图像 <c:out value="${ov.samples.image}"/> · 音频 <c:out value="${ov.samples.audio}"/></p>
            </div>
        </article>
        <article class="sz-ov2-kpi">
            <span class="sz-ov2-ico" aria-hidden="true"><svg viewBox="0 0 24 24"><circle cx="9" cy="8" r="3.2"/><path d="M3 20c0-3.3 2.7-5.5 6-5.5s6 2.2 6 5.5"/><circle cx="17.5" cy="9" r="2.4"/><path d="M16 14.6c2.8.2 5 2.2 5 5.4"/></svg></span>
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

            <article class="sz-ov2-panel">
                <h2>近 7 天观察记录趋势</h2>
                <div class="sz-ov2-trend" data-ov-trend></div>
                <c:set var="trendJson" value="["/>
                <c:forEach items="${ov.trend}" var="p" varStatus="st">
                    <c:set var="trendJson" value="${trendJson}${st.first ? '' : ','}{\"label\":\"${p.label}\",\"total\":${p.total}}"/>
                </c:forEach>
                <c:set var="trendJson" value="${trendJson}]"/>
                <script type="application/json" id="sz-ov-trend-data"><c:out value="${trendJson}" escapeXml="false"/></script>
            </article>
        </div>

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

<script>
(function () {
    var box = document.querySelector('[data-ov-trend]');
    var dataNode = document.getElementById('sz-ov-trend-data');
    if (!box || !dataNode) { return; }
    var data;
    try { data = JSON.parse(dataNode.textContent || '[]'); } catch (e) { return; }
    if (!data.length) { return; }
    var w = 560, h = 180, pl = 36, pr = 14, pt = 14, pb = 28;
    var max = 0;
    data.forEach(function (d) { max = Math.max(max, Number(d.total) || 0); });
    if (max <= 0) {
        box.innerHTML = '<p class="sz-ov2-trend-empty">近 7 天暂无观察记录</p>';
        return;
    }
    var stepX = (w - pl - pr) / Math.max(1, data.length - 1);
    var pts = data.map(function (d, i) {
        return [pl + i * stepX, pt + (h - pt - pb) * (1 - (Number(d.total) || 0) / max)];
    });
    var line = pts.map(function (p) { return p[0].toFixed(1) + ',' + p[1].toFixed(1); }).join(' ');
    var area = pl + ',' + (h - pb) + ' ' + line + ' ' + (pl + (data.length - 1) * stepX) + ',' + (h - pb);
    var svg = '<svg viewBox="0 0 ' + w + ' ' + h + '" preserveAspectRatio="none" role="img" aria-label="近7天观察记录趋势">';
    svg += '<line x1="' + pl + '" y1="' + (h - pb) + '" x2="' + (w - pr) + '" y2="' + (h - pb) + '" class="sz-ov2-axis"/>';
    svg += '<line x1="' + pl + '" y1="' + (h - pb) / 2 + '" x2="' + (w - pr) + '" y2="' + (h - pb) / 2 + '" class="sz-ov2-gridline"/>';
    svg += '<polygon points="' + area + '" class="sz-ov2-area"/>';
    svg += '<polyline points="' + line + '" class="sz-ov2-line"/>';
    pts.forEach(function (p) { svg += '<circle cx="' + p[0] + '" cy="' + p[1] + '" r="3" class="sz-ov2-point"/>'; });
    svg += '<text x="' + (pl - 8) + '" y="' + (pt + 4) + '" text-anchor="end" class="sz-ov2-ytick">' + max + '</text>';
    svg += '<text x="' + (pl - 8) + '" y="' + (h - pb) + '" text-anchor="end" class="sz-ov2-ytick">0</text>';
    data.forEach(function (d, i) {
        if (i % Math.ceil(data.length / 7) !== 0 && i !== data.length - 1) { return; }
        svg += '<text x="' + (pl + i * stepX) + '" y="' + (h - 8) + '" text-anchor="middle" class="sz-ov2-xtick">' + d.label + '</text>';
    });
    svg += '</svg>';
    box.innerHTML = svg;
})();
</script>
