<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<header class="sz-workbench-header">
    <jsp:include page="/WEB-INF/views/common/web68-strip.jsp"/>
    <div class="sz-workbench-header-inner">
        <a class="sz-brand" href="${ctx}/home" aria-label="森知平台工作台首页">
            <img class="sz-web68-logo" src="${ctx}/static/img/senzhi-wordmark.svg?v=20261208c" alt="森知" width="88" height="44">
        </a>
        <%-- 顶部条中间原来放物种搜索框，现改为平台名称；物种检索能力保留在图鉴页的筛选栏里 --%>
        <p class="sz-header-title"><c:out value="森知野生动植物识别与知识服务平台"/></p>
        <div class="sz-topbar-account">
            <c:choose><c:when test="${not empty loginUser}">
            <a class="sz-back-public" href="${ctx}/">浏览首页</a>
            <a class="sz-user-name" href="${ctx}/home"><c:out value="${loginUser.realName}"/></a>
            <%-- 注册用户没有左侧栏，所有「我的」入口都收进这个下拉，不额外铺一排按钮 --%>
            <c:set var="myMenuCount" value="0"/>
            <c:forEach items="${requestScope.workbenchMenus}" var="m"><c:if test="${m.allowed}"><c:set var="myMenuCount" value="${myMenuCount + 1}"/></c:if></c:forEach>
            <c:if test="${myMenuCount > 0}">
                <details class="sz-account-menu">
                    <summary>我的<span class="sz-account-menu-caret" aria-hidden="true">▾</span></summary>
                    <div class="sz-account-menu-body">
                        <c:forEach items="${requestScope.workbenchMenus}" var="m">
                            <c:if test="${m.allowed}">
                                <c:url var="myMenuUrl" value="${m.path}"/>
                                <a href="<c:out value='${myMenuUrl}'/>"><c:out value="${m.label}"/></a>
                            </c:if>
                        </c:forEach>
                    </div>
                </details>
            </c:if>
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
