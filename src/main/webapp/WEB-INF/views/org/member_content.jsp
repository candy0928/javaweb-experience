<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<link rel="stylesheet" href="${ctx}/static/css/m7-glance.css?v=20261208f">
<section class="sz-panel sz-list-ui" id="org-member"
         data-ctx="${ctx}"
         data-org-id="${org.id}"
         data-save-url="${ctx}/api/org/member/save"
         data-duty-url="${ctx}/api/org/member/duty"
         data-remove-url="${ctx}/api/org/member/remove"
         data-candidates-url="${ctx}/api/org/member/candidates">

    <header class="sz-panel-heading">
        <div class="sz-heading-title">
            <h2><c:out value="${org.orgName}"/> · 成员（<c:out value="${org.orgCode}"/>）</h2>
            <%-- 职务口径、在岗约束、选人范围这三条只在操作前需要看一眼，收进 ⓘ --%>
            <details class="sz-tip">
                <summary aria-label="成员规则说明">i</summary>
                <div class="sz-tip-body">
                    <p>职务只影响展示与统计，<b>不授予系统权限</b>，权限来自角色授权。</p>
                    <p>单位必须始终保留一位在岗「单位管理者」，最后一位不能移出或改职务。</p>
                    <p>选人框只列<b>当前未在别的单位在岗</b>的账号；已在其他单位的人要先在原单位移出。</p>
                </div>
            </details>
        </div>
        <a class="sz-button" href="${ctx}/admin/org/list">返回单位列表</a>
    </header>

    <%-- 加入成员：选人 + 选职务，选人列表由 /api/org/member/candidates 提供 --%>
    <div class="sz-member-add">
        <label class="sz-field-label">按账号 / 姓名搜索
            <input class="sz-field" id="memberKeyword" type="text" placeholder="例如 worker01 或 王林" autocomplete="off">
        </label>
        <label class="sz-field-label">选择用户
            <select class="sz-field" id="memberCandidate">
                <option value="">加载中…</option>
            </select>
        </label>        <label class="sz-field-label">职务
            <select class="sz-field" id="memberDuty">
                <c:forEach items="${dutyOptions}" var="d">
                    <option value="<c:out value='${d}'/>"><c:out value="${d}"/></option>
                </c:forEach>
            </select>
        </label>
        <button type="button" class="sz-button sz-button-primary" id="btnAddMember">加入本单位</button>
    </div>

    <div class="sz-table-scroll" role="region" aria-label="成员列表，可横向滚动" tabindex="0">
        <table class="sz-table sz-wide-table">
            <thead>
            <tr>
                <th>姓名</th>
                <th>账号</th>
                <th>邮箱</th>
                <th>职务</th>
                <th>在岗状态</th>
                <th>账号状态</th>
                <th>加入时间</th>
                <th class="sz-actions-column">操作</th>
            </tr>
            </thead>
            <tbody>
            <c:forEach items="${members}" var="m">
                <tr data-member-id="${m.id}" data-user-id="${m.userId}">
                    <td><c:out value="${m.realName}"/></td>
                    <td><code><c:out value="${m.account}"/></code></td>
                    <td>
                        <c:choose>
                            <c:when test="${empty m.email}">-</c:when>
                            <c:otherwise><c:out value="${m.email}"/></c:otherwise>
                        </c:choose>
                    </td>
                    <td>
                        <c:choose>
                            <c:when test="${m.active}">
                                <select class="sz-field sz-inline-select" data-member-duty="${m.id}">
                                    <c:forEach items="${dutyOptions}" var="d">
                                        <option value="<c:out value='${d}'/>" ${d == m.duty ? 'selected' : ''}><c:out value="${d}"/></option>
                                    </c:forEach>
                                </select>
                            </c:when>
                            <c:otherwise><c:out value="${m.duty}"/></c:otherwise>
                        </c:choose>
                    </td>
                    <td><c:out value="${m.statusLabel}"/></td>
                    <td>
                        <c:out value="${m.userStatusLabel}"/>
                        <c:if test="${m.userStatus == 'DISABLED'}">
                            <div class="sz-count">账号已被禁用，无法登录</div>
                        </c:if>
                    </td>
                    <td><fmt:formatDate value="${m.joinTime}" pattern="yyyy-MM-dd HH:mm" timeZone="Asia/Shanghai"/></td>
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
                <tr><td colspan="8" class="sz-state sz-state-empty">暂无成员</td></tr>
            </c:if>
            </tbody>
        </table>
    </div>

    <div class="sz-state sz-state-error" id="memberError" role="alert" hidden></div>
</section>
