<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<link rel="stylesheet" href="${ctx}/static/css/m5-question.css">
<div class="m5-question m5-question-list-page">
<c:if test="${not empty successMessage}">
    <p class="sz-alert sz-alert-info" role="status"><c:out value="${successMessage}"/></p>
</c:if>
<%-- 工作台只保留记录列表；提问走顶部导航的专家问答页或物种详情-专家求证 --%>
<c:if test="${false}">
    <section class="sz-panel">
        <h2>提出问题</h2>
        <p>提交后，管理员会为你安排专家。请勿填写无关的个人信息。</p>
        <c:url var="create" value="/expert/question/create"/>
        <form action="${create}" method="post" data-question-submit>
            <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
            <input type="hidden" name="formToken" value="<c:out value='${formToken}'/>">
            <label>标题<input class="sz-field" name="title" required maxlength="200"></label>
            <label>专业方向<input class="sz-field" name="direction" maxlength="50"></label>
            <label>背景说明<textarea class="sz-field" name="background" maxlength="4000" rows="4"></textarea></label>
            <button class="sz-button sz-button-primary" type="submit">提交问题</button>
            <span role="status" data-question-loading hidden>正在提交…</span>
        </form>
    </section>
</c:if>
<c:set var="listBasePath" value="/expert/question/list" scope="request"/>
<section id="m5-question-list" class="sz-panel sz-list-ui" data-list-ui data-object-label="专家问题"
         data-can-delete="false" data-delete-url="" data-delete-reason="当前不提供删除入口"
         data-total="${page.total}" data-page-num="${page.pageNum}" data-page-size="${page.pageSize}">
    <h2>问题列表</h2>
    <nav class="m2-tabs" aria-label="问题类型">
        <a class="<c:if test="${empty kind}">is-active</c:if>" href="${ctx}/expert/question/list?scope=${scope}&kind=">全部</a>
        <a class="<c:if test="${kind == 'IDENTIFY'}">is-active</c:if>" href="${ctx}/expert/question/list?scope=${scope}&kind=IDENTIFY">鉴定</a>
        <a class="<c:if test="${kind == 'QA'}">is-active</c:if>" href="${ctx}/expert/question/list?scope=${scope}&kind=QA">问答</a>
    </nav>
    <form action="${ctx}/expert/question/list" method="get" data-list-filter>
        <input type="hidden" name="kind" value="<c:out value='${kind}'/>">
        <label>范围
            <select class="sz-field" name="scope">
                <option value="mine" ${scope == 'mine' ? 'selected' : ''}>我的问题</option>
                <c:if test="${isExpert}">
                    <option value="assigned" ${scope == 'assigned' ? 'selected' : ''}>分派给我</option>
                </c:if>
                <c:if test="${canDispatch or canClose}">
                    <option value="manage" ${scope == 'manage' ? 'selected' : ''}>全部管理</option>
                </c:if>
            </select>
        </label>
        <label>状态
            <select class="sz-field" name="status">
                <option value="">全部</option>
                <c:forEach items="${statusOptions}" var="option">
                    <option value="${option.key}" ${status == option.key ? 'selected' : ''}><c:out value="${option.value}"/></option>
                </c:forEach>
            </select>
        </label>
        <button class="sz-button" type="submit">查询</button>
    </form>
    <jsp:include page="/WEB-INF/views/common/list-toolbar.jsp"/>
    <div class="sz-table-scroll">
        <table class="sz-table sz-question-table">
            <thead>
                <tr>
                    <th><input type="checkbox" data-list-all aria-label="选择本页"></th>
                    <th>问题编号</th>
                    <th>标题</th>
                    <th>状态</th>
                    <th>类型</th>
                    <th>受理专家</th>
                    <th>操作</th>
                </tr>
            </thead>
            <tbody>
                <c:forEach items="${page.list}" var="item">
                    <tr data-question-id="${item.id}">
                        <td><input type="checkbox" data-list-row value="${item.id}" aria-label="选择问题"></td>
                        <td><c:out value="${item.questionNo}"/></td>
                        <td>
                            <c:url var="detail" value="/expert/question/${item.id}"/>
                            <a href="${detail}"><c:out value="${item.title}"/></a>
                        </td>
                        <td><c:out value="${item.statusLabel}"/></td>
                        <td>
                            <span class="sz-badge">
                                <c:if test="${item.sourceType == 'IDENTIFY'}">鉴定</c:if>
                                <c:if test="${item.sourceType != 'IDENTIFY'}">问答</c:if>
                            </span>
                        </td>
                        <td><c:out value="${item.expertName}" default="待分派"/></td>
                        <td>
                            <c:choose>
                                <c:when test="${canDispatch and item.status == 'UNASSIGNED'}">
                                    <a class="sz-button sz-button-primary" href="${ctx}/expert/question/${item.id}#dispatch">分派</a>
                                </c:when>
                                <c:otherwise><span class="sz-hint">—</span></c:otherwise>
                            </c:choose>
                        </td>
                    </tr>
                </c:forEach>
                <c:if test="${empty page.list}">
                    <tr><td colspan="7" class="sz-state sz-state-empty">暂无符合条件的问题。</td></tr>
                </c:if>
            </tbody>
        </table>
    </div>
    <jsp:include page="/WEB-INF/views/common/list-toolbar.jsp">
        <jsp:param name="part" value="pager"/>
    </jsp:include>
    <div class="sz-state sz-state-error" role="alert" hidden data-list-error>加载失败，请刷新重试。</div>
    <div class="sz-state sz-state-loading" role="status" hidden data-list-loading>正在加载…</div>

</section>
<c:if test="${canAsk}">
    <p class="m5-question-ask"><a class="sz-text-link" href="${ctx}/expert/question/new">前去问问题 →</a></p>
</c:if>
<script src="${ctx}/static/js/m5-question.js?v=20261206b" defer></script>


</div>

<script>
(function () {
    // 状态/范围/类型下拉一旦变化立即提交筛选，避免选了但没点查询
    var form = document.querySelector('form[data-list-filter]');
    if (!form) return;
    form.querySelectorAll('select').forEach(function (select) {
        select.addEventListener('change', function () { form.submit(); });
    });
})();
</script>
