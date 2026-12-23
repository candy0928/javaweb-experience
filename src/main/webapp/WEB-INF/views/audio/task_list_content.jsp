<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<link rel="stylesheet" href="${ctx}/static/css/audio/sound-page.css?v=20261222g">
<div class="m2-page sz-audio sz-audio-records">
    <jsp:include page="/WEB-INF/views/audio/_navigation.jsp"/>
    <section class="sz-panel" id="m2-history" data-sound-list
             data-can-delete="${workbenchPermissions['IDENTIFY']}"
             data-csrf="<c:out value='${uploadCsrf}'/>" data-total="${page.total}"
             data-page-num="${page.pageNum}" data-page-size="${page.pageSize}"
             data-delete-url="${ctx}/api/audio/tasks/batchDelete" data-object-label="识别任务"
             data-delete-impact="任务将从识别历史移除，原音频和已关联的观察、专家问题仍可使用。">
        <jsp:include page="/WEB-INF/views/common/list-toolbar.jsp"><jsp:param name="part" value="selection"/></jsp:include>
        <form method="get" action="${ctx}/identify/task/list" class="m2-actions" data-list-filter aria-label="筛选识别历史">
            <input type="hidden" name="module" value="audio">
            <input type="hidden" name="pageSize" value="${page.pageSize}">
            <label>关键词<input class="sz-field" name="keyword" maxlength="80" value="<c:out value='${listFilters.keyword}'/>" placeholder="任务编号、类型或状态"></label>
            <button class="sz-button" type="submit">查询</button>
            <a class="sz-button" data-list-reset href="${ctx}/identify/task/list?module=audio">重置</a>
        </form>
        <div class="m2-table-scroll">
            <table class="sz-table">
                <thead><tr>
                    <th class="sz-audio-select"><input type="checkbox" data-list-all aria-label="全选本页任务"></th>
                    <th>任务</th><th>类型</th><th>状态</th><th>接口来源</th><th>创建时间</th><th>操作</th>
                </tr></thead>
                <tbody>
                <c:forEach items="${page.list}" var="t">
                    <tr data-sound-row>
                        <td data-label="选择"><input type="checkbox" data-list-row value="${t.id}" aria-label="选择任务${t.id}"></td>
                        <td data-label="任务"><strong>#<c:out value="${t.id}"/></strong><small class="m2-task-number"><c:out value="${t.taskNo}"/></small></td>
                        <td data-label="类型"><c:out value="${t.typeLabel}"/></td>
                        <td data-label="状态"><span class="m2-status m2-status-${t.status}"><c:out value="${t.statusLabel}"/></span></td>
                        <td data-label="接口来源"><c:out value="${t.callMode}"/></td>
                        <td class="m2-nowrap" data-label="创建时间"><fmt:formatDate value="${t.createTime}" pattern="MM-dd HH:mm" timeZone="Asia/Shanghai"/></td>
                        <td data-label="操作"><div class="sz-audio-row-actions">
                            <a class="sz-button" href="${ctx}/audio/task/${t.id}">查看详情</a>
                            <button type="button" class="sz-button sz-audio-delete" data-list-delete-one="${t.id}" disabled>删除</button>
                        </div></td>
                    </tr>
                </c:forEach>
                <c:if test="${empty page.list}"><tr><td colspan="7"><div class="sz-state sz-state-empty">暂无识别任务。</div></td></tr></c:if>
                </tbody>
            </table>
        </div>
        <c:set var="listBasePath" value="/identify/task/list" scope="request"/>
        <jsp:include page="/WEB-INF/views/common/list-toolbar.jsp"><jsp:param name="part" value="pager"/></jsp:include>
    </section>
</div>
<script src="${ctx}/static/js/audio/sound-list.js?v=20261222c" defer></script>
