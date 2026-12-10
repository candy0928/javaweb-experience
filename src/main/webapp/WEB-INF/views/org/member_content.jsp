<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>

<%-- 在岗人数：表格里"在岗/离岗"要有个汇总数，页面上不写第二遍统计逻辑 --%>
<c:set var="activeCount" value="0"/>
<c:forEach items="${members}" var="mc">
    <c:if test="${mc.active}"><c:set var="activeCount" value="${activeCount + 1}"/></c:if>
</c:forEach>

<link rel="stylesheet" href="${ctx}/static/css/m7-glance.css?v=20261210s">
<section class="sz-panel sz-list-ui sz-list-page sz-member-page" id="org-member"
         <%-- data-list-ui 打开成员3 的公共 ListUI：勾选计数、取消选择、批量移出都对它负责 --%>
         data-list-ui
         data-ctx="${ctx}"
         data-org-id="${org.id}"
         data-save-url="${ctx}/api/org/member/save"
         data-duty-url="${ctx}/api/org/member/duty"
         data-remove-url="${ctx}/api/org/member/remove"
         data-candidates-url="${ctx}/api/org/member/candidates"
         data-object-label="成员"
         data-can-delete="true"
         data-delete-url="${ctx}/api/org/member/batchRemove"
         data-delete-impact="移出后只标记为已离岗，可以再加回来。"
         data-total="${fn:length(members)}"
         data-page-num="1"
         data-page-size="${fn:length(members)}">

    <header class="sz-member-head">
        <div class="sz-member-title">
            <h2><c:out value="${org.orgName}"/> · 单位成员
                <details class="sz-tip">
                    <summary aria-label="成员范围与职务说明">i</summary>
                    <div class="sz-tip-body">
                        <p>只显示并管理本单位成员。</p>
                        <p>职务只影响展示与统计，系统权限来自角色授权。</p>
                    </div>
                </details>
            </h2>
            <p class="sz-member-sub">
                共 <strong>${fn:length(members)}</strong> 位 · 在岗 <strong>${activeCount}</strong> 位 · 编码 <code><c:out value="${org.orgCode}"/></code>
            </p>
        </div>
        <a class="sz-link" href="${ctx}/admin/org/list">返回单位列表</a>
    </header>

    <%-- 加入成员：搜索 + 选人 + 职务 + 按钮排成一行，选人列表由 /api/org/member/candidates 提供 --%>
    <div class="sz-member-add">
        <label class="sz-field-label">按账号 / 姓名搜索
            <input class="sz-field" id="memberKeyword" type="text" placeholder="worker01 或 王林" autocomplete="off">
        </label>
        <label class="sz-field-label">选择用户
            <select class="sz-field" id="memberCandidate">
                <option value="">加载中…</option>
            </select>
        </label>
        <label class="sz-field-label">职务
            <select class="sz-field" id="memberDuty">
                <c:forEach items="${dutyOptions}" var="d">
                    <option value="<c:out value='${d}'/>"><c:out value="${d}"/></option>
                </c:forEach>
            </select>
        </label>
        <button type="button" class="sz-button sz-button-primary sz-member-add-btn" id="btnAddMember">加入本单位</button>
    </div>

    <div class="sz-table-scroll" role="region" aria-label="单位成员列表，可横向滚动" tabindex="0">
    <table class="sz-table sz-member-table">
        <colgroup>
            <col class="sz-col-check">
            <col>
            <col>
            <col class="sz-col-duty">
            <col class="sz-col-state">
            <col class="sz-col-time">
            <col class="sz-col-actions">
        </colgroup>
        <thead>
        <tr>
            <th class="sz-check-cell"><input type="checkbox" data-list-all aria-label="全选本页成员"></th>
            <th>成员</th>
            <th>邮箱</th>
            <th>职务</th>
            <th>状态</th>
            <th>加入时间</th>
            <th class="sz-actions-column">操作</th>
        </tr>
        </thead>
        <tbody>
        <c:forEach items="${members}" var="m">
            <tr>
                <td class="sz-check-cell"><input type="checkbox" data-list-row value="${m.id}" aria-label="选择 <c:out value='${m.realName}'/>"></td>
                <td>
                    <div class="sz-member-name"><c:out value="${m.realName}"/></div>
                    <div class="sz-member-account"><c:out value="${m.account}"/></div>
                </td>
                <td>
                    <c:choose>
                        <c:when test="${empty m.email}">-</c:when>
                        <c:otherwise><c:out value="${m.email}"/></c:otherwise>
                    </c:choose>
                </td>
                <td>
                    <c:choose>
                        <c:when test="${m.active}">
                            <select class="sz-field sz-inline-select" data-member-duty="${m.id}" aria-label="修改 <c:out value='${m.realName}'/> 的职务">
                                <c:forEach items="${dutyOptions}" var="d">
                                    <option value="<c:out value='${d}'/>" ${d == m.duty ? 'selected' : ''}><c:out value="${d}"/></option>
                                </c:forEach>
                            </select>
                        </c:when>
                        <c:otherwise><c:out value="${m.duty}"/></c:otherwise>
                    </c:choose>
                </td>
                <td>
                    <div class="sz-member-state"><c:out value="${m.statusLabel}"/></div>
                    <div class="sz-member-substate"><c:out value="${m.userStatusLabel}"/></div>
                </td>
                <td class="sz-member-time"><fmt:formatDate value="${m.joinTime}" pattern="yyyy-MM-dd HH:mm" timeZone="Asia/Shanghai"/></td>
                <td class="sz-actions-column">
                    <c:choose>
                        <c:when test="${m.active}">
                            <button type="button" class="sz-button" data-member-remove="${m.id}">移出</button>
                        </c:when>
                        <c:otherwise>
                            <button type="button" class="sz-button" data-member-rejoin="${m.userId}">重新加入</button>
                        </c:otherwise>
                    </c:choose>
                </td>
            </tr>
        </c:forEach>
        <c:if test="${empty members}">
            <tr><td colspan="7" class="sz-state sz-state-empty">本单位还没有成员，用上面的选人框加入。</td></tr>
        </c:if>
        </tbody>
    </table>
    </div>

    <%-- 底部一行：左"已选 / 取消选择 / 批量移出"，右"共 N 位成员"，与四个列表页同一套 --%>
    <div class="sz-list-toolbar sz-member-toolbar">
        <div class="sz-list-selection">
            <span class="sz-selected-count" aria-live="polite">已选 <strong data-list-count>0</strong> 条</span>
            <button type="button" class="sz-button" data-list-clear disabled>取消选择</button>
            <button type="button" class="sz-button sz-button-danger" data-list-delete disabled>批量移出</button>
        </div>
        <span class="sz-member-total">共 <strong>${fn:length(members)}</strong> 位成员</span>
        <p class="sz-list-hint" data-list-delete-reason></p>
    </div>
    <div class="sz-list-feedback sz-alert" data-list-feedback role="status" aria-live="polite" hidden></div>

    <div class="sz-state sz-state-error" id="memberError" role="alert" hidden></div>
</section>
<script src="${ctx}/static/js/org-member.js?v=20261209e" defer></script>
<script src="${ctx}/static/js/list-ui.js?v=20261209e"></script>
