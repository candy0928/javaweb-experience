<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<%-- 菜单分组顺序固定；没有 group 的历史菜单项归入"我的"，不丢入口。 --%>
<aside class="sz-sidebar" aria-label="工作台导航">
    <p class="sz-sidebar-caption">工作空间</p>
    <nav aria-label="功能菜单">
        <a class="sz-nav-item ${requestScope.workbenchActive == 'home' ? 'is-active' : ''}" href="${ctx}/home"
           <c:if test="${requestScope.workbenchActive == 'home'}">aria-current="page"</c:if>>我的工作台</a>
        <c:forEach items="${groupOrder}" var="g">
            <c:set var="hasItem" value="false"/>
            <c:forEach items="${requestScope.workbenchMenus}" var="m">
                <c:if test="${m.allowed and (m.group == g or (g == '我的' and empty m.group))}">
                    <c:set var="hasItem" value="true"/>
                </c:if>
            </c:forEach>
            <c:if test="${hasItem and g != '我的'}">
                <p class="sz-nav-group-title"><c:out value="${g}"/></p>
            </c:if>
            <c:forEach items="${requestScope.workbenchMenus}" var="menu">
                <c:if test="${menu.allowed and (menu.group == g or (g == '我的' and empty menu.group))}">
                    <c:url var="menuUrl" value="${menu.path}"/>
                    <a class="sz-nav-item ${menu.key == requestScope.workbenchActive ? 'is-active' : ''}"
                       href="<c:out value='${menuUrl}'/>"
                       <c:if test="${menu.key == requestScope.workbenchActive}">aria-current="page"</c:if>><c:out value="${menu.label}"/></a>
                </c:if>
            </c:forEach>
        </c:forEach>
    </nav>
    <p class="sz-sidebar-footer">观察自然 · 记录发现</p>
</aside>
