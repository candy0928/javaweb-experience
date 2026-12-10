<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<link rel="stylesheet" href="${ctx}/static/css/species.css?v=20261210c">
<section class="sz-profile">

    <c:if test="${not empty okMsg}"><p class="sz-alert sz-alert-success"><c:out value="${okMsg}"/></p></c:if>
    <c:if test="${not empty errMsg}"><p class="sz-alert sz-alert-danger"><c:out value="${errMsg}"/></p></c:if>

    <%-- 一个大卡片：账号信息（逐项可改）+ 修改密码 --%>
    <article class="sz-profile-card sz-profile-card-single">
        <h2>账号信息</h2>
        <dl class="sz-profile-list sz-profile-list-edit">
            <dt>账号</dt><dd><c:out value="${me.account}"/></dd>
            <dt>姓名</dt>
            <dd><span><c:out value="${me.realName}"/></span>
                <button type="button" class="sz-text-button" data-profile-edit="realName" data-label="姓名"
                        data-value="<c:out value='${me.realName}'/>">修改</button></dd>
            <dt>邮箱</dt>
            <dd><span><c:out value="${empty me.email ? '未填写' : me.email}"/></span>
                <button type="button" class="sz-text-button" data-profile-edit="email" data-label="邮箱"
                        data-value="<c:out value='${me.email}'/>">修改</button></dd>
            <dt>手机</dt>
            <dd><span><c:out value="${empty me.phone ? '未填写' : me.phone}"/></span>
                <button type="button" class="sz-text-button" data-profile-edit="phone" data-label="手机"
                        data-value="<c:out value='${me.phone}'/>">修改</button></dd>
            <dt>角色</dt><dd><c:out value="${empty roleNames ? '普通用户' : roleNames}"/></dd>
            <dt>状态</dt><dd><c:out value="${me.status eq 'ENABLED' ? '正常' : '已禁用'}"/></dd>
        </dl>

        <hr class="sz-profile-divider">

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

    <%-- 单项资料修改表单（隐藏，由弹窗提交） --%>
    <form id="profileInfoForm" method="post" action="${ctx}/profile/info" hidden>
        <input type="hidden" name="shell" value="${param.shell}">
        <input type="hidden" name="realName" value="<c:out value='${me.realName}'/>">
        <input type="hidden" name="email" value="<c:out value='${me.email}'/>">
        <input type="hidden" name="phone" value="<c:out value='${me.phone}'/>">
    </form>

    <dialog id="profileEditDialog" class="sz-dialog" aria-label="修改资料">
        <h2>修改<span data-edit-label>资料</span></h2>
        <p class="sz-hint">确认要修改吗？保存后立即生效。</p>
        <label class="sz-form-row">
            <span class="sz-form-label" data-edit-label-text>新值</span>
            <input class="sz-field" id="profileEditInput" maxlength="100">
        </label>
        <div class="sz-dialog-actions">
            <button type="button" class="sz-button" data-edit-cancel>取消</button>
            <button type="button" class="sz-button sz-button-primary" data-edit-confirm>确定修改</button>
        </div>
    </dialog>

    <script>
        (function () {
            var dialog = document.getElementById('profileEditDialog');
            if (!dialog || typeof dialog.showModal !== 'function') return;
            var form = document.getElementById('profileInfoForm');
            var input = document.getElementById('profileEditInput');
            var current = {realName: form.realName.value, email: form.email.value, phone: form.phone.value};
            var editing = null;

            document.querySelectorAll('[data-profile-edit]').forEach(function (btn) {
                btn.addEventListener('click', function () {
                    editing = btn.getAttribute('data-profile-edit');
                    var label = btn.getAttribute('data-label');
                    dialog.querySelector('[data-edit-label]').textContent = label;
                    dialog.querySelector('[data-edit-label-text]').textContent = label;
                    input.value = current[editing] || '';
                    dialog.showModal();
                    input.focus();
                });
            });

            dialog.querySelector('[data-edit-cancel]').addEventListener('click', function () { dialog.close(); });
            dialog.querySelector('[data-edit-confirm]').addEventListener('click', function () {
                if (!editing) return;
                if (editing === 'realName' && !input.value.trim()) { alert('姓名不能为空'); return; }
                form[editing].value = input.value.trim();
                current[editing] = input.value.trim();
                dialog.close();
                form.submit();
            });
        })();
    </script>
</section>
