<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<aside class="sz-sidebar" aria-label="工作台导航">
    <p class="sz-sidebar-caption">工作空间</p>
    <nav aria-label="功能菜单">
        <a class="sz-nav-item ${requestScope.workbenchActive == 'home' ? 'is-active' : ''}" href="${ctx}/home"
           <c:if test="${requestScope.workbenchActive == 'home'}">aria-current="page"</c:if>>我的工作台</a>
        <c:if test="${requestScope.workbenchPermissions['USER_ADMIN']}">
            <details class="sz-nav-group" open>
                <summary>系统管理</summary>
                <a class="sz-nav-item ${requestScope.workbenchActive == 'users' ? 'is-active' : ''}"
                   href="${ctx}/admin/user/list"
                   <c:if test="${requestScope.workbenchActive == 'users'}">aria-current="page"</c:if>>账号管理</a>
            </details>
        </c:if>
        <%-- path与allowed须由服务端提供，不能使用请求参数。 --%>
        <c:forEach items="${requestScope.workbenchMenus}" var="menu">
            <c:if test="${menu.allowed}">
                <c:url var="menuUrl" value="${menu.path}"/>
                <a class="sz-nav-item ${menu.key == requestScope.workbenchActive ? 'is-active' : ''}"
                   href="<c:out value='${menuUrl}'/>"
                   <c:if test="${menu.key == requestScope.workbenchActive}">aria-current="page"</c:if>><c:out value="${menu.label}"/></a>
            </c:if>
        </c:forEach>
    </nav>
    <p class="sz-sidebar-footer">观察自然 · 记录发现</p>
</aside>
