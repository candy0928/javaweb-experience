<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<section class="sz-list-page">
    <header class="sz-page-heading">
        <div>
            <p class="sz-eyebrow">管理 · 基础资料</p>
            <h1><c:out value="${pageTitle}"/></h1>
        </div>
    </header>
    <p style="color:var(--color-muted);font-size:16px;line-height:2;max-width:760px">
        <c:out value="${pageDesc}"/>
    </p>
    <p class="sz-state sz-state-empty" style="margin-top:24px">
        页面框架与权限已就绪（功能位：<c:out value="${pagePerm}"/>），列表与编辑功能待接入。
    </p>
</section>
