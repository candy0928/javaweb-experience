<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%--
  壳层判定（被 layout-workbench / layout-three-col / 独立整页共同引用）。
  产出两个 request 属性，后面的 include 才能读到：
    consoleMode  = true  管理/专家/野外/单位管理 → 只渲染左侧栏，不渲染顶部条
    topbarOnly   = true  纯注册用户 → 只渲染顶部条，不渲染左侧栏
  判定依据是 MenuRegistry 下发的菜单分组，不写死角色码：
    菜单全部落在「我的」分组 → 只有顶栏；出现任何职责分组 → 只留侧栏。
  注意：分组名「我的」= MenuRegistry.G_MINE，改常量名要同步这里。
  预览壳（shellPublic）仍走 web68 侧栏，不参与本判定。
--%>
<c:set var="mgmtMenuCount" value="0"/>
<c:forEach items="${requestScope.workbenchMenus}" var="shellMenu">
    <%-- 只数"有分组"的职责菜单：overview 这类置顶项和预览页的演示菜单 group 为空，不参与判定 --%>
    <c:if test="${shellMenu.allowed and not empty shellMenu.group and shellMenu.group ne '我的'}">
        <c:set var="mgmtMenuCount" value="${mgmtMenuCount + 1}"/>
    </c:if>
</c:forEach>
<c:set var="publicShell" value="${requestScope.shellPublic}" scope="request"/>
<c:set var="consoleMode" value="${(requestScope.forceConsole or ((not publicShell) and mgmtMenuCount > 0))}" scope="request"/>
<%-- 侧栏以外的所有情况都按"顶栏单壳"排版（含 ?shell=public 进来的流程页，它们不再渲染侧栏，必须收成单列） --%>
<c:set var="topbarOnly" value="${not consoleMode}" scope="request"/>
