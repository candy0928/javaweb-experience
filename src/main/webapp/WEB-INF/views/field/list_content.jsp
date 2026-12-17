<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<fmt:setTimeZone value="Asia/Shanghai"/>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<link rel="stylesheet" href="${ctx}/static/css/field.css?v=m8frontend6">
<script src="${ctx}/static/js/field.js?v=m8frontend1" defer></script>
<div class="container m8-workbench-content" data-context="${ctx}" data-user="${loginUser.id}">
  <p id="feedback" role="status" aria-live="polite"></p>

  <div class="m8-action-grid">
    <a href="${ctx}/field/observations" class="m8-action-card">
      <span>我的观察</span>
      <img src="${ctx}/static/img/field-shortcuts/observation.jpg" alt="" width="112" height="80">
    </a>
    <a href="${ctx}/field/task/edit" class="m8-action-card">
      <span>新建草稿</span>
      <img src="${ctx}/static/img/field-shortcuts/draft.webp" alt="" width="112" height="80">
    </a>
    <a href="${ctx}/field/tasks/export" id="exportList" class="m8-action-card">
      <span>导出筛选</span>
      <img src="${ctx}/static/img/field-shortcuts/export.jpg" alt="" width="112" height="80">
    </a>
    <button type="button" id="m8FilterToggle" aria-expanded="false" aria-controls="m8FilterPanel" class="m8-action-card">
      <span>筛选查询</span>
      <img src="${ctx}/static/img/field-shortcuts/filter.webp" alt="" width="112" height="80">
    </button>
  </div>

  <div id="m8FilterPanel" hidden>
    <form method="get" class="m8-filter-form">
      <c:if test="${param.shell eq 'workbench' or param.shell eq 'public'}">
        <input type="hidden" name="shell" value="${param.shell}">
      </c:if>
      <label>
        关键词
        <input name="keyword" value="<c:out value='${filter.keyword}'/>">
      </label>
      <label>
        状态
        <select name="status">
          <option value="">全部状态</option>
          <c:forEach items="${statuses}" var="s">
            <option value="${s.key}" ${filter.status == s.key ? 'selected' : ''}>
              <c:out value="${s.value}"/>
            </option>
          </c:forEach>
        </select>
      </label>
      <label>
        作业区／分区 ID
        <input type="number" min="1" name="workAreaId" value="<c:out value='${filter.workAreaId}'/>">
      </label>
      <label>
        方式
        <select name="execType">
          <option value="">全部方式</option>
          <c:forEach items="${execTypes}" var="e">
            <option value="${e.key}" ${filter.execType == e.key ? 'selected' : ''}>
              <c:out value="${e.value}"/>
            </option>
          </c:forEach>
        </select>
      </label>
      <label>
        项目ID
        <input name="projectId" type="number" min="1" value="<c:out value='${filter.projectId}'/>">
      </label>
      <label>
        样点ID
        <input name="surveySiteId" type="number" min="1" value="<c:out value='${filter.surveySiteId}'/>">
      </label>
      <label>
        执行人ID
        <input name="executorId" type="number" min="1" value="<c:out value='${filter.executorId}'/>">
      </label>
      <label>
        目标或观察物种ID
        <input name="speciesId" type="number" min="1" value="<c:out value='${filter.speciesId}'/>">
      </label>
      <label>
        计划开始日期从
        <input name="dateFrom" type="date" value="<c:out value='${filter.dateFrom}'/>">
      </label>
      <label>
        计划开始日期至
        <input name="dateTo" type="date" value="<c:out value='${filter.dateTo}'/>">
      </label>
      <div class="m8-filter-actions">
        <button class="sz-button sz-button-primary">筛选</button>
        <a href="${ctx}/field/tasks?shell=workbench">重置</a>
      </div>
    </form>
  </div>

  <div class="m8-task-stats">
    当前筛选状态统计：
    <c:forEach items="${stats}" var="s">
      <span><c:out value="${statuses[s.status]}"/> <c:out value="${s.total}"/>　</span>
    </c:forEach>
    <c:if test="${empty stats}">暂无数据</c:if>
    <span class="m8-stat-time">
      统计时间：
      <fmt:formatDate value="${statsTime}" pattern="yyyy-MM-dd HH:mm:ss"/>
    </span>
  </div>

  <section id="m8taskList" data-list-ui data-can-delete="true" data-object-label="任务" data-delete-url="${ctx}/api/field/task/batchDelete?csrf=${csrf}" data-csrf="${csrf}">
    <div class="m8-table-scroll">
      <table class="table m8-data-table" aria-label="调查任务列表">
        <thead>
          <tr>
            <th><input type="checkbox" data-list-all aria-label="全选本页任务"></th>
            <th>任务</th>
            <th>作业区</th>
            <th>方式</th>
            <th>状态</th>
            <th>开始时间</th>
            <th class="m8-task-operation" scope="col">操作</th>
          </tr>
        </thead>
        <tbody>
          <c:forEach items="${page.list}" var="t">
            <tr>
              <td><input type="checkbox" data-list-row aria-label="选择任务" name="ids[]" value="${t.id}"></td>
              <td><c:out value="${t.name}"/></td>
              <td><c:out value="${t.workAreaId}"/></td>
              <td><c:out value="${execTypes[t.execType]}"/></td>
              <td><c:out value="${t.statusLabel}"/></td>
              <td><fmt:formatDate value="${t.startTime}" pattern="yyyy-MM-dd HH:mm"/></td>
              <td class="m8-task-operation">
                <a class="sz-button" href="${ctx}/field/task?id=${t.id}">查看</a>
              </td>
            </tr>
          </c:forEach>
          <c:if test="${empty page.list}">
            <tr>
              <td colspan="7" class="empty">暂无数据，尝试调整筛选或新建草稿。</td>
            </tr>
          </c:if>
        </tbody>
      </table>
    </div>
    <div class="m8-list-bottom">
      <div class="m8-bulk">
        <span>已选 <span data-list-count>0</span> 项</span>
        <button type="button" data-list-delete disabled>批量删除</button>
      </div>
      <%@ include file="pager.jspf" %>
    </div>
    <p data-list-feedback role="status" hidden></p>
  </section>
</div>
