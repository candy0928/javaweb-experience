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
            <button type="button" class="sz-header-menu-toggle" data-header-menu-toggle aria-controls="workbench-header-menu" aria-expanded="false">菜单 <span aria-hidden="true">☰</span></button>
            <%-- 首页出口：工作台里随时可回公开首页（桌面顶部与移动端都显示） --%>
            <a class="sz-back-public" href="${ctx}/">浏览首页</a>
            <c:choose><c:when test="${not empty loginUser}">
              <a class="sz-button" href="${ctx}/home">我的工作台</a>
              <a class="sz-user-name" href="${ctx}/profile?shell=workbench" title="查看并编辑我的资料"><c:out value="${loginUser.realName}"/></a>
              <a class="sz-button sz-button-quiet sz-logout" href="${ctx}/logout">退出登录</a>
              </c:when><c:otherwise><a class="sz-button sz-button-primary" href="${ctx}/login" data-auth-open="login">登录</a></c:otherwise></c:choose>
        </div>
    </div>
    <div class="sz-web68-nav-row"><div class="sz-web68-frame">
        <nav class="sz-workbench-public-nav" aria-label="平台模块">
            <c:forEach items="${requestScope.publicMenus}" var="menu">
                <%-- 游客在识图/知音页点「知道」「野外作业」时走预览页，避免被踢去登录 --%>
                <c:choose>
                    <c:when test="${empty loginUser and (menu.key eq 'qa' or menu.key eq 'field')}">
                        <c:url var="moduleUrl" value="/preview/${menu.key}"/>
                    </c:when>
                    <c:otherwise>
                        <c:url var="moduleUrl" value="${menu.path}"/>
                    </c:otherwise>
                </c:choose>
                <a href="<c:out value='${moduleUrl}'/>"
                   <c:if test="${menu.key == requestScope.workbenchActive}">aria-current="page"</c:if>><c:out value="${menu.label}"/></a>
            </c:forEach>
        </nav>
    </div></div>
    <nav id="workbench-header-menu" class="sz-header-menu-panel" data-header-menu-panel aria-label="手机端模块菜单" hidden>
        <c:forEach items="${requestScope.publicMenus}" var="pm">
            <c:choose>
                <c:when test="${empty loginUser and (pm.key eq 'qa' or pm.key eq 'field')}">
                    <c:url var="wbPanelUrl" value="/preview/${pm.key}"/>
                </c:when>
                <c:otherwise>
                    <c:url var="wbPanelUrl" value="${pm.path}"/>
                </c:otherwise>
            </c:choose>
            <a href="<c:out value='${wbPanelUrl}'/>"><c:out value="${pm.label}"/><span aria-hidden="true">›</span></a>
        </c:forEach>
        <a href="${ctx}/mobile">移动端首页<span aria-hidden="true">›</span></a>
        <a href="${ctx}/mobile/mine">我的<span aria-hidden="true">›</span></a>
    </nav>
</header>
