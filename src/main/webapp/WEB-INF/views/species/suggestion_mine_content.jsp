<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>

<c:if test="${submitted}"><p class="sz-alert sz-alert-info" role="status">建议已提交，等待管理员审核。</p></c:if>

<c:if test="${canSuggest}">
<section class="sz-panel">
    <h2>提交一条建议</h2>
    <p class="m2-muted">选择一个物种、要补充或修正的字段，写明建议内容与依据；管理员审核通过后写入物种档案。</p>
    <form method="post" action="${ctx}/expert/suggestion" class="m2-form">
        <input type="hidden" name="csrfToken" value="${csrfToken}">
        <label>物种
            <input class="sz-field" name="speciesName" list="speciesOptions" required
                   placeholder="输入中文名或学名，如：银杏 / Ginkgo biloba" autocomplete="off">
            <datalist id="speciesOptions">
                <c:forEach items="${species}" var="s">
                    <option value="<c:out value='${s.nameCn}'/>"><c:if test="${not empty s.nameLatin}"><c:out value="${s.nameLatin}"/></c:if></option>
                    <c:if test="${not empty s.nameLatin}"><option value="<c:out value='${s.nameCn}'/> · <c:out value='${s.nameLatin}'/>"></option></c:if>
                </c:forEach>
            </datalist>
            <small class="m2-muted">可自己输入名称（与图鉴中的中文名或学名一致即可）；输入时会出现候选。</small>
        </label>
        <label>字段
            <select class="sz-field" name="fieldCode" required>
                <c:forEach items="${fields}" var="f"><option value="${f.key}"><c:out value="${f.value}"/></option></c:forEach>
            </select>
        </label>
        <label>建议内容<textarea class="sz-field" name="suggestedValue" rows="5" maxlength="4000" required placeholder="建议改成什么，写清楚具体内容"></textarea></label>
        <label>依据说明<textarea class="sz-field" name="reason" rows="3" maxlength="500" required placeholder="依据哪份资料/哪次观察，不少于 5 个字"></textarea></label>
        <button class="sz-button sz-button-primary" type="submit">提交建议</button>
    </form>
</section>
</c:if>
<c:if test="${not canSuggest}"><p class="sz-alert sz-alert-info">当前账号没有提交物种建议的权限（需要专家身份与 SPECIES_SUGGEST 功能位）。</p></c:if>

<section class="sz-panel">
    <h2>我的建议</h2>
    <form method="get" action="${ctx}/expert/suggestion" class="m2-actions">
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
    <div class="m2-table-scroll">
        <table class="sz-table">
            <thead><tr><th>编号</th><th>物种</th><th>字段</th><th>建议内容</th><th>状态</th><th>审核意见</th><th>提交时间</th></tr></thead>
            <tbody>
            <c:forEach items="${list}" var="r">
                <tr>
                    <td>#${r.id}</td>
                    <td><c:out value="${r.speciesName}"/></td>
                    <td><c:out value="${r.fieldLabel}"/></td>
                    <td class="m2-clamp"><c:out value="${r.suggestedValue}"/></td>
                    <td><span class="sz-badge"><c:out value="${r.statusLabel}"/></span></td>
                    <td><c:out value="${r.reviewNote}" default="—"/></td>
                    <td class="m2-nowrap"><fmt:formatDate value="${r.createTime}" pattern="MM-dd HH:mm" timeZone="Asia/Shanghai"/></td>
                </tr>
            </c:forEach>
            <c:if test="${empty list}"><tr><td colspan="7"><div class="sz-state sz-state-empty">还没有提交过建议。</div></td></tr></c:if>
            </tbody>
        </table>
    </div>
    <p class="m2-muted">共 ${total} 条，第 ${pageNum} 页。</p>
</section>
