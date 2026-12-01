<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:url var="cssUrl" value="/static/css/app.css"/>
<c:url var="listUrl" value="/community/post/list"/>
<c:url var="saveUrl" value="/community/post/save"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>新建帖子 · 森知平台</title>
    <link rel="stylesheet" href="<c:out value="${cssUrl}"/>">
</head>
<body>
<header class="topbar">
    <strong>森知平台</strong>
    <span class="spacer"></span>
    <a href="<c:out value="${listUrl}"/>">我的帖子</a>
</header>
<main class="container">
    <h1>新建帖子</h1>
    <c:if test="${not empty error}">
        <p class="alert-error" role="alert"><c:out value="${error}"/></p>
    </c:if>
    <form class="form-card" method="post" action="<c:out value="${saveUrl}"/>">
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
        <textarea id="content" name="content" rows="8" style="width: 100%; resize: vertical;" required><c:out value="${draft.content}"/></textarea>
        <button type="submit">保存草稿</button>
    </form>
</main>
</body>
</html>
