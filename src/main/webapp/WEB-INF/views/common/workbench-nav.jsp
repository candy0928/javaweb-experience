<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<%-- 菜单按能力分组，组标题可折叠；当前页所在的组默认展开，展开状态记在浏览器里。 --%>
<aside class="sz-sidebar" aria-label="工作台导航">
    <%-- 管理端不渲染顶部条，品牌与账号都搬到侧栏：顶部品牌行、底部账号行 --%>
    <c:if test="${requestScope.consoleMode}">
        <div class="sz-console-brand">
            <a href="${ctx}/home" aria-label="森知平台工作台首页">
                <img src="${ctx}/static/img/senzhi-wordmark.svg?v=20261208c" alt="森知" width="78" height="39">
            </a>
            <span class="sz-console-role">管理台</span>
        </div>
        <%-- 管理台侧栏在手机上不显示账号区，单独留一个“浏览首页”入口，避免进管理台后回不去 --%>
        <a class="sz-console-home-mobile" href="${ctx}/">浏览首页</a>
    </c:if>
    <p class="sz-sidebar-caption">工作空间</p>
    <nav aria-label="功能菜单" data-nav-root>

        <%-- 概览置顶单列：超管的入口，不藏在分组里 --%>
        <c:forEach items="${requestScope.workbenchMenus}" var="m">
            <c:if test="${m.key eq 'overview' and m.allowed}">
                <c:url var="overviewUrl" value="${m.path}"/>
                <a class="sz-nav-item ${workbenchActive eq 'overview' ? 'is-active' : ''}"
                   href="<c:out value='${overviewUrl}'/>"
                   <c:if test="${workbenchActive eq 'overview'}">aria-current="page"</c:if>><c:out value="${m.label}"/></a>
            </c:if>
        </c:forEach>

        <c:forEach items="${groupOrder}" var="g">
            <c:set var="groupHasItem" value="false"/>
            <c:set var="groupActive" value="false"/>
            <c:forEach items="${requestScope.workbenchMenus}" var="m">
                <c:if test="${m.allowed and m.group eq g and m.key ne 'overview'}">
                    <c:set var="groupHasItem" value="true"/>
                    <c:if test="${m.key eq workbenchActive}"><c:set var="groupActive" value="true"/></c:if>
                </c:if>
            </c:forEach>
            <c:if test="${groupHasItem}">
                <details class="sz-nav-group" data-nav-group="<c:out value='${g}'/>"
                         <c:if test="${groupActive}">open</c:if>>
                    <summary class="sz-nav-group-title">
                        <span><c:out value="${g}"/></span>
                        <span class="sz-nav-caret" aria-hidden="true"></span>
                    </summary>
                    <c:forEach items="${requestScope.workbenchMenus}" var="menu">
                        <c:if test="${menu.allowed and menu.group eq g and menu.key ne 'overview'}">
                            <c:url var="menuUrl" value="${menu.path}"/>
                            <a class="sz-nav-item ${menu.key == workbenchActive ? 'is-active' : ''}"
                               href="<c:out value='${menuUrl}'/>?shell=workbench"
                               <c:if test="${menu.key == workbenchActive}">aria-current="page"</c:if>><c:out value="${menu.label}"/></a>
                        </c:if>
                    </c:forEach>
                </details>
            </c:if>
        </c:forEach>
    </nav>
    <%-- 底部账号区：所有工作台侧栏统一渲染（快捷跳转 + 当前用户 + 入口链接） --%>
    <div class="sz-console-account">
            <%-- 快捷跳转：管理端不渲染顶部横排，跨模块入口放在侧栏底部，随侧栏常驻，一次点击即可到达 --%>
            <details class="sz-quick-jump" open>
                <summary>快捷跳转</summary>
                <div class="sz-quick-jump-links">
                    <c:forEach items="${requestScope.publicMenus}" var="qm">
                        <c:if test="${qm.key ne 'home'}">
                            <c:url var="quickUrl" value="${qm.path}"/>
                            <a href="<c:out value='${quickUrl}'/>"><c:out value="${qm.label}"/></a>
                        </c:if>
                    </c:forEach>
                </div>
            </details>
            <div class="sz-console-user"><c:out value="${loginUser.realName}"/></div>
            <div class="sz-console-links">
                <a href="${ctx}/">浏览首页</a>
                <a href="${ctx}/logout">退出登录</a>
            </div>
    </div>
</aside>
<script>
    // 移动端：把分组菜单拍平成一条横向入口，避免 <details> 在手机上竖排占屏
    if (window.matchMedia('(max-width: 768px)').matches) {
        var nav = document.querySelector('.sz-sidebar nav[data-nav-root]');
        if (nav) {
            nav.querySelectorAll('.sz-nav-group').forEach(function (group) {
                var items = Array.prototype.slice.call(group.querySelectorAll(':scope > .sz-nav-item'));
                items.forEach(function (a) { group.parentNode.insertBefore(a, group); });
                group.remove();
            });
        }
    }
</script>

<script>
    // 桌面端记住侧栏分组的展开状态，切换页面后保持原来的展开/收起
    (function () {
        if (window.matchMedia('(max-width: 768px)').matches) return;
        var KEY = 'sz-nav-groups', saved = {};
        try { saved = JSON.parse(localStorage.getItem(KEY) || '{}') || {}; } catch (ignored) { saved = {}; }
        document.querySelectorAll('.sz-nav-group').forEach(function (group) {
            var key = group.getAttribute('data-nav-group');
            if (saved[key] === true) { group.open = true; }
            if (group.querySelector('.sz-nav-item.is-active')) { group.open = true; }
            group.addEventListener('toggle', function () {
                saved[key] = group.open;
                try { localStorage.setItem(KEY, JSON.stringify(saved)); } catch (ignored) { }
            });
        });
    })();
</script>
