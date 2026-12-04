<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<section class="sz-ov">
    <header class="sz-ov-head">
        <div>
            <p class="sz-eyebrow">全系统数据</p>
            <h1>概览</h1>
        </div>
        <div class="sz-ov-meta">
            <p class="sz-ov-time">统计时间：<c:out value="${statTime}"/></p>
            <p class="sz-ov-note">口径：物种/样本/观察按 ID 去重，逻辑删不计入，无样本物种显示 0。</p>
        </div>
    </header>

    <form class="sz-ov-filter" method="get" action="${ctx}/admin/overview">
        <label>分类
            <select name="category">
                <option value="">全部</option>
                <option value="ANIMAL" <c:if test="${filter.category eq 'ANIMAL'}">selected</c:if>>动物</option>
                <option value="PLANT" <c:if test="${filter.category eq 'PLANT'}">selected</c:if>>植物</option>
            </select>
        </label>
        <label>单位
            <select name="orgId">
                <option value="">全部</option>
                <c:forEach items="${options.orgs}" var="o">
                    <option value="${o.id}" <c:if test="${filter.orgId eq o.id}">selected</c:if>><c:out value="${o.name}"/></option>
                </c:forEach>
            </select>
        </label>
        <label>作业区
            <select name="areaId">
                <option value="">全部</option>
                <c:forEach items="${options.areas}" var="a">
                    <option value="${a.id}" <c:if test="${filter.areaId eq a.id}">selected</c:if>><c:out value="${a.name}"/></option>
                </c:forEach>
            </select>
        </label>
        <label>起始日期 <input type="date" name="from" value="<c:out value='${filter.from}'/>"></label>
        <label>结束日期 <input type="date" name="to" value="<c:out value='${filter.to}'/>"></label>
        <button type="submit" class="sz-button sz-button-primary">应用筛选</button>
        <a class="sz-button" href="${ctx}/admin/overview">清除</a>
        <c:if test="${filterActive}"><span class="sz-badge">筛选中</span></c:if>
    </form>

    <%-- ① 统计卡片 --%>
    <div class="sz-ov-cards">
        <article class="sz-ov-card">
            <p class="sz-ov-card-label">物种总数</p>
            <p class="sz-ov-card-value"><c:out value="${ov.species.total}"/></p>
            <p class="sz-ov-card-sub">动物 <c:out value="${ov.species.animal}"/> · 植物 <c:out value="${ov.species.plant}"/> · 其他 <c:out value="${ov.species.other}"/></p>
        </article>
        <article class="sz-ov-card">
            <p class="sz-ov-card-label">样本总数</p>
            <p class="sz-ov-card-value"><c:out value="${ov.samples.total}"/></p>
            <p class="sz-ov-card-sub">图像 <c:out value="${ov.samples.image}"/> · 音频 <c:out value="${ov.samples.audio}"/> · 待鉴定 <c:out value="${ov.samples.unidentified}"/></p>
        </article>
        <article class="sz-ov-card">
            <p class="sz-ov-card-label">观察记录</p>
            <p class="sz-ov-card-value"><c:out value="${ov.observations.total}"/></p>
            <p class="sz-ov-card-sub">已通过 <c:out value="${ov.observations.approved}"/> · 待审核 <c:out value="${ov.observations.pending}"/> · 覆盖物种 <c:out value="${ov.observations.coveredSpecies}"/></p>
        </article>
        <article class="sz-ov-card">
            <p class="sz-ov-card-label">用户总数</p>
            <p class="sz-ov-card-value"><c:out value="${ov.users.total}"/></p>
            <p class="sz-ov-card-sub">启用 <c:out value="${ov.users.enabled}"/> · 禁用 <c:out value="${ov.users.disabled}"/> · 帖子 <c:out value="${ov.content.posts}"/> · 提问 <c:out value="${ov.content.questions}"/></p>
        </article>
        <article class="sz-ov-card">
            <p class="sz-ov-card-label">单位与作业区</p>
            <p class="sz-ov-card-value"><c:out value="${ov.field.orgs}"/> / <c:out value="${ov.field.areas}"/></p>
            <p class="sz-ov-card-sub">单位 / 作业区 · 分区 <c:out value="${ov.field.zones}"/> · 样点 <c:out value="${ov.field.sites}"/></p>
        </article>
        <article class="sz-ov-card">
            <p class="sz-ov-card-label">调查任务</p>
            <p class="sz-ov-card-value"><c:out value="${ov.field.tasks}"/></p>
            <p class="sz-ov-card-sub">进行中 <c:out value="${ov.field.tasksRunning}"/> · 已完成 <c:out value="${ov.field.tasksDone}"/></p>
        </article>
    </div>

    <%-- ② 两类图表 --%>
    <div class="sz-ov-charts">
        <article class="sz-ov-panel">
            <h2>样本数 Top5 物种</h2>
            <c:choose>
                <c:when test="${empty ov.topSpecies}">
                    <p class="sz-ov-empty">暂无样本数据。样本灌入后，这里按物种显示样本数排行。</p>
                </c:when>
                <c:otherwise>
                    <ul class="sz-ov-bars">
                        <c:forEach items="${ov.topSpecies}" var="row">
                            <li>
                                <span class="sz-ov-bar-label">
                                    <c:url var="sampleUrl" value="/admin/overview/sample">
                                        <c:param name="speciesId" value="${row.speciesId}"/>
                                        <c:param name="category" value="${filter.category}"/>
                                        <c:param name="orgId" value="${filter.orgId}"/>
                                        <c:param name="areaId" value="${filter.areaId}"/>
                                        <c:param name="from" value="${filter.from}"/>
                                        <c:param name="to" value="${filter.to}"/>
                                    </c:url>
                                    <a href="${sampleUrl}" title="查看该物种的样本明细"><c:out value="${row.name}"/></a>
                                </span>
                                <span class="sz-ov-bar-track"><span class="sz-ov-bar-fill" style="width:${row.percent}%"></span></span>
                                <span class="sz-ov-bar-value"><c:out value="${row.total}"/></span>
                            </li>
                        </c:forEach>
                    </ul>
                </c:otherwise>
            </c:choose>
        </article>

        <article class="sz-ov-panel">
            <h2>任务状态分布</h2>
            <c:choose>
                <c:when test="${empty ov.taskStatus}">
                    <p class="sz-ov-empty">暂无任务。</p>
                </c:when>
                <c:otherwise>
                    <ul class="sz-ov-legend">
                        <c:forEach items="${ov.taskStatus}" var="row" varStatus="st">
                            <li>
                                <span class="sz-ov-dot sz-ov-dot-${st.index mod 5}"></span>
                                <span class="sz-ov-legend-label"><c:out value="${row.label}"/></span>
                                <span class="sz-ov-legend-value"><c:out value="${row.total}"/> · <c:out value="${row.percent}"/>%</span>
                            </li>
                        </c:forEach>
                    </ul>
                    <div class="sz-ov-donut" aria-hidden="true">
                        <c:forEach items="${ov.taskStatus}" var="row" varStatus="st">
                            <c:if test="${st.first}"><span class="sz-ov-donut-slice sz-ov-dot-${st.index}"></span></c:if>
                        </c:forEach>
                        <span class="sz-ov-donut-center"><c:out value="${ov.field.tasks}"/></span>
                    </div>
                </c:otherwise>
            </c:choose>
        </article>
    </div>

    <%-- ③ 近 7 天趋势 --%>
    <article class="sz-ov-panel sz-ov-trend">
        <h2>近 7 天观察记录</h2>
        <ul class="sz-ov-trend-bars">
            <c:forEach items="${ov.trend}" var="point">
                <li>
                    <span class="sz-ov-trend-value"><c:out value="${point.total}"/></span>
                    <span class="sz-ov-trend-track"><span class="sz-ov-trend-fill" style="height:${point.percent}%"></span></span>
                    <span class="sz-ov-trend-day"><c:out value="${point.label}"/></span>
                </li>
            </c:forEach>
        </ul>
    </article>

    <%-- ④ 作业区分布 --%>
    <article class="sz-ov-panel">
        <h2>作业区分布</h2>
        <c:choose>
            <c:when test="${empty ov.areas}">
                <p class="sz-ov-empty">暂无带中心坐标的作业区。</p>
            </c:when>
            <c:otherwise>
                <div id="sz-ov-map" class="sz-ov-map-live" role="region" aria-label="作业区地理分布，可缩放与点击筛选"></div>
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
                <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
                <script src="${ctx}/static/js/overview-map.js"></script>
                <p class="sz-ov-note">底图与作业区模块一致；区域边界来自数据库，可缩放、拖动，点击区域按该作业区筛选（地图、图表、明细同口径）。</p>
            </c:otherwise>
        </c:choose>
    </article>

    <%-- ⑤ 待办明细 --%>
    <article class="sz-ov-panel">
        <h2>待办</h2>
        <table class="sz-table">
            <thead><tr><th>事项</th><th>数量</th><th>去向</th></tr></thead>
            <tbody>
            <tr><td>待审核帖文</td><td><c:out value="${todos.postsPending}"/></td>
                <td><a class="sz-text-link" href="${ctx}/admin/community/post/list">内容审核台</a></td></tr>
            <tr><td>待分派专家问题</td><td><c:out value="${todos.questionsUnassigned}"/></td>
                <td><a class="sz-text-link" href="${ctx}/expert/question/list">专家问题</a></td></tr>
            <tr><td>待验收任务</td><td><c:out value="${todos.tasksPendingCheck}"/></td>
                <td><a class="sz-text-link" href="${ctx}/field/task/list">任务列表</a></td></tr>
            <tr><td>需补正任务</td><td><c:out value="${todos.tasksCorrecting}"/></td>
                <td><a class="sz-text-link" href="${ctx}/field/task/list">任务列表</a></td></tr>
            </tbody>
        </table>
    </article>
</section>
