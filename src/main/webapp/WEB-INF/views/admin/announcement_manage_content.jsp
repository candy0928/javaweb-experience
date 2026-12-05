<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<section class="sz-list-page">
    <header class="sz-page-heading">
        <div>
            <p class="sz-eyebrow">管理 · 内容</p>
            <h1>公告</h1>
        </div>
        <p class="sz-count">共 <c:out value="${total}"/> 条</p>
    </header>

    <c:if test="${not empty okMsg}"><p class="sz-alert sz-alert-success"><c:out value="${okMsg}"/></p></c:if>
    <c:if test="${not empty errMsg}"><p class="sz-alert sz-alert-danger"><c:out value="${errMsg}"/></p></c:if>
    <p class="sz-hint">发布后前台「<a href="${ctx}/announcements" target="_blank" rel="noopener">公告页</a>」立即出现；撤回后前台消失。</p>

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
        <table class="sz-table">
            <thead><tr><th>ID</th><th>标题</th><th>正文</th><th>状态</th><th>发布时间</th><th class="sz-actions-column">操作</th></tr></thead>
            <tbody>
            <c:forEach items="${rows}" var="r">
                <tr>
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
