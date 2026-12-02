<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<section class="sz-home-welcome" aria-labelledby="welcome-title">
    <div><p class="sz-eyebrow">欢迎回来</p><h2 id="welcome-title">你好，<c:out value="${user.realName}"/>。</h2><p>从这里，继续你的自然探索。</p></div>
    <span class="sz-badge sz-badge-success"><c:out value="${user.statusLabel}"/></span>
</section>
<section class="sz-panel sz-business-panel" aria-labelledby="business-title">
    <header class="sz-panel-heading"><div><p class="sz-eyebrow">继续你的工作</p><h2 id="business-title">业务入口</h2></div><span class="sz-count">按当前账号权限显示</span></header>
    <nav class="sz-business-entries" aria-label="业务入口">
        <c:forEach items="${requestScope.workbenchMenus}" var="menu">
            <c:if test="${menu.allowed}">
                <c:url var="entryUrl" value="${menu.path}"/>
                <a class="sz-business-entry" href="<c:out value='${entryUrl}'/>"><strong><c:out value="${menu.label}"/></strong><span aria-hidden="true">↗</span></a>
            </c:if>
        </c:forEach>
    </nav>
</section>
<div class="sz-home-grid">
    <section class="sz-panel" aria-labelledby="profile-title">
        <header class="sz-panel-heading"><h2 id="profile-title">个人信息</h2><span class="sz-count">当前登录账号</span></header>
        <dl class="sz-profile-fields">
            <div><dt>账号</dt><dd><c:out value="${user.account}"/></dd></div>
            <div><dt>姓名</dt><dd><c:out value="${user.realName}"/></dd></div>
            <div><dt>角色</dt><dd><c:out value="${empty roleNames ? '尚未分配角色' : roleNames}"/></dd></div>
            <div><dt>邮箱</dt><dd><c:out value="${empty user.email ? '尚未填写' : user.email}"/></dd></div>
            <div><dt>状态</dt><dd><span class="sz-badge sz-badge-success"><c:out value="${user.statusLabel}"/></span></dd></div>
        </dl>
    </section>
    <section class="sz-panel" aria-labelledby="preview-title">
        <header class="sz-panel-heading"><h2 id="preview-title">界面预览</h2><span class="sz-count">前端布局</span></header>
        <p class="sz-home-preview-note">查看已完成的布局示例，预览内容尚未接入物种等业务数据。</p>
        <a class="sz-home-entry" href="${ctx}/frontend/preview/public"><span class="sz-badge sz-badge-success">L1</span><span><strong>公开前台</strong><small>首页导航、四入口与内容展示</small></span><span aria-hidden="true">↗</span></a>
        <a class="sz-home-entry" href="${ctx}/frontend/preview/atlas"><span class="sz-badge sz-badge-success">L3</span><span><strong>三栏物种图鉴</strong><small>功能菜单、分类目录与物种档案</small></span><span aria-hidden="true">↗</span></a>
        <a class="sz-home-entry" href="${ctx}/frontend/preview/mobile"><span class="sz-badge sz-badge-success">M1</span><span><strong>移动端布局</strong><small>触屏页面与底部四导航</small></span><span aria-hidden="true">↗</span></a>
        <a class="sz-home-entry" href="${ctx}/frontend/preview/drawer"><span class="sz-badge sz-badge-success">M2</span><span><strong>移动端抽屉</strong><small>全屏分类目录与功能菜单</small></span><span aria-hidden="true">↗</span></a>
    </section>
</div>
<div class="sz-state sz-state-loading" role="status" hidden>正在加载个人信息…</div>
<div class="sz-state sz-state-error" role="alert" hidden>个人信息加载失败，请重新登录或刷新重试。</div>
