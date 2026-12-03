<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html><html lang="zh-CN"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>我的文件 · 森知</title><link rel="stylesheet" href="${ctx}/static/css/app.css">
<script defer src="${ctx}/static/js/identify/file_upload.js"></script></head><body>
<header class="topbar"><strong>森知平台</strong><span class="badge">文件上传</span><span class="spacer"></span>
<span><c:out value="${loginUser.realName}"/></span><a href="${ctx}/home">首页</a><a href="${ctx}/logout">退出</a></header>
<main class="container" id="m2-file-list" data-list-ui data-can-delete="false" data-delete-url="" data-object-label="文件" data-delete-reason="文件第一轮仅允许解绑，不开放删除本体"><h1>我的文件</h1><p class="hint">支持 JPG、JPEG、PNG。单文件最大20MB（<c:out value="${maxImageBytes}"/>字节）。音频支持 MP3、WAV，单文件最大10MB（10485760字节）。文件仅本人可访问，上传不进行识别。</p>
<form id="m2Upload" method="post" enctype="multipart/form-data" action="${ctx}/api/file/upload" data-list-url="${ctx}/identify/file/list" data-limit="${maxImageBytes}">
<input type="hidden" id="m2Csrf" value="<c:out value='${uploadCsrf}'/>">
<label for="m2Image">选择文件</label><input id="m2Image" name="file" type="file" accept=".jpg,.jpeg,.png,.mp3,.wav,image/jpeg,image/png,audio/mpeg,audio/wav,audio/x-wav" required>
<button type="submit" id="m2Submit">上传文件</button><progress id="m2Progress" value="0" max="100" hidden></progress>
<p id="m2Message" role="status" aria-live="polite">请选择一个图片或音频文件。</p><noscript>请启用JavaScript后上传。</noscript></form>
<c:if test="${not empty error}"><div class="alert-error" role="alert"><c:out value="${error}"/></div></c:if>
<c:if test="${empty error}"><table class="table"><thead><tr><th>编号</th><th>原始文件名</th><th>格式</th><th>大小（字节）</th><th>宽×高</th><th>上传时间</th><th>查看</th></tr></thead><tbody>
<c:forEach items="${page.list}" var="f"><tr><td><c:out value="${f.fileId}"/></td><td><c:out value="${f.originalName}"/></td><td><c:out value="${f.fileType}"/></td><td><c:out value="${f.fileSize}"/></td>
<td><c:choose><c:when test="${f.mediaType == 'IMAGE'}"><c:out value="${f.imageWidth}"/>×<c:out value="${f.imageHeight}"/></c:when><c:otherwise>—</c:otherwise></c:choose></td><td><c:out value="${f.createTime}"/></td>
<td><c:url var="preview" value="${f.url}"/><a href="<c:out value='${preview}'/>" target="_blank" rel="noopener">查看文件</a></td></tr></c:forEach>
<c:if test="${empty page.list}"><tr><td colspan="7" class="empty">暂无文件，上传后会显示在这里。</td></tr></c:if></tbody></table>
<div class="pager"><span>共 <c:out value="${page.total}"/> 个，第 <c:out value="${page.pageNum}"/> / <c:out value="${page.totalPages == 0 ? 1 : page.totalPages}"/> 页；每页
<c:forEach items="${pageSizes}" var="size"><a href="${ctx}/identify/file/list?pageNum=1&amp;pageSize=${size}"><c:out value="${size}"/></a> </c:forEach></span>
<span class="pager-nav"><c:if test="${page.hasPrev}"><a href="${ctx}/identify/file/list?pageNum=${page.pageNum - 1}&amp;pageSize=${page.pageSize}">上一页</a></c:if>
<c:if test="${page.hasNext}"><a href="${ctx}/identify/file/list?pageNum=${page.pageNum + 1}&amp;pageSize=${page.pageSize}">下一页</a></c:if></span></div></c:if>
</main></body></html>
