<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<dialog id="mobile-drawer" class="sz-mobile-drawer" data-mobile-drawer aria-labelledby="mobile-drawer-title">
    <header class="sz-mobile-drawer-header"><div><p class="sz-eyebrow">${mobileProduction ? "探索自然" : "M2 抽屉布局预览"}</p><h2 id="mobile-drawer-title">探索与导航</h2></div><button type="button" class="sz-button" data-drawer-close aria-label="关闭抽屉">关闭 <span aria-hidden="true">×</span></button></header>
    <div class="sz-drawer-tabs" role="tablist" aria-label="抽屉内容">
        <button id="drawer-tab-menu" type="button" role="tab" aria-controls="drawer-panel-menu" aria-selected="true" data-drawer-tab="menu">功能菜单</button>
        <button id="drawer-tab-taxonomy" type="button" role="tab" aria-controls="drawer-panel-taxonomy" aria-selected="false" tabindex="-1" data-drawer-tab="taxonomy">分类目录</button>
    </div>
    <section id="drawer-panel-menu" class="sz-drawer-panel" role="tabpanel" aria-labelledby="drawer-tab-menu" data-drawer-panel="menu">
        <div class="sz-mobile-account">
            <c:choose>
                <c:when test="${not empty loginUser}">
                    <p class="sz-drawer-user">你好，<strong><c:out value="${loginUser.realName}"/></strong>
                        <span class="sz-mobile-account-name"><c:out value="${loginUser.account}"/></span></p>
                    <a class="sz-mobile-menu-link sz-mobile-signout" href="${ctx}/logout">退出系统<span aria-hidden="true">↗</span></a>
                </c:when>
                <c:otherwise>
                    <p class="sz-drawer-user">欢迎探索自然，登录后可记录识别、问答与分享。</p>
                    <a class="sz-button sz-button-primary sz-mobile-wide-button" href="${ctx}/login" data-auth-open="login">登录 / 注册</a>
                </c:otherwise>
            </c:choose>
        </div>

        <p class="sz-mobile-drawer-group">平台入口</p>
        <nav aria-label="移动端功能菜单">
            <c:forEach items="${mobileMenus}" var="menu">
                <c:if test="${menu.allowed}"><c:url var="mobileMenuUrl" value="${menu.path}"/><a class="sz-mobile-menu-link" href="<c:out value='${mobileMenuUrl}'/>"><c:out value="${menu.label}"/><span aria-hidden="true">›</span></a></c:if>
            </c:forEach>
        </nav>

        <c:if test="${not empty mobileWorkbenchMenus}">
            <p class="sz-mobile-drawer-group">我的工作台</p>
            <c:set var="lastGroup" value="__none__"/>
            <nav aria-label="我的工作台菜单">
                <c:forEach items="${mobileWorkbenchMenus}" var="m">
                    <c:if test="${m.allowed}">
                        <c:if test="${not empty m.group and m.group ne lastGroup}">
                            <p class="sz-mobile-drawer-subgroup"><c:out value="${m.group}"/></p>
                            <c:set var="lastGroup" value="${m.group}"/>
                        </c:if>
                        <c:url var="wbUrl" value="${m.path}"/>
                        <a class="sz-mobile-menu-link" href="<c:out value='${wbUrl}'/>"><c:out value="${m.label}"/><span aria-hidden="true">›</span></a>
                    </c:if>
                </c:forEach>
            </nav>
        </c:if>
    </section>
    <section id="drawer-panel-taxonomy" class="sz-drawer-panel sz-taxonomy" role="tabpanel" aria-labelledby="drawer-tab-taxonomy" data-drawer-panel="taxonomy" hidden>
        <c:choose><c:when test="${not empty mobileDirectory}"><jsp:include page="${mobileDirectory}"/></c:when><c:otherwise><div class="sz-state sz-state-empty">暂无分类目录</div></c:otherwise></c:choose>
    </section>
</dialog>
