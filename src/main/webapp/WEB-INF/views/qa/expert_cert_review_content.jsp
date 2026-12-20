<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<link rel="stylesheet" href="${ctx}/static/css/m5-question.css">
<div class="m5-question">
<section class="sz-panel">
<c:if test="${not empty successMessage}">
    <p role="status"><c:out value="${successMessage}"/></p>
</c:if>
<p>本轮仅审核他人的待审申请，不提供自审、通过后修改、资格撤销及撤销角色入口。每轮审核后通知申请人，当前状态以申请页为准。</p>
<c:url var="review" value="/expert/cert/review"/>
<form method="get" action="${review}">
    <label for="status">认证状态</label>
    <select class="sz-field" id="status" name="status">
        <c:forEach items="${statusOptions}" var="option">
            <option value="${option.key}" ${status == option.key ? 'selected' : ''}><c:out value="${option.value}"/></option>
        </c:forEach>
    </select>
    <button class="sz-button" type="submit">筛选</button>
</form>
<div class="sz-table-scroll">
    <table class="sz-table">
        <thead>
            <tr>
                <th>申请编号</th>
                <th>申请人</th>
                <th>方向与简介</th>
                <th>状态</th>
                <th>审核</th>
            </tr>
        </thead>
        <tbody>
            <c:forEach items="${page.list}" var="item">
                <tr data-profile-id="${item.id}">
                    <td><c:out value="${item.id}"/></td>
                    <td><c:out value="${item.realName}"/></td>
                    <td><c:out value="${item.direction}"/><p class="m5-prose"><c:out value="${item.intro}"/></p></td>
                    <td><c:out value="${item.statusLabel}"/></td>
                    <td>
                        <c:if test="${item.certStatus == 'PENDING' and item.userId != loginUser.id}">
                            <c:url var="audit" value="/expert/cert/${item.id}/audit"/>
                            <form method="post" action="${audit}">
                                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                                <label>审核意见（驳回必填）<textarea class="sz-field" name="opinion" maxlength="500" rows="2"></textarea></label>
                                <button class="sz-button" name="decision" value="APPROVED" type="submit">通过并授予EXPERT</button>
                                <button class="sz-button" name="decision" value="REJECTED" type="submit">驳回</button>
                            </form>
                        </c:if>
                        <c:if test="${item.certStatus != 'PENDING' or item.userId == loginUser.id}">不可审核</c:if>
                    </td>
                </tr>
            </c:forEach>
            <c:if test="${empty page.list}">
                <tr><td colspan="5">暂无申请</td></tr>
            </c:if>
        </tbody>
    </table>
</div>
<p>共 ${page.total} 条，第 ${page.pageNum} / ${page.totalPages == 0 ? 1 : page.totalPages} 页</p>
<c:if test="${page.hasPrev}">
    <c:url var="prev" value="/expert/cert/review">
        <c:param name="status" value="${status}"/>
        <c:param name="pageNum" value="${page.pageNum-1}"/>
        <c:param name="pageSize" value="${page.pageSize}"/>
    </c:url>
    <a href="<c:out value='${prev}'/>">上一页</a>
</c:if>
<c:if test="${page.hasNext}">
    <c:url var="next" value="/expert/cert/review">
        <c:param name="status" value="${status}"/>
        <c:param name="pageNum" value="${page.pageNum+1}"/>
        <c:param name="pageSize" value="${page.pageSize}"/>
    </c:url>
    <a href="<c:out value='${next}'/>">下一页</a>
</c:if>
<p class="sz-state sz-state-error" role="alert" hidden>请求失败，请刷新后核对状态。</p>
<p class="sz-state sz-state-loading" role="status" hidden>正在加载…</p>
</section>
</div>
