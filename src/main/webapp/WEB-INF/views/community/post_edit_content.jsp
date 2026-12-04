<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>

<c:url var="listUrl" value="/community/post/mine"/>
<c:url var="saveUrl" value="/community/post/save"/>
<jsp:include page="community_styles.jsp"/>

<section class="sz-panel sz-module-content sz-form-editor">
    <jsp:include page="community_navigation.jsp"/>
    <h1><c:out value="${editorTitle}"/></h1>
    <c:if test="${canViewOwned}"><p><a href="<c:out value='${listUrl}'/>">返回我的帖子</a></p></c:if>
    <c:if test="${correcting and not empty rejectionOpinion}">
        <p>最近一次退回原因：<c:out value="${rejectionOpinion}"/></p>
    </c:if>
    <c:if test="${not empty error}">
        <p class="alert-error" role="alert"><c:out value="${error}"/></p>
    </c:if>
    <form class="form-card" method="post" action="<c:out value="${saveUrl}"/>">
        <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
        <c:if test="${not empty draft.id}"><input type="hidden" name="id" value="<c:out value='${draft.id}'/>"></c:if>
        <label for="category">分类</label>
        <select id="category" name="category" required>
            <option value="">请选择分类</option>
            <c:forEach items="${categories}" var="category">
                <option value="<c:out value="${category.key}"/>"<c:if test="${draft.category eq category.key}"> selected</c:if>><c:out value="${category.value}"/></option>
            </c:forEach>
        </select>
        <label for="title">标题（最多 200 个字符）</label>
        <input id="title" name="title" type="text" value="<c:out value="${draft.title}"/>" required>
        <label for="content">正文</label>
        <textarea id="content" name="content" rows="8" class="sz-editor-text" required><c:out value="${draft.content}"/></textarea>
        <button type="submit"><c:out value="${correcting ? '保存补正' : '保存草稿'}"/></button>
    </form>
    <c:if test="${not empty draft.id}">
        <c:url var="submitUrl" value="/community/post/${draft.id}/submit"/>
        <form method="post" action="<c:out value='${submitUrl}'/>">
            <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
            <button type="submit"><c:out value="${correcting ? '将已保存内容重新送审' : '提交已保存的草稿审核'}"/></button>
        </form>
    </c:if>
</section>
