<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>我的问答会话 · 森知</title><link rel="stylesheet" href="${ctx}/static/css/app.css"></head>
<body>
<header class="topbar"><h1>智能问答 · 我的会话</h1><p>当前用户：<c:out value="${loginUser.realName}"/> · <a href="${ctx}/home">返回首页</a></p></header>
<main class="container">
<p>支持模拟问答与历史记录；点击会话标题进入。未接入真实大模型。</p>
<c:if test="${not empty successMessage}"><p class="alert-info" role="status"><c:out value="${successMessage}"/></p></c:if>
<c:if test="${not empty errorMessage}"><p class="alert-error" role="alert"><c:out value="${errorMessage}"/></p></c:if>
<form class="form-card" action="${ctx}/qa/session/create" method="post" id="create-form">
<input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
<label for="title">会话标题</label><input id="title" name="title" maxlength="200" placeholder="留空则使用“新会话”">
<button type="submit" id="create-button">新建会话</button><span id="loading" role="status" hidden>正在保存…</span>
</form>
<c:forEach items="${workbenchMenus}" var="menu"><c:if test="${menu.key == 'expertQ' and menu.allowed}"><c:url var="questionUrl" value="${menu.path}"/><p><a href="${questionUrl}">我的专家问题</a></p></c:if></c:forEach>
<c:url var="certUrl" value="/expert/cert/mine"/><p><a href="${certUrl}">我的专家认证</a></p>
<h2>已保存的会话</h2>
<c:url var="listUrl" value="/qa/session/list"/>
<form method="get" action="${listUrl}"><label for="keyword">标题关键词</label>
<input id="keyword" name="keyword" maxlength="200" value="<c:out value='${keyword}'/>">
<input type="hidden" name="pageSize" value="${page.pageSize}"><button type="submit">查询</button></form>
<table class="table"><thead><tr><th>会话编号</th><th>标题</th><th>创建时间</th></tr></thead><tbody>
<c:forEach items="${page.list}" var="item"><tr><td><c:out value="${item.id}"/></td>
<td><c:url var="detailUrl" value="/qa/session/${item.id}"/><a href="${detailUrl}"><c:out value="${item.title}"/></a></td><td><fmt:formatDate value="${item.createTime}" pattern="yyyy-MM-dd HH:mm:ss"/></td></tr></c:forEach>
<c:if test="${empty page.list}"><tr><td colspan="3">暂无会话，点击“新建会话”开始。</td></tr></c:if>
</tbody></table>
<p>共 <c:out value="${page.total}"/> 条，第 <c:out value="${page.pageNum}"/> / <c:out value="${page.totalPages == 0 ? 1 : page.totalPages}"/> 页</p>
<form method="get" action="${ctx}/qa/session/list"><label for="size">每页</label><input type="hidden" name="keyword" value="<c:out value='${keyword}'/>"><select id="size" name="pageSize">
<c:forEach items="${pageSizes}" var="size"><option value="${size}" ${page.pageSize == size ? 'selected' : ''}>${size}</option></c:forEach>
</select><button type="submit">切换</button></form>
<c:if test="${page.hasPrev}"><c:url var="prevUrl" value="/qa/session/list"><c:param name="pageNum" value="${page.pageNum-1}"/><c:param name="pageSize" value="${page.pageSize}"/><c:param name="keyword" value="${keyword}"/></c:url><a href="<c:out value='${prevUrl}'/>">上一页</a></c:if>
<c:if test="${page.hasNext}"><c:url var="nextUrl" value="/qa/session/list"><c:param name="pageNum" value="${page.pageNum+1}"/><c:param name="pageSize" value="${page.pageSize}"/><c:param name="keyword" value="${keyword}"/></c:url><a href="<c:out value='${nextUrl}'/>">下一页</a></c:if>
</main>
<script>document.getElementById('create-form').addEventListener('submit',function(){document.getElementById('create-button').disabled=true;document.getElementById('loading').hidden=false;});</script>
</body></html>
