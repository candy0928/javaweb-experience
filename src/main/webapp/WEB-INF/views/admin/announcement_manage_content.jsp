<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<link rel="stylesheet" href="${ctx}/static/css/m7-glance.css?v=20261210a">

      <jsp:include page="/WEB-INF/views/common/list-toolbar.jsp"><jsp:param name="part" value="selection"/></jsp:include>

<section class="sz-list-page sz-list-ui" data-list-ui data-can-delete="true"
           data-delete-url="${ctx}/admin/announcement/batchDelete" data-object-label="公告"
           data-delete-impact="删除后公告从列表移除，历史操作日志保留。"
           data-total="${rows.size()}" data-page-num="1" data-page-size="20">
      <jsp:include page="/WEB-INF/views/common/list-toolbar.jsp"><jsp:param name="part" value="selection"/></jsp:include>
    <c:if test="${not empty okMsg}"><p class="sz-alert sz-alert-success"><c:out value="${okMsg}"/></p></c:if>
    <c:if test="${not empty errMsg}"><p class="sz-alert sz-alert-danger"><c:out value="${errMsg}"/></p></c:if>
    <details class="sz-panel" style="padding:16px 18px;margin-bottom:18px">
        <summary style="cursor:pointer;font-weight:600">新建公告</summary>
        <form class="sz-form" method="post" action="${ctx}/admin/announcement/save" style="margin-top:14px">
            <label class="sz-field">
                <span>标题 <em>*</em></span>
                <input type="text" name="title" required maxlength="120">
            </label>
            <label class="sz-field">
                <span>正文 <em>*</em></span>
                <textarea name="content" rows="5" required maxlength="5000"></textarea>
            </label>
            <label class="sz-field">
                <span>状态</span>
                <select name="status">
                    <option value="DRAFT">草稿</option>
                    <option value="PUBLISHED">发布</option>
                </select>
            </label>
            <div class="sz-form-actions">
                <button type="submit" class="sz-button sz-button-primary">保存</button>
            </div>
        </form>
    </details>

    <div class="sz-table-scroll" role="region" aria-label="公告列表" tabindex="0">
        <table class="sz-table sz-wide-table sz-ann-table">
            <thead><tr><th class="sz-check-column">选择</th><th>ID</th><th>标题</th><th>正文</th><th>状态</th><th>发布时间</th><th class="sz-actions-column">操作</th></tr></thead>
            <tbody>
            <c:forEach items="${rows}" var="r">
                <tr>
                    <td><input type="checkbox" data-list-row value="${r.id}" aria-label="选择公告 ${r.id}"></td>
                      <td><c:out value="${r.id}"/></td>
                    <td><strong><c:out value="${r.title}"/></strong></td>
                    <td class="sz-cell-wrap"><c:out value="${r.content}"/></td>
                    <td>
                        <c:choose>
                            <c:when test="${r.status eq 'PUBLISHED'}"><span class="sz-badge sz-badge-success">已发布</span></c:when>
                            <c:when test="${r.status eq 'OFFLINE'}"><span class="sz-badge">已撤回</span></c:when>
                            <c:otherwise><span class="sz-badge">草稿</span></c:otherwise>
                        </c:choose>
                    </td>
                    <td><c:out value="${r.publishTime}"/></td>
                    <td class="sz-actions-column">
                        <form method="post" action="${ctx}/admin/announcement/status" style="display:inline">
                            <input type="hidden" name="id" value="${r.id}">
                            <input type="hidden" name="status" value="${r.status eq 'PUBLISHED' ? 'OFFLINE' : 'PUBLISHED'}">
                            <button class="sz-button" type="submit"><c:out value="${r.status eq 'PUBLISHED' ? '撤回' : '发布'}"/></button>
                        </form>
                        <form method="post" action="${ctx}/admin/announcement/remove" style="display:inline">
                            <input type="hidden" name="id" value="${r.id}">
                            <button class="sz-button sz-button-danger" type="submit">删除</button>
                        </form>
                    </td>
                </tr>
            </c:forEach>
            <c:if test="${empty rows}">
                <tr><td colspan="6" class="sz-state sz-state-empty">还没有公告，展开上方「新建公告」写一条</td></tr>
            </c:if>
            </tbody>
        </table>
    </div>
</section>
