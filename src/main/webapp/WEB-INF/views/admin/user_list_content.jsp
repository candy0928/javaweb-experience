<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:if test="${not empty okMsg}"><div class="sz-alert sz-alert-info" role="status"><c:out value="${okMsg}"/></div></c:if>
<c:if test="${not empty errMsg}"><div class="sz-alert sz-alert-error" role="alert"><c:out value="${errMsg}"/></div></c:if>
<c:set var="listBasePath" value="/admin/user/list" scope="request"/>
<section class="sz-panel sz-list-ui" id="account-list" aria-labelledby="account-list-title"
         data-list-ui data-object-label="账号" data-can-delete="false"
         data-delete-reason="账号通过启用或禁用管理，当前未提供删除接口。"
         data-total="${page.total}" data-page-num="${page.pageNum}" data-page-size="${page.pageSize}">
    <header class="sz-panel-heading">
        <h2 id="account-list-title">全部账号</h2>
        <span class="sz-count">共 <c:out value="${page.total}"/> 个账号</span>
    </header>
    <jsp:include page="/WEB-INF/views/common/list-toolbar.jsp"/>

    <%-- 关键词查询 + 状态筛选（任务书 8(4)：列表需支持关键词与条件筛选） --%>
    <form class="sz-list-filters" method="get" action="${ctx}/admin/user/list" role="search">
        <label class="sz-search-label" for="user-keyword">账号或姓名</label>
        <input id="user-keyword" class="sz-field" type="text" name="keyword" maxlength="50"
               value="<c:out value='${keyword}'/>">
        <label class="sz-search-label" for="user-status">状态</label>
        <select id="user-status" class="sz-field" name="status">
            <option value="">全部</option>
            <c:forEach items="${statusOptions}" var="e">
                <option value="${e.key}"<c:if test="${status == e.key}"> selected</c:if>><c:out value="${e.value}"/></option>
            </c:forEach>
        </select>
        <input type="hidden" name="pageSize" value="${page.pageSize}">
        <button type="submit" class="sz-button">查询</button>
        <a class="sz-button" href="${ctx}/admin/user/list">重置</a>
    </form>
    <%-- 当前同步渲染；状态容器供后续异步列表接入。 --%>
    <div class="sz-state sz-state-loading" role="status" hidden>正在加载账号列表…</div>
    <div class="sz-state sz-state-error" role="alert" hidden>列表加载失败，请刷新页面重试。</div>
    <div class="sz-table-scroll" role="region" aria-label="账号列表，可横向滚动" tabindex="0">
        <table class="sz-table">
            <thead><tr>
                <th class="sz-check-column"><input type="checkbox" data-list-all disabled aria-label="全选本页"></th>
                <th>ID</th><th>账号</th><th>姓名</th><th>角色</th><th>状态</th><th>最后登录</th><th class="sz-actions-column">操作</th>
            </tr></thead>
            <tbody>
            <c:forEach items="${page.list}" var="u">
                <tr>
                    <td><input type="checkbox" data-list-row value="${u.id}" aria-label="选择账号编号${u.id}"></td>
                    <td class="sz-account-id"><c:out value="${u.id}"/></td>
                    <td class="sz-account-name"><c:out value="${u.account}"/></td>
                    <td><c:out value="${u.realName}"/></td>
                    <td><c:out value="${u.roleNames}"/></td>
                    <td><span class="sz-badge ${u.status == 'ENABLED' ? 'sz-badge-success' : 'sz-badge-danger'}"><c:out value="${u.statusLabel}"/></span></td>
                    <td class="sz-no-wrap">
                        <c:choose>
                            <c:when test="${not empty u.lastLoginTime}"><fmt:formatDate value="${u.lastLoginTime}" pattern="yyyy-MM-dd HH:mm" timeZone="Asia/Shanghai"/></c:when>
                            <c:otherwise><span class="sz-count">尚未登录</span></c:otherwise>
                        </c:choose>
                    </td>
                    <td>
                        <%-- 非超管不得操作超管账号：按钮置灰并说明原因（后端同样会拦） --%>
                        <c:choose>
                            <c:when test="${u.isSuper == 1 and not workbenchPermissions['SUPER_ADMIN']}">
                                <button type="button" class="sz-button" disabled
                                        title="只有超级管理员可以操作超级管理员账号">授权</button>
                                <button type="button" class="sz-button" disabled
                                        title="只有超级管理员可以操作超级管理员账号">禁用</button>
                            </c:when>
                            <c:otherwise>
                                <a class="sz-button" href="${ctx}/admin/user/role?id=${u.id}"
                                   title="分配或撤销该账号的角色">授权</a>
                                <c:choose>
                                    <c:when test="${u.id == loginUser.id}"><button type="button" class="sz-button" disabled title="不能禁用自己的账号">当前账号</button></c:when>
                                    <c:otherwise>
                                        <form method="post" action="${ctx}/admin/user/status" class="sz-inline-form" onsubmit="return confirm('确定更改此账号的启用状态？')">
                                            <input type="hidden" name="id" value="<c:out value='${u.id}'/>">
                                            <c:choose>
                                                <c:when test="${u.status == 'ENABLED'}">
                                                    <input type="hidden" name="status" value="DISABLED">
                                                    <button type="submit" class="sz-button sz-button-danger">禁用</button>
                                                </c:when>
                                                <c:otherwise>
                                                    <input type="hidden" name="status" value="ENABLED">
                                                    <button type="submit" class="sz-button">启用</button>
                                                </c:otherwise>
                                            </c:choose>
                                        </form>
                                    </c:otherwise>
                                </c:choose>
                            </c:otherwise>
                        </c:choose>
                    </td>
                </tr>
            </c:forEach>
            <c:if test="${empty page.list}"><tr><td colspan="8"><div class="sz-state sz-state-empty">暂无账号数据</div></td></tr></c:if>
            </tbody>
        </table>
    </div>
    <jsp:include page="/WEB-INF/views/common/list-toolbar.jsp">
        <jsp:param name="part" value="pager"/>
    </jsp:include>
</section>
