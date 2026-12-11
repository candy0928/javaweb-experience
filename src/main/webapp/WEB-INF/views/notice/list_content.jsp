<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="listBasePath" value="/notice/list" scope="request"/>
<h2 id="notices-heading" class="sz-visually-hidden">站内通知</h2>
<section class="sz-panel sz-list-ui" id="notice-list" aria-labelledby="notices-heading"
         data-list-ui data-can-delete="true"
         data-delete-url="${ctx}/notice/batchDelete"
         data-object-label="通知"
         data-delete-impact="删除后从默认视图移除，审计日志仍保留。"
         data-total="${page.total}" data-page-num="${page.pageNum}" data-page-size="${page.pageSize}">
    <header class="sz-panel-heading">
        <span class="sz-count">未读 <c:out value="${unreadCount}"/> 条 · 共 <c:out value="${page.total}"/> 条</span>
          <button type="button" class="sz-notice-read-all" data-notice-read-all>本页全部标为已读</button>
    </header>

    <jsp:include page="/WEB-INF/views/common/list-toolbar.jsp"><jsp:param name="part" value="selection"/></jsp:include>

    <c:set var="listFilterEnabled" value="${true}" scope="request"/>
    <c:set var="listKeywordLabel" value="标题或内容" scope="request"/>
    <c:set var="listStatusOptions" value="${statusOptions}" scope="request"/>
    <jsp:include page="/WEB-INF/views/common/list-toolbar.jsp"><jsp:param name="part" value="filters"/></jsp:include>

    <div class="sz-table-scroll">
        <table class="sz-table">
            <thead><tr>
                <th class="sz-check-column">选择</th>
                <th>类型</th><th>标题</th><th>内容</th><th>时间</th><th>状态</th><th class="sz-actions-column">操作</th>
            </tr></thead>
            <tbody>
            <c:forEach items="${page.list}" var="n">
                <tr>
                    <td><input type="checkbox" data-list-row value="${n.id}" aria-label="选择通知 ${n.id}"></td>
                    <td><c:out value="${n.bizTypeLabel}"/></td>
                    <td>
                        <details class="sz-notice-detail">
                            <summary><a class="sz-notice-open" href="${ctx}/notice/${n.id}/open"><c:out value="${n.title}"/></a></summary>
                            <p class="sz-notice-body"><c:out value="${n.content}"/></p>
                        </details>
                    </td>
                    <td class="sz-notice-preview"><c:out value="${n.content}"/></td>
                    <td class="sz-no-wrap"><fmt:formatDate value="${n.createTime}" pattern="yyyy-MM-dd HH:mm"/></td>
                    <td>
                        <c:choose>
                            <c:when test="${n.readFlag == 1}"><span class="sz-badge">已读</span></c:when>
                            <c:otherwise><span class="sz-badge sz-badge-danger">未读</span></c:otherwise>
                        </c:choose>
                    </td>
                        <td class="sz-actions-column">
                            <c:if test="${n.readFlag != 1}">
                                <button type="button" class="sz-notice-read" data-notice-read="${n.id}">标为已读</button>
                            </c:if>
                        </td>
                </tr>
            </c:forEach>
            <c:if test="${empty page.list}">
                <tr><td colspan="7"><div class="sz-state sz-state-empty">暂无通知</div></td></tr>
            </c:if>
            </tbody>
        </table>
    </div>

    <jsp:include page="/WEB-INF/views/common/list-toolbar.jsp">
        <jsp:param name="part" value="pager"/>
    </jsp:include>

<style>
.sz-notice-read, .sz-notice-read-all { border: 0; background: none; color: var(--color-primary); cursor: pointer; padding: 0; font-size: 14px; }
.sz-notice-read:hover, .sz-notice-read-all:hover { text-decoration: underline; }
.sz-notice-read-all { margin-left: 12px; font-size: 13px; }
.sz-notice-open { color: inherit; text-decoration: none; }
.sz-notice-open:hover { color: var(--color-primary); }
</style>
<script>
(function () {
    function mark(ids) {
        if (!ids.length) return;
        var body = new URLSearchParams();
        ids.forEach(function (id) { body.append('ids[]', id); });
        fetch('${ctx}/notice/read', {
            method: 'POST', credentials: 'same-origin',
            headers: {'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8', 'X-Requested-With': 'XMLHttpRequest'},
            body: body.toString()
        }).then(function (r) { return r.json(); })
          .then(function (data) {
              if (!data || data.code !== 0) throw new Error((data && data.message) || '标记失败');
              location.reload();
          }).catch(function (e) { alert(e.message || '标记失败，请刷新重试'); });
    }
    document.addEventListener('click', function (e) {
        var one = e.target.closest('[data-notice-read]');
        if (one) { mark([one.getAttribute('data-notice-read')]); return; }
        var all = e.target.closest('[data-notice-read-all]');
        if (all) {
            var ids = Array.prototype.slice.call(document.querySelectorAll('[data-list-row]')).map(function (c) { return c.value; });
            mark(ids);
        }
    });
})();
</script>
</section>
