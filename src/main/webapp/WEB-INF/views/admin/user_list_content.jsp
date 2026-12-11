<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<link rel="stylesheet" href="${ctx}/static/css/m7-glance.css?v=20261211a">
<c:if test="${not empty okMsg}"><div class="sz-alert sz-alert-info" role="status"><c:out value="${okMsg}"/></div></c:if>
<c:if test="${not empty errMsg}"><div class="sz-alert sz-alert-error" role="alert"><c:out value="${errMsg}"/></div></c:if>
<c:set var="listBasePath" value="/admin/user/list" scope="request"/>
<h2 id="account-list-title" class="sz-visually-hidden">全部账号</h2>
<section class="sz-list-page sz-list-ui" id="account-list" aria-labelledby="account-list-title"
         data-list-ui data-object-label="账号" data-can-delete="false"
         data-delete-reason="账号通过启用或禁用管理，当前未提供删除接口。"
         data-total="${page.total}" data-page-num="${page.pageNum}" data-page-size="${page.pageSize}">
      <div class="sz-list-toolbar" id="user-batch-toolbar">
          <div class="sz-list-selection">
              <label class="sz-checkbox-label"><input type="checkbox" id="user-check-all">全选本页</label>
              <span class="sz-selected-count" aria-live="polite">已选 <strong id="user-selected-count">0</strong> 条</span>
              <button type="button" class="sz-button" id="user-clear" disabled>取消选择</button>
          </div>
          <div class="sz-list-actions">
              <button type="button" class="sz-button" id="user-batch-disable" disabled>批量禁用</button>
              <button type="button" class="sz-button" id="user-batch-enable" disabled>批量恢复</button>
          </div>
          <p class="sz-list-hint">账号不提供删除，只做启用/禁用；禁用后该账号下一次请求即失效。</p>
      </div>


    <c:set var="listFilterEnabled" value="${true}" scope="request"/>
    <c:set var="listKeywordLabel" value="账号或姓名" scope="request"/>
    <c:set var="listStatusOptions" value="${statusOptions}" scope="request"/>
    <jsp:include page="/WEB-INF/views/common/list-toolbar.jsp"><jsp:param name="part" value="filters"/></jsp:include>
    <%-- 当前同步渲染；状态容器供后续异步列表接入。 --%>
    <div class="sz-state sz-state-loading" role="status" hidden>正在加载账号列表…</div>
    <div class="sz-state sz-state-error" role="alert" hidden>列表加载失败，请刷新页面重试。</div>
    <div class="sz-table-scroll" role="region" aria-label="账号列表，可横向滚动" tabindex="0">
        <table class="sz-table sz-wide-table sz-user-table">
            <thead><tr>
                <th class="sz-check-column">选择</th><th>ID</th><th>账号</th><th>姓名</th><th>角色</th><th>状态</th><th>最后登录</th><th class="sz-actions-column">操作</th>
            </tr></thead>
            <tbody>
            <c:forEach items="${page.list}" var="u">
                <tr>
                    <td><input type="checkbox" class="user-row-check" value="${u.id}" aria-label="选择账号 ${u.id}"></td>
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

<script>
(function () {
    var toolbar = document.getElementById('user-batch-toolbar');
    if (!toolbar) return;
    var checks = function () { return Array.prototype.slice.call(document.querySelectorAll('.user-row-check')); };
    var all = document.getElementById('user-check-all');
    var count = document.getElementById('user-selected-count');
    var clear = document.getElementById('user-clear');
    var disableBtn = document.getElementById('user-batch-disable');
    var enableBtn = document.getElementById('user-batch-enable');
    function selected() { return checks().filter(function (c) { return c.checked; }).map(function (c) { return c.value; }); }
    function sync() {
        var ids = selected();
        count.textContent = ids.length;
        clear.disabled = ids.length === 0;
        disableBtn.disabled = ids.length === 0;
        enableBtn.disabled = ids.length === 0;
        all.checked = checks().length > 0 && ids.length === checks().length;
        all.indeterminate = ids.length > 0 && ids.length < checks().length;
    }
    all.addEventListener('change', function () { checks().forEach(function (c) { c.checked = all.checked; }); sync(); });
    checks().forEach(function (c) { c.addEventListener('change', sync); });
    clear.addEventListener('click', function () { checks().forEach(function (c) { c.checked = false; }); sync(); });
    function submit(status, label) {
        var ids = selected();
        if (!ids.length) return;
        if (!window.confirm('确定' + label + ' ' + ids.length + ' 个账号吗？')) return;
        var body = new URLSearchParams();
        ids.forEach(function (id) { body.append('ids[]', id); });
        body.append('status', status);
        [disableBtn, enableBtn].forEach(function (b) { b.disabled = true; });
        fetch('${ctx}/admin/user/batchStatus', {method: 'POST', credentials: 'same-origin',
            headers: {'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8', 'X-Requested-With': 'XMLHttpRequest'},
            body: body.toString()})
            .then(function (r) { return r.json(); })
            .then(function (data) {
                if (!data || data.code !== 0) throw new Error((data && data.message) || '操作未完成');
                var d = data.data || {};
                alert('处理完成：成功 ' + (d.successCount || 0) + ' 条，失败 ' + ((d.failList || []).length) + ' 条。');
                location.reload();
            })
            .catch(function (e) { alert(e.message || '操作失败，请刷新核实'); sync(); });
    }
    disableBtn.addEventListener('click', function () { submit('DISABLED', '禁用'); });
    enableBtn.addEventListener('click', function () { submit('ENABLED', '恢复'); });
    sync();
})();
</script>
</section>
