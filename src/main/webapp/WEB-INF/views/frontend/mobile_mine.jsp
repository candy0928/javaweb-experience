<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<section class="sz-mobile-profile"><span class="sz-mobile-avatar" aria-hidden="true">森</span><h2><c:out value="${loginUser.realName}"/></h2><p><c:out value="${loginUser.account}"/></p><span class="sz-badge sz-badge-success"><c:out value="${loginUser.statusLabel}"/></span></section>
<section class="sz-mobile-card"><h2>个人信息</h2><dl class="sz-profile-fields"><div><dt>姓名</dt><dd><c:out value="${loginUser.realName}"/></dd></div><div><dt>账号</dt><dd><c:out value="${loginUser.account}"/></dd></div><div><dt>邮箱</dt><dd><c:out value="${empty loginUser.email ? '尚未填写' : loginUser.email}"/></dd></div></dl></section>
<button type="button" class="sz-button sz-mobile-wide-button" data-drawer-open="menu" aria-controls="mobile-drawer" aria-expanded="false">打开管理与导航菜单</button>
<a href="${ctx}/home" class="sz-button sz-mobile-wide-button">前往桌面工作台</a>
<a href="${ctx}/logout" class="sz-mobile-signout sz-mobile-logout-link">退出系统</a>
