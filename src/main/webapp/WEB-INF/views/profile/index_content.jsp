<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<section class="sz-profile">

    <c:if test="${not empty okMsg}"><p class="sz-alert sz-alert-success"><c:out value="${okMsg}"/></p></c:if>
    <c:if test="${not empty errMsg}"><p class="sz-alert sz-alert-danger"><c:out value="${errMsg}"/></p></c:if>

    <div class="sz-profile-grid">
        <article class="sz-profile-card">
            <h2>账号信息</h2>
            <dl class="sz-profile-list">
                <dt>账号</dt><dd><c:out value="${me.account}"/></dd>
                <dt>姓名</dt><dd><c:out value="${me.realName}"/></dd>
                <dt>邮箱</dt><dd><c:out value="${empty me.email ? '未填写' : me.email}"/></dd>
                <dt>手机</dt><dd><c:out value="${empty me.phone ? '未填写' : me.phone}"/></dd>
                <dt>角色</dt><dd><c:out value="${empty roleNames ? '普通用户' : roleNames}"/></dd>
                <dt>状态</dt>
                <dd><c:out value="${me.status eq 'ENABLED' ? '正常' : '已禁用'}"/></dd>
            </dl>
        </article>

        <article class="sz-profile-card">
            <h2>基本信息</h2>
            <form class="sz-password-form" method="post" action="${ctx}/profile/info">
                <input type="hidden" name="shell" value="${param.shell}">
                <label class="sz-form-row">
                    <span class="sz-form-label">姓名 <em>*</em></span>
                    <input class="sz-field" name="realName" required maxlength="20" value="<c:out value='${me.realName}'/>">
                </label>
                <label class="sz-form-row">
                    <span class="sz-form-label">邮箱</span>
                    <input class="sz-field" type="email" name="email" maxlength="100" value="<c:out value='${me.email}'/>" placeholder="用于接收通知">
                </label>
                <label class="sz-form-row">
                    <span class="sz-form-label">手机</span>
                    <input class="sz-field" name="phone" maxlength="20" value="<c:out value='${me.phone}'/>" placeholder="选填">
                </label>
                <button class="sz-button sz-button-primary" type="submit">保存基本信息</button>
            </form>
        </article>

        <article class="sz-profile-card">
            <h2>修改密码</h2>
            <form class="sz-password-form" method="post" action="${ctx}/profile/password">
                <label class="sz-form-row">
                    <span class="sz-form-label">原密码 <em>*</em></span>
                    <input class="sz-field" type="password" name="oldPassword" required autocomplete="current-password" placeholder="请输入当前密码">
                </label>
                <label class="sz-form-row">
                    <span class="sz-form-label">新密码 <em>*</em></span>
                    <input class="sz-field" type="password" name="newPassword" required minlength="6" maxlength="32"
                           autocomplete="new-password" placeholder="6-32 位，需包含字母和数字">
                </label>
                <label class="sz-form-row">
                    <span class="sz-form-label">确认新密码 <em>*</em></span>
                    <input class="sz-field" type="password" name="confirmPassword" required minlength="6" maxlength="32"
                           autocomplete="new-password" placeholder="再次输入新密码">
                </label>
                <div class="sz-form-actions">
                    <button type="submit" class="sz-button sz-button-primary">确认修改</button>
                    <a class="sz-button" href="${ctx}/home">返回工作台</a>
                </div>
            </form>
            <p class="sz-hint">修改成功后当前会话继续有效；下次登录请使用新密码。</p>
        </article>
    </div>
</section>
