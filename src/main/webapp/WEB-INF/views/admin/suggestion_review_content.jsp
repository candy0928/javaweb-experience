<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>

<section class="sz-panel">
    <h2>物种建议审核</h2>
    <form method="get" action="${ctx}/admin/suggestion/list" class="m2-actions">
        <label>状态
            <select class="sz-field" name="status" onchange="this.form.submit()">
                <option value="">全部</option>
                <option value="PENDING" <c:if test="${status == 'PENDING'}">selected</c:if>>待审核</option>
                <option value="APPROVED" <c:if test="${status == 'APPROVED'}">selected</c:if>>已采纳</option>
                <option value="REJECTED" <c:if test="${status == 'REJECTED'}">selected</c:if>>未采纳</option>
            </select>
        </label>
        <input type="hidden" name="pageSize" value="${pageSize}">
        <noscript><button class="sz-button" type="submit">查询</button></noscript>
    </form>

    <c:forEach items="${list}" var="r">
        <article class="sz-panel" style="background:var(--color-soft);margin-top:14px">
            <p class="sz-eyebrow">#${r.id} · <c:out value="${r.expertName}"/> 提交 · <fmt:formatDate value="${r.createTime}" pattern="yyyy-MM-dd HH:mm" timeZone="Asia/Shanghai"/></p>
            <h3><c:out value="${r.speciesName}"/> · <c:out value="${r.fieldLabel}"/></h3>
            <p><strong>建议内容：</strong><c:out value="${r.suggestedValue}"/></p>
            <p><strong>依据：</strong><c:out value="${r.reason}"/></p>
            <p><strong>状态：</strong><c:out value="${r.statusLabel}"/>
                <c:if test="${not empty r.reviewNote}"> · 审核意见：<c:out value="${r.reviewNote}"/></c:if>
            </p>
            <c:if test="${canReview and r.status == 'PENDING'}">
                <form method="post" action="${ctx}/admin/suggestion/${r.id}/review" class="m2-actions">
                    <input type="hidden" name="csrfToken" value="${csrfToken}">
                    <label>审核意见<input class="sz-field" name="note" maxlength="500" placeholder="采纳可不填，驳回必填"></label>
                    <button class="sz-button sz-button-primary" type="submit" name="decision" value="approve">采纳并更新档案</button>
                    <button class="sz-button" type="submit" name="decision" value="reject">驳回</button>
                </form>
            </c:if>
        </article>
    </c:forEach>
    <c:if test="${empty list}"><div class="sz-state sz-state-empty">当前没有符合条件的建议。</div></c:if>
    <p class="m2-muted" style="margin-top:12px">共 ${total} 条。</p>
</section>
