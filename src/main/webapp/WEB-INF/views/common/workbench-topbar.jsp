<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<header class="sz-workbench-header">
    <jsp:include page="/WEB-INF/views/common/web68-strip.jsp"/>
    <div class="sz-workbench-header-inner">
        <a class="sz-brand" href="${ctx}/home" aria-label="森知平台工作台首页">
            <img class="sz-web68-logo" src="${ctx}/static/img/senzhi-wordmark.svg?v=20261208c" alt="森知" width="88" height="44">
        </a>
        <jsp:include page="/WEB-INF/views/common/web68-search.jsp"/>
        <div class="sz-topbar-account">
            <c:choose><c:when test="${not empty loginUser}">
            <a class="sz-back-public" href="${ctx}/">浏览首页</a>
            <a class="sz-user-name" href="${ctx}/home"><c:out value="${loginUser.realName}"/></a>
            <a class="sz-logout" href="${ctx}/logout">退出系统</a>
            </c:when><c:otherwise><a class="sz-button sz-button-primary" href="${ctx}/login" data-auth-open="login">登录</a></c:otherwise></c:choose>
        </div>
    </div>
    <div class="sz-web68-nav-row"><div class="sz-web68-frame">
        <nav class="sz-workbench-public-nav" aria-label="平台模块">
            <c:forEach items="${requestScope.publicMenus}" var="menu">
                <c:url var="moduleUrl" value="${menu.path}"/>
                <a href="<c:out value='${moduleUrl}'/>"
                   <c:if test="${menu.key == requestScope.workbenchActive}">aria-current="page"</c:if>><c:out value="${menu.label}"/></a>
            </c:forEach>
        </nav>
    </div></div>
</header>
