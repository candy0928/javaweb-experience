<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<link rel="stylesheet" href="${ctx}/static/css/m5-question.css?v=20261223b">
<section class="m5-chat-page">
<h1 class="m5-qa-title">智能问答</h1>
<c:if test="${not empty successMessage}">
    <p class="sz-alert sz-alert-info" role="status"><c:out value="${successMessage}"/></p>
</c:if>
<c:if test="${not empty errorMessage}">
    <p class="sz-alert sz-alert-error" role="alert"><c:out value="${errorMessage}"/></p>
</c:if>

<section class="m5-chat-hero">
    <div class="m5-chat-hero-text">
        <h2>开始新的对话</h2>
    </div>
    <form class="m5-chat-create" action="${ctx}/qa/session/create" method="post" id="create-form">
        <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
        <input id="title" name="title" maxlength="200" aria-label="会话标题" placeholder="为本次对话命名（选填）">
        <button type="submit" id="create-button" class="m5-chat-btn m5-chat-btn-primary">＋ 新建会话</button>
        <span id="loading" role="status" hidden>正在保存…</span>
    </form>
</section>

<div class="m5-chat-quick">
    <a class="m5-chat-quick-card" href="${ctx}/expert/question/list">
        <span class="m5-chat-quick-icon" aria-hidden="true">
            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor"
                 stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round">
                <path d="M21 12a8 8 0 0 1-11.6 7.1L4 20l1-4.4A8 8 0 1 1 21 12z"/>
                <path d="M8.5 11h7M8.5 14h4.5"/>
            </svg>
        </span>
        <span class="m5-chat-quick-text"><strong>我的专家问题</strong><small>查看专家协作与问题处理进度</small></span>
    </a>

    <c:url var="certUrl" value="/expert/cert/mine"/>
    <a class="m5-chat-quick-card" href="${certUrl}">
        <span class="m5-chat-quick-icon" aria-hidden="true">
            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor"
                 stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round">
                <path d="M12 3l7 3v5c0 4.4-2.9 8.4-7 10-4.1-1.6-7-5.6-7-10V6l7-3z"/>
                <path d="M9 12l2 2 4-4"/>
            </svg>
        </span>
        <span class="m5-chat-quick-text"><strong>我的专家认证</strong><small>申请专家认证与查看审核进度</small></span>
    </a>
</div>

<section class="m5-chat-history">
    <div class="m5-chat-history-head">
        <h2>历史会话</h2>
        <c:url var="listUrl" value="/qa/session/list"/>
        <form class="m5-chat-search" method="get" action="${listUrl}">
            <label class="m5-visually-hidden" for="keyword">搜索历史会话</label>
            <input id="keyword" name="keyword" maxlength="200" placeholder="搜索历史会话" value="<c:out value='${keyword}'/>">
            <input type="hidden" name="pageSize" value="${page.pageSize}">
            <button type="submit" class="m5-chat-btn">搜索</button>
        </form>
    </div>

    <ul class="m5-chat-list">
        <c:forEach items="${page.list}" var="item">
        <li class="m5-chat-item" data-session-id="${item.id}">
            <c:url var="detailUrl" value="/qa/session/${item.id}"/>
            <a href="${detailUrl}">
                <span class="m5-chat-icon" aria-hidden="true">
                    <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor"
                         stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round">
                        <path d="M21 12a8 8 0 0 1-11.6 7.1L4 20l1-4.4A8 8 0 1 1 21 12z"/>
                    </svg>
                </span>
                <span class="m5-chat-title"><c:out value="${item.title}"/></span>
                <time class="m5-chat-time"
                      datetime="<fmt:formatDate value='${item.createTime}' pattern='yyyy-MM-dd'/>"><fmt:formatDate
                          value="${item.createTime}" pattern="yyyy-MM-dd HH:mm"/></time>
                <span class="m5-chat-chevron" aria-hidden="true">›</span>
            </a>
        </li>
        </c:forEach>
        <c:if test="${empty page.list}">
            <li class="m5-chat-empty">暂无会话，点击「新建会话」开始。</li>
        </c:if>
    </ul>

    <div class="m5-chat-pager">
        <span class="m5-chat-total">共 <c:out value="${page.total}"/> 条 · 第
            <c:out value="${page.pageNum}"/> /
            <c:out value="${page.totalPages == 0 ? 1 : page.totalPages}"/> 页</span>
        <c:url var="sizeUrl" value="/qa/session/list"/>
        <form class="m5-chat-size" method="get" action="${sizeUrl}">
            <input type="hidden" name="keyword" value="<c:out value='${keyword}'/>">
            <label for="size">每页</label>
            <select id="size" name="pageSize">
                <c:forEach items="${pageSizes}" var="size">
                    <option value="${size}" ${page.pageSize == size ? 'selected' : ''}>${size}</option>
                </c:forEach>
            </select>
            <button type="submit" class="m5-chat-btn">切换</button>
        </form>
        <nav class="m5-chat-pages" aria-label="分页">
            <c:if test="${page.hasPrev}">
                <c:url var="prevUrl" value="/qa/session/list">
                    <c:param name="pageNum" value="${page.pageNum-1}"/>
                    <c:param name="pageSize" value="${page.pageSize}"/>
                    <c:param name="keyword" value="${keyword}"/>
                </c:url>
                <a class="m5-chat-page-link" href="<c:out value='${prevUrl}'/>">上一页</a>
            </c:if>
            <c:if test="${page.hasNext}">
                <c:url var="nextUrl" value="/qa/session/list">
                    <c:param name="pageNum" value="${page.pageNum+1}"/>
                    <c:param name="pageSize" value="${page.pageSize}"/>
                    <c:param name="keyword" value="${keyword}"/>
                </c:url>
                <a class="m5-chat-page-link" href="<c:out value='${nextUrl}'/>">下一页</a>
            </c:if>
        </nav>
    </div>
</section>
</section>
<script>
document.getElementById('create-form').addEventListener('submit',function(){
    document.getElementById('create-button').disabled=true;
    document.getElementById('loading').hidden=false;
});
</script>
