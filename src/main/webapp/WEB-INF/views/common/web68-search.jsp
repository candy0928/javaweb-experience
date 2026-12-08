<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<form class="sz-web68-search" action="${pageContext.request.contextPath}/species/list" method="get" role="search" aria-label="物种搜索">
    <input type="search" name="keyword" placeholder="搜索物种中文名或学名" aria-label="物种名称" required>
    <button type="submit" aria-label="搜索物种"><svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="10.5" cy="10.5" r="5.5"/><path d="m15 15 5 5"/></svg></button>
</form>
