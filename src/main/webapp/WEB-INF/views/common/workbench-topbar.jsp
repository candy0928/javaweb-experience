<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<%-- 顶栏与公开页保持同一套视觉（悬浮胶囊），避免从首页进入业务页时"换了个网站"的突兀感。 --%>
<header class="sz-workbench-header">
    <div class="sz-workbench-header-inner">
        <a class="sz-brand" href="${ctx}/home" aria-label="森知平台工作台首页">
            <span class="sz-brand-mark" aria-hidden="true">森</span>
            <span>森知<span class="sz-brand-caption">野生动植物知识服务平台</span></span>
        </a>
        <nav class="sz-workbench-public-nav" aria-label="平台模块">
            <c:forEach items="${requestScope.publicMenus}" var="menu">
                <c:url var="moduleUrl" value="${menu.path}"/>
                <a href="<c:out value='${moduleUrl}'/>"
                   <c:if test="${menu.key == requestScope.workbenchActive}">aria-current="page"</c:if>><c:out value="${menu.label}"/></a>
            </c:forEach>
        </nav>
        <div class="sz-topbar-account">
            <a class="sz-back-public" href="${ctx}/">浏览首页</a>
            <a class="sz-user-name" href="${ctx}/home"><c:out value="${loginUser.realName}"/></a>
            <a class="sz-logout" href="${ctx}/logout">退出系统</a>
        </div>
    </div>
</header>
