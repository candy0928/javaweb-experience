<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:choose>
    <c:when test="${empty loginUser}">
        <section class="sz-mobile-profile">
            <div class="sz-mobile-avatar" aria-hidden="true">森</div>
            <h2>欢迎使用森知</h2>
            <p>登录后可记录识别、参与问答与社区分享。</p>
        </section>
        <a class="sz-button sz-button-primary sz-mobile-wide-button" href="${ctx}/login" data-auth-open="login">登录 / 注册</a>
        <section class="sz-mobile-card">
            <h2>游客可浏览</h2>
            <nav aria-label="游客可浏览内容">
                <a class="sz-mobile-menu-link" href="${ctx}/species/list">物种图鉴<span aria-hidden="true">›</span></a>
                <a class="sz-mobile-menu-link" href="${ctx}/science">科普频道<span aria-hidden="true">›</span></a>
                <a class="sz-mobile-menu-link" href="${ctx}/announcements">平台公告<span aria-hidden="true">›</span></a>
                <a class="sz-mobile-menu-link" href="${ctx}/observations">公众观察<span aria-hidden="true">›</span></a>
                <a class="sz-mobile-menu-link" href="${ctx}/qa/public">已公开问答<span aria-hidden="true">›</span></a>
                <a class="sz-mobile-menu-link" href="${ctx}/community/posts">自然社区<span aria-hidden="true">›</span></a>
            </nav>
        </section>
    </c:when>
    <c:otherwise>
        <section class="sz-mobile-profile">
            <div class="sz-mobile-avatar" aria-hidden="true"><c:out value="${fn:substring(loginUser.realName, 0, 1)}"/></div>
            <h2><c:out value="${loginUser.realName}"/></h2>
            <p><c:out value="${loginUser.account}"/></p>
        </section>
        <section class="sz-mobile-card">
            <h2>我的内容</h2>
            <nav aria-label="我的内容">
                <a class="sz-mobile-menu-link" href="${ctx}/profile">个人中心<span aria-hidden="true">›</span></a>
                <a class="sz-mobile-menu-link" href="${ctx}/notice/list">站内通知<span aria-hidden="true">›</span></a>
                <a class="sz-mobile-menu-link" href="${ctx}/identify/file/list">我的识图<span aria-hidden="true">›</span></a>
                <a class="sz-mobile-menu-link" href="${ctx}/audio/task/new">知音辨识<span aria-hidden="true">›</span></a>
                <a class="sz-mobile-menu-link" href="${ctx}/species/favorites">我的收藏<span aria-hidden="true">›</span></a>
                <a class="sz-mobile-menu-link" href="${ctx}/qa/session/list">我的提问<span aria-hidden="true">›</span></a>
                <a class="sz-mobile-menu-link" href="${ctx}/community/post/mine">我的帖子<span aria-hidden="true">›</span></a>
                <a class="sz-mobile-menu-link" href="${ctx}/community/post/drafts">我的草稿<span aria-hidden="true">›</span></a>
                <a class="sz-mobile-menu-link" href="${ctx}/expert/question/list">专家问题<span aria-hidden="true">›</span></a>
                <a class="sz-mobile-menu-link" href="${ctx}/expert/cert/mine">专家认证<span aria-hidden="true">›</span></a>
                <a class="sz-mobile-menu-link" href="${ctx}/field/tasks">野外任务<span aria-hidden="true">›</span></a>
                <a class="sz-mobile-menu-link" href="${ctx}/field/observations">我的观察<span aria-hidden="true">›</span></a>
            </nav>
        </section>
        <a class="sz-mobile-menu-link sz-mobile-signout" href="${ctx}/logout">退出登录<span aria-hidden="true">↗</span></a>
    </c:otherwise>
</c:choose>
