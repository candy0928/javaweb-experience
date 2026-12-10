<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<link rel="stylesheet" href="${ctx}/static/css/m7-glance.css?v=20261210a">
<section class="sz-list-page">
    <c:if test="${not empty okMsg}"><p class="sz-alert sz-alert-success" role="status"><c:out value="${okMsg}"/></p></c:if>
    <c:if test="${not empty errMsg}"><p class="sz-alert sz-alert-danger" role="alert"><c:out value="${errMsg}"/></p></c:if>

    <form method="post" action="${ctx}/admin/science/save" class="sz-science-form">
        <c:if test="${not empty post}"><input type="hidden" name="id" value="${post.id}"></c:if>
        <label>标题
            <input type="text" name="title" required maxlength="200" value="<c:out value='${post.title}'/>" placeholder="科普文章标题">
        </label>
        <label>正文
            <textarea name="content" rows="18" required maxlength="20000" placeholder="正文内容"><c:out value="${post.content}"/></textarea>
        </label>
        <div class="sz-science-form-actions">
            <button type="submit" name="publish" value="0" class="sz-button">保存（待发布）</button>
            <button type="submit" name="publish" value="1" class="sz-button sz-button-primary">保存并发布</button>
            <a class="sz-button" href="${ctx}/admin/science/manage">返回列表</a>
        </div>
    </form>
</section>
