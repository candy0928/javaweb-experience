<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<section class="sz-forgot">
    <div class="sz-forgot-card">
        <h1>找回密码</h1>
        <p class="sz-forgot-lead">输入注册时填写的密保答案，设置新密码。</p>

        <c:if test="${not empty errMsg}"><p class="sz-alert sz-alert-danger"><c:out value="${errMsg}"/></p></c:if>
        <c:if test="${param.ok eq '1'}"><p class="sz-alert sz-alert-success">密码已重置，请用新密码登录。</p></c:if>

        <form method="post" action="${ctx}/auth/forgot">
            <label class="sz-forgot-field">
                <span>账号</span>
                <input type="text" name="account" value="<c:out value='${account}'/>" required maxlength="50" placeholder="请输入账号">
            </label>
            <label class="sz-forgot-field">
                <span>密保答案</span>
                <input type="text" name="answer" required maxlength="100" placeholder="注册时填写的答案，例如：北林">
            </label>
            <label class="sz-forgot-field">
                <span>新密码</span>
                <input type="password" name="newPassword" required minlength="8" maxlength="64" placeholder="至少 8 位，含字母和数字">
            </label>
            <label class="sz-forgot-field">
                <span>确认新密码</span>
                <input type="password" name="confirmPassword" required minlength="8" maxlength="64" placeholder="再输入一次">
            </label>
            <button class="sz-button sz-button-primary sz-forgot-submit" type="submit">重置密码</button>
            <a class="sz-forgot-back" href="${ctx}/login">← 返回登录</a>
        </form>
    </div>
</section>
