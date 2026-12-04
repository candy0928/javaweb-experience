<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<header class="sz-topbar">
    <a class="sz-brand" href="${ctx}/home" aria-label="森知平台工作台首页">
        <span class="sz-brand-mark" aria-hidden="true">森</span>
        <span>森知<span class="sz-brand-caption">野生动植物知识服务平台</span></span>
    </a>
    <div class="sz-topbar-account">
        <a href="${ctx}/frontend/preview/public">浏览首页</a>
        <a class="sz-user-name" href="${ctx}/home"><c:out value="${loginUser.realName}"/></a>
        <a class="sz-logout" href="${ctx}/logout">退出系统</a>
    </div>
</header>
