<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<%-- 登录 / 注册居中弹窗（成员1）。样式内联，避免改 base.css。 --%>
<style>
.sz-auth[hidden]{display:none}
.sz-auth{position:fixed;inset:0;z-index:900;display:flex;align-items:center;justify-content:center;padding:20px}
.sz-auth__mask{position:absolute;inset:0;background:rgba(20,20,20,.55)}
.sz-auth__box{position:relative;width:min(520px,100%);max-height:calc(100vh - 40px);overflow:auto;background:#fff;border-radius:16px;box-shadow:0 24px 60px rgba(20,20,20,.28)}
.sz-auth__head{background:#5fb3a1;color:#fff;padding:22px 28px 18px;border-radius:16px 16px 0 0;position:relative}
.sz-auth__head h2{margin:0;font-size:24px;font-weight:600}
.sz-auth__head p{margin:6px 0 0;font-size:12px;color:#dcdcdc}
.sz-auth__close{position:absolute;right:20px;top:18px;width:30px;height:30px;border:0;background:transparent;color:#fff;font-size:20px;line-height:1;cursor:pointer;border-radius:8px}
.sz-auth__close:hover{background:rgba(255,255,255,.15)}
.sz-auth__body{padding:22px 28px 26px}
.sz-auth__field{margin-bottom:14px}
.sz-auth__field label{display:block;font-size:12px;color:#818181;margin-bottom:6px}
.sz-auth__field input{width:100%;box-sizing:border-box;height:44px;padding:0 14px;border:1px solid #e0e0e0;border-radius:8px;font-size:14px;outline:none}
.sz-auth__field input:focus{border-color:#5fb3a1;box-shadow:0 0 0 3px rgba(95,179,161,.12)}
.sz-auth__submit{width:100%;height:48px;border:0;border-radius:8px;background:#5fb3a1;color:#fff;font-size:16px;cursor:pointer;margin-top:6px}
.sz-auth__submit:disabled{opacity:.6;cursor:not-allowed}
.sz-auth__switch{margin-top:16px;font-size:13px;color:#818181}
.sz-auth__switch button{border:0;background:none;color:#5fb3a1;font-size:13px;cursor:pointer;padding:0 0 0 4px}
.sz-auth__hint{margin-top:16px;font-size:12px;color:#b0b0b0}
.sz-auth__error{display:none;margin:0 0 14px;padding:10px 12px;border-radius:8px;background:#fdeeec;color:#b23f34;font-size:13px}
.sz-auth__error[data-show="1"]{display:block}
.sz-auth__role-hint{margin:0 0 12px;font-size:13px;color:#5a6f68;line-height:1.7}
.sz-auth__role-btn{display:flex;align-items:center;gap:10px;width:100%;margin-bottom:10px;padding:13px 16px;border:1px solid #e3ece9;border-radius:10px;background:#fff;text-align:left;cursor:pointer;font:inherit;color:#262626}
.sz-auth__role-btn:hover,.sz-auth__role-btn:focus-visible{border-color:#5fb3a1;background:#f5fbf9;outline:none}
.sz-auth__role-btn:disabled{opacity:.6;cursor:not-allowed}
.sz-auth__role-btn strong{display:block;font-size:16px}
.sz-auth__role-btn .sz-auth__role-desc{display:block;margin-top:2px;font-size:12px;color:#818181}
.sz-auth__role-btn i{margin-left:auto;color:#5fb3a1;font-style:normal;font-size:18px}
.sz-auth__role-back{margin-top:2px;padding:0;border:0;background:none;color:#5fb3a1;font-size:13px;cursor:pointer}
.sz-auth__role-back:hover{text-decoration:underline}
@media (max-width:600px){.sz-auth__box{width:100%}.sz-auth__head{padding:18px 20px 14px}.sz-auth__body{padding:18px 20px 22px}}
</style>
<div class="sz-auth" id="sz-auth" data-context="${ctx}" hidden aria-hidden="true">
  <div class="sz-auth__mask" data-auth-close></div>
  <div class="sz-auth__box" role="dialog" aria-modal="true" aria-labelledby="sz-auth-title">
    <div class="sz-auth__head">
      <h2 id="sz-auth-title" data-auth-title>登录</h2>
      <p data-auth-sub>登录后可上传识别、记录观察、参与社区</p>
      <button type="button" class="sz-auth__close" data-auth-close aria-label="关闭">&times;</button>
    </div>
    <div class="sz-auth__body">
      <p class="sz-auth__error" data-auth-error></p>

      <%-- 多身份：登录成功后就在弹窗里选身份（不跳独立页面） --%>
      <div class="sz-auth__role" data-auth-role-panel hidden>
        <p class="sz-auth__role-hint">账号 <strong data-auth-role-account></strong> 同时拥有多个身份，请选择本次进入的身份：</p>
        <p class="sz-auth__error" data-auth-role-error></p>
        <div data-auth-role-list></div>
        <button type="button" class="sz-auth__role-back" data-auth-role-back>← 返回登录</button>
      </div>

      <%-- 登录表单 --%>
      <form data-auth-form="login" action="${ctx}/login" method="post" autocomplete="on">
        <input type="hidden" name="redirect" value="" data-auth-redirect>
        <div class="sz-auth__field"><label for="sz-acc">账号</label>
          <input id="sz-acc" name="account" required maxlength="50" placeholder="请输入账号" autocomplete="username"></div>
        <div class="sz-auth__field"><label for="sz-pwd">密码</label>
          <input id="sz-pwd" name="password" type="password" required maxlength="64" placeholder="请输入密码" autocomplete="current-password"></div>
        <button type="submit" class="sz-auth__submit">登录</button>
        <p class="sz-auth__switch">还没有账号？<button type="button" data-auth-switch="register">立即注册</button> · <a class="sz-auth__forgot" href="${pageContext.request.contextPath}/auth/forgot">忘记密码？</a></p>
        <p class="sz-auth__hint">游客可以浏览图鉴与公开内容，无需登录。</p>
      </form>

      <%-- 注册表单 --%>
      <form data-auth-form="register" action="${ctx}/auth/register" method="post" hidden>
        <div class="sz-auth__field"><label for="sz-r-acc">账号</label>
          <input id="sz-r-acc" name="account" required minlength="4" maxlength="20" placeholder="4–20 位字母、数字或下划线"></div>
        <div class="sz-auth__field"><label for="sz-r-name">姓名</label>
          <input id="sz-r-name" name="realName" required maxlength="50" placeholder="真实姓名或昵称"></div>
        <div class="sz-auth__field"><label for="sz-r-mail">邮箱</label>
          <input id="sz-r-mail" name="email" type="email" required maxlength="100" placeholder="用于找回账号"></div>
        <div class="sz-auth__field"><label for="sz-r-pwd">密码</label>
          <input id="sz-r-pwd" name="password" type="password" required minlength="8" maxlength="64" placeholder="至少 8 位，含字母和数字"></div>
        <div class="sz-auth__field"><label for="sz-r-pwd2">确认密码</label>
          <input id="sz-r-pwd2" name="confirmPassword" type="password" required minlength="8" maxlength="64" placeholder="再输入一次"></div>
        <div class="sz-auth__field"><label for="sz-r-q">密保问题</label>
          <input id="sz-r-q" name="securityQuestion" required maxlength="100" placeholder="例如：你的学校简称"></div>
        <div class="sz-auth__field"><label for="sz-r-a">密保答案</label>
          <input id="sz-r-a" name="securityAnswer" required maxlength="100" placeholder="找回密码时使用"></div>
        <button type="submit" class="sz-auth__submit">注册账号</button>
        <p class="sz-auth__switch">已有账号？<button type="button" data-auth-switch="login">直接登录</button></p>
        <p class="sz-auth__hint">注册即表示同意《用户协议》与《隐私说明》。</p>
      </form>
    </div>
  </div>
</div>
